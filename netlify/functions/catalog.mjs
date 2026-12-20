import { createHash, randomUUID, timingSafeEqual } from "node:crypto";
import { inflateRawSync } from "node:zlib";

const MAX_PUBLICATION = 4.5 * 1024 * 1024;
const MAX_CHUNK = 2 * 1024 * 1024;
const MAX_EXPANDED = 24 * 1024 * 1024;
const PAGE_SIZE = 20;
const encoder = new TextEncoder();

function env(name) {
  try {
    const value = Netlify.env.get(name);
    if (value) return value;
  } catch {}
  return process.env[name] || "";
}
function json(data, status = 200, headers = {}) {
  return Response.json(data, { status, headers: { "cache-control": "no-store", ...headers } });
}
function fail(message, status = 400) {
  return json({ error: message }, status);
}
function sha256(bytes) {
  return createHash("sha256").update(bytes).digest("hex");
}
function equalHash(a, b) {
  const aa = Buffer.from(a, "hex");
  const bb = Buffer.from(b, "hex");
  return aa.length === bb.length && timingSafeEqual(aa, bb);
}
function dbConfig() {
  const token = env("DBBYTE_TOKEN");
  const dataKey = env("DBBYTE_DATA_API_KEY");
  const dataUrl = env("DBBYTE_DATA_API_URL").replace(/\/+$/, "");
  const bucket = env("DBBYTE_BUCKET") || "srml-saves";
  if (!token || !dataKey || !dataUrl) throw new Error("DBByte environment is not configured");
  return { token, dataKey, dataUrl, bucket };
}
async function dbRequest(url, key, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: { Authorization: "Bearer " + key, ...(options.headers || {}) },
  });
  const text = await response.text();
  let body = {};
  try { body = text ? JSON.parse(text) : {}; } catch {}
  if (!response.ok) {
    const error = new Error(body.error || ("DBByte request failed (" + response.status + ")"));
    error.status = response.status;
    throw error;
  }
  return { body, response };
}
async function uploadObject(cfg, name, bytes, mime) {
  const form = new FormData();
  form.append("file", new Blob([bytes], { type: mime }), name);
  const result = await dbRequest(
    "https://api.dbbyte.com/storage/" + encodeURIComponent(cfg.bucket) + "/upload",
    cfg.token,
    { method: "POST", body: form },
  );
  if (!result.body.name) throw new Error("DBByte upload response did not contain object name");
  return result.body.name;
}
async function downloadObject(cfg, name) {
  const response = await fetch(
    "https://api.dbbyte.com/storage/" + encodeURIComponent(cfg.bucket) + "/download/" + encodeURIComponent(name),
    { headers: { Authorization: "Bearer " + cfg.token } },
  );
  if (!response.ok) throw new Error("DBByte object download failed (" + response.status + ")");
  return new Uint8Array(await response.arrayBuffer());
}
async function deleteObject(cfg, name) {
  await dbRequest(
    "https://api.dbbyte.com/storage/" + encodeURIComponent(cfg.bucket) + "/delete/" + encodeURIComponent(name),
    cfg.token,
    { method: "DELETE" },
  );
}
function dataUrl(cfg, suffix = "") {
  return cfg.dataUrl + suffix;
}
async function dataGet(cfg, params = {}) {
  const url = new URL(cfg.dataUrl);
  url.searchParams.set("limit", "100");
  url.searchParams.set("fields", "id,title,description,version,tags_json,sha256,object_key,photo_key,delete_token_hash,created_at");
  for (const [key, value] of Object.entries(params)) if (value !== undefined && value !== null && value !== "") url.searchParams.set(key, String(value));
  return (await dbRequest(url.toString(), cfg.dataKey)).body;
}
async function findRecord(cfg, id) {
  return (await allRecords(cfg)).find((row) => row.id === id) || null;
}
async function allRecords(cfg) {
  const records = [];
  let cursor = null;
  let pages = 0;
  do {
    const params = {};
    if (cursor) params.cursor = cursor;
    const page = await dataGet(cfg, params);
    records.push(...(page.data || []));
    cursor = page.next_cursor || null;
    pages++;
    if (pages >= 100) break;
  } while (cursor);
  return records;
}
async function createRecord(cfg, record) {
  await dbRequest(cfg.dataUrl, cfg.dataKey, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify(record),
  });
}
async function deleteRecord(cfg, id) {
  await dbRequest(dataUrl(cfg, "/" + encodeURIComponent(id)), cfg.dataKey, { method: "DELETE" });
}
function normalizePath(pathname) {
  let path = pathname.replace(/^\/\.netlify\/functions\/catalog/, "");
  if (!path) path = "/";
  if (path.startsWith("/api/")) path = path.slice(4);
  return path;
}
function safeText(value, max) {
  return typeof value === "string" ? value.trim().slice(0, max) : "";
}
function validVersion(value) {
  return /^\d+\.\d+\.\d+$/.test(value);
}
function findBytes(data, needle, start = 0, end = data.length) {
  outer: for (let i = start; i <= end - needle.length; i++) {
    for (let j = 0; j < needle.length; j++) if (data[i + j] !== needle[j]) continue outer;
    return i;
  }
  return -1;
}
function readVersion(payload) {
  const signature = Uint8Array.from([0x06, 0x53, 0x52, 0x47, 0x41, 0x4d, 0x45]);
  if (findBytes(payload, signature, 0, signature.length) !== 0) throw new Error("Неверная сигнатура SRGAME");
  const marker = encoder.encode("SRGSUMM");
  const at = findBytes(payload, marker);
  if (at < 0) throw new Error("В сохранении отсутствует SRGSUMM");
  const field = findBytes(payload, Uint8Array.of(0x30), at + marker.length, Math.min(payload.length, at + 24));
  if (field < 0 || field + 1 >= payload.length) throw new Error("Не найдено поле версии SRGSUMM");
  const length = payload[field + 1];
  if (length < 1 || length > 32 || field + 2 + length > payload.length) throw new Error("Некорректная длина версии");
  const version = new TextDecoder("utf-8", { fatal: true }).decode(payload.slice(field + 2, field + 2 + length));
  if (!validVersion(version)) throw new Error("Не удалось распознать версию игры");
  return version;
}
function extractGameSave(zipBytes) {
  if (zipBytes.length < 22 || zipBytes[0] !== 0x50 || zipBytes[1] !== 0x4b) throw new Error("Файл не является ZIP-архивом");
  const min = Math.max(0, zipBytes.length - 65557);
  let eocd = -1;
  for (let i = zipBytes.length - 22; i >= min; i--) {
    if (zipBytes[i] === 0x50 && zipBytes[i + 1] === 0x4b && zipBytes[i + 2] === 0x05 && zipBytes[i + 3] === 0x06) {
      const commentLength = zipBytes[i + 20] | (zipBytes[i + 21] << 8);
      if (i + 22 + commentLength === zipBytes.length) { eocd = i; break; }
    }
  }
  if (eocd < 0) throw new Error("ZIP-архив повреждён или обрезан");
  const view = new DataView(zipBytes.buffer, zipBytes.byteOffset, zipBytes.byteLength);
  const entryCount = view.getUint16(eocd + 10, true);
  const centralSize = view.getUint32(eocd + 12, true);
  let cursor = view.getUint32(eocd + 16, true);
  if (entryCount > 128 || cursor + centralSize > zipBytes.length) throw new Error("Некорректный каталог ZIP");
  let game = null;
  let gameCount = 0;
  let expandedTotal = 0;
  for (let index = 0; index < entryCount; index++) {
    if (cursor + 46 > zipBytes.length || view.getUint32(cursor, true) !== 0x02014b50) throw new Error("Повреждён каталог ZIP");
    const flags = view.getUint16(cursor + 8, true);
    const method = view.getUint16(cursor + 10, true);
    const compressedSize = view.getUint32(cursor + 20, true);
    const uncompressedSize = view.getUint32(cursor + 24, true);
    const nameLength = view.getUint16(cursor + 28, true);
    const extraLength = view.getUint16(cursor + 30, true);
    const commentLength = view.getUint16(cursor + 32, true);
    const localOffset = view.getUint32(cursor + 42, true);
    const name = new TextDecoder().decode(zipBytes.slice(cursor + 46, cursor + 46 + nameLength));
    expandedTotal += uncompressedSize;
    if (expandedTotal > MAX_EXPANDED) throw new Error("Распакованный архив превышает допустимый размер");
    if (name === "gamesave-sav") {
      gameCount++;
      if (gameCount > 1) throw new Error("В архиве несколько gamesave-sav");
      if (flags & 1) throw new Error("Зашифрованные ZIP-архивы не поддерживаются");
      if (uncompressedSize > MAX_PUBLICATION) throw new Error("gamesave-sav слишком большой");
      if (view.getUint32(localOffset, true) !== 0x04034b50) throw new Error("Повреждён заголовок ZIP");
      const localNameLength = view.getUint16(localOffset + 26, true);
      const localExtraLength = view.getUint16(localOffset + 28, true);
      const dataStart = localOffset + 30 + localNameLength + localExtraLength;
      const dataEnd = dataStart + compressedSize;
      if (dataEnd > zipBytes.length) throw new Error("Обрезанные данные ZIP");
      const compressed = zipBytes.slice(dataStart, dataEnd);
      let decoded;
      if (method === 0) decoded = compressed;
      else if (method === 8) decoded = new Uint8Array(inflateRawSync(compressed, { maxOutputLength: MAX_PUBLICATION }));
      else throw new Error("Неподдерживаемый метод сжатия ZIP");
      if (decoded.length !== uncompressedSize) throw new Error("Размер gamesave-sav не совпадает с ZIP-записью");
      game = decoded;
    }
    cursor += 46 + nameLength + extraLength + commentLength;
  }
  if (gameCount !== 1 || !game) throw new Error("В архиве не найден корректный gamesave-sav");
  return game;
}
function validateSave(bytes) {
  if (bytes.length < 100 || bytes.length > MAX_PUBLICATION) throw new Error("Размер сохранения недопустим");
  const game = extractGameSave(bytes);
  const version = readVersion(game);
  const playerMarker = Uint8Array.from([0x04,0x53,0x52,0x50,0x4c,0x0e,0x00,0x00,0x00,0x00,0x30]);
  const inventoryMarker = Uint8Array.from([0x04,0x53,0x52,0x41,0x44,0x02,0x00,0x00,0x00,0x00,0x30]);
  const players = [];
  let cursor = 0;
  while ((cursor = findBytes(game, playerMarker, cursor)) >= 0) { players.push(cursor); cursor++; }
  if (players.length !== 1) throw new Error("Не удалось однозначно распознать блок игрока SRPL");
  let inventoryCount = 0;
  cursor = players[0];
  const end = Math.min(game.length, players[0] + 6000);
  while ((cursor = findBytes(game, inventoryMarker, cursor, end)) >= 0) { inventoryCount++; cursor++; }
  if (inventoryCount < 4) throw new Error("Найдено меньше четырёх записей инвентаря");
  cursor = players[0];
  let validRecords = 0;
  while ((cursor = findBytes(game, inventoryMarker, cursor, end)) >= 0) {
    const idOffset = cursor + inventoryMarker.length;
    const countOffset = idOffset + 4;
    if (countOffset + 4 <= game.length) validRecords++;
    cursor++;
  }
  if (validRecords < 4) throw new Error("Повреждены записи инвентаря");
  return { version, hash: sha256(bytes) };
}
function imageType(bytes) {
  if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) return { mime: "image/jpeg", ext: "jpg" };
  if (bytes.length >= 8 && [137,80,78,71,13,10,26,10].every((v,i) => bytes[i] === v)) return { mime: "image/png", ext: "png" };
  if (bytes.length >= 12 && Buffer.from(bytes.slice(0,4)).toString() === "RIFF" && Buffer.from(bytes.slice(8,12)).toString() === "WEBP") return { mime: "image/webp", ext: "webp" };
  return null;
}
function validSession(value) {
  return typeof value === "string" && /^[0-9a-f-]{36}$/i.test(value);
}
async function cleanupExpiredStage(cfg) {
  const cutoff = Date.now() - 24 * 60 * 60 * 1000;
  let cursor = null;
  let pages = 0;
  do {
    const url = new URL("https://api.dbbyte.com/storage/" + encodeURIComponent(cfg.bucket) + "/list");
    url.searchParams.set("prefix", "stage-");
    url.searchParams.set("limit", "1000");
    if (cursor) url.searchParams.set("cursor", cursor);
    const result = await dbRequest(url.toString(), cfg.token);
    for (const file of result.body.files || []) {
      const created = Date.parse(file.createdAt || "");
      if (Number.isFinite(created) && created < cutoff && file.name) {
        await deleteObject(cfg, file.name).catch(() => undefined);
      }
    }
    cursor = result.body.nextCursor || null;
    pages++;
  } while (cursor && pages < 10);
}
async function stageChunk(request, cfg) {
  const session = request.headers.get("x-upload-session") || "";
  const kind = request.headers.get("x-upload-kind") || "";
  const index = Number(request.headers.get("x-upload-index"));
  const count = Number(request.headers.get("x-upload-count"));
  if (!validSession(session) || !["save","photo"].includes(kind) || !Number.isInteger(index) || !Number.isInteger(count) || count < 1 || count > 4 || index < 0 || index >= count) return fail("Некорректные параметры загрузки", 400);
  if (kind === "save" && index === 0) await cleanupExpiredStage(cfg);
  const declared = Number(request.headers.get("content-length") || "0");
  if (declared > MAX_CHUNK) return fail("Размер части загрузки недопустим", 413);
  const bytes = new Uint8Array(await request.arrayBuffer());
  if (!bytes.length || bytes.length > MAX_CHUNK) return fail("Размер части загрузки недопустим", 413);
  const name = "stage-" + session + "-" + kind + "-" + index + ".part";
  await uploadObject(cfg, name, bytes, "application/octet-stream");
  return json({ uploaded: true, index, count }, 201);
}
async function cleanupStage(cfg, session, saveCount, photoCount) {
  const names = [];
  for (let i = 0; i < saveCount; i++) names.push("stage-" + session + "-save-" + i + ".part");
  for (let i = 0; i < photoCount; i++) names.push("stage-" + session + "-photo-" + i + ".part");
  await Promise.all(names.map((name) => deleteObject(cfg, name).catch(() => undefined)));
}
async function readStaged(cfg, session, kind, count) {
  if (!Number.isInteger(count) || count < 1 || count > 4) throw new Error("Некорректное число частей загрузки");
  const parts = [];
  let total = 0;
  for (let i = 0; i < count; i++) {
    const bytes = await downloadObject(cfg, "stage-" + session + "-" + kind + "-" + i + ".part");
    total += bytes.length;
    if (total > MAX_PUBLICATION) throw new Error("Общий размер публикации превышает 4,5 МБ");
    parts.push(bytes);
  }
  const combined = new Uint8Array(total);
  let offset = 0;
  for (const part of parts) { combined.set(part, offset); offset += part.length; }
  return combined;
}
async function publish(request, cfg) {
  const body = await request.json().catch(() => null);
  if (!body || !validSession(body.sessionId)) return fail("Некорректная сессия публикации");
  const saveCount = Number(body.saveChunks);
  const photoCount = Number(body.photoChunks || 0);
  let saveBytes;
  let photoBytes = null;
  try {
    saveBytes = await readStaged(cfg, body.sessionId, "save", saveCount);
    if (photoCount) photoBytes = await readStaged(cfg, body.sessionId, "photo", photoCount);
    if (saveBytes.length + (photoBytes?.length || 0) > MAX_PUBLICATION) throw new Error("Общий размер сохранения и фотографии не должен превышать 4,5 МБ");
  } catch (error) {
    await cleanupStage(cfg, body.sessionId, Number.isInteger(saveCount) ? saveCount : 0, Number.isInteger(photoCount) ? photoCount : 0);
    return fail(error.message || "Не удалось получить загруженные файлы", 422);
  }
  const fileName = safeText(body.fileName, 255);
  if (fileName.toLowerCase().endsWith(".sav")) { await cleanupStage(cfg, body.sessionId, saveCount, photoCount); return fail("Файлы с расширением .sav не принимаются"); }
  const title = safeText(body.title, 80);
  const description = safeText(body.description, 1000);
  if (!title) { await cleanupStage(cfg, body.sessionId, saveCount, photoCount); return fail("Укажи название публикации"); }
  if (!description) { await cleanupStage(cfg, body.sessionId, saveCount, photoCount); return fail("Добавь описание публикации"); }
  let parsed;
  try { parsed = validateSave(saveBytes); }
  catch (error) {
    await cleanupStage(cfg, body.sessionId, saveCount, photoCount);
    return fail(error.message || "Проверка сохранения не пройдена", 422);
  }
  let photoInfo = null;
  if (photoBytes) {
    photoInfo = imageType(photoBytes);
    if (!photoInfo) { await cleanupStage(cfg, body.sessionId, saveCount, photoCount); return fail("Поддерживаются только JPEG, PNG и WebP", 415); }
  }
  const duplicate = (await allRecords(cfg)).find((row) => row.sha256 === parsed.hash);
  if (duplicate) {
    await cleanupStage(cfg, body.sessionId, saveCount, photoCount);
    return json({ error: "Это сохранение уже опубликовано", existingId: duplicate.id }, 409);
  }
  const customTags = [...new Set((Array.isArray(body.customTags) ? body.customTags : [])
    .filter((x) => typeof x === "string").map((x) => x.trim().toLowerCase())
    .filter((x) => x && x !== "save" && x !== parsed.version.toLowerCase())
    .filter((x) => /^[\p{L}\p{N}_-]{1,24}$/u.test(x)))].slice(0,2);
  const tags = ["Save", parsed.version, ...customTags];
  // The Data API record key is deterministic: the same save hash cannot be created twice, even during concurrent publishes.
  const id = parsed.hash;
  const deleteToken = randomUUID() + randomUUID();
  const deleteTokenHash = sha256(encoder.encode(deleteToken));
  let objectKey = null;
  let photoKey = null;
  try {
    objectKey = await uploadObject(cfg, "save-" + id + ".zip", saveBytes, "application/zip");
    if (photoBytes && photoInfo) photoKey = await uploadObject(cfg, "cover-" + id + "." + photoInfo.ext, photoBytes, photoInfo.mime);
    const record = {
      id,
      title,
      description,
      version: parsed.version,
      tags_json: JSON.stringify(tags),
      sha256: parsed.hash,
      object_key: objectKey,
      photo_key: photoKey,
      delete_token_hash: deleteTokenHash,
      created_at: new Date().toISOString(),
    };
    await createRecord(cfg, record);
  } catch (error) {
    if (error?.status === 409) {
      error.message = "Это сохранение уже опубликовано";
    }
    if (objectKey) await deleteObject(cfg, objectKey).catch(() => undefined);
    if (photoKey) await deleteObject(cfg, photoKey).catch(() => undefined);
    await cleanupStage(cfg, body.sessionId, saveCount, photoCount);
    throw error;
  }
  await cleanupStage(cfg, body.sessionId, saveCount, photoCount);
  return json({ id, title, version: parsed.version, tags, deleteToken }, 201);
}
function toEntry(row) {
  let tags = [];
  try { tags = JSON.parse(String(row.tags_json || "[]")); } catch {}
  return {
    id: row.id,
    title: row.title,
    description: row.description || "",
    version: row.version,
    tags,
    photoUrl: row.photo_key ? "/api/photo/" + row.id : null,
    createdAt: row.created_at,
  };
}
async function listSaves(url, cfg) {
  const q = (url.searchParams.get("q") || "").trim().slice(0,80).toLowerCase();
  const version = (url.searchParams.get("version") || "").trim().slice(0,32);
  const tag = (url.searchParams.get("tag") || "").trim().slice(0,24).toLowerCase();
  const page = Math.max(1, Math.min(10000, Number(url.searchParams.get("page") || "1") || 1));
  const records = (await allRecords(cfg)).filter((row) => row.id !== "seed-placeholder");
  const filtered = records.filter((row) => {
    let tags = [];
    try { tags = JSON.parse(String(row.tags_json || "[]")); } catch {}
    const text = (String(row.title || "") + " " + String(row.description || "")).toLowerCase();
    return (!q || text.includes(q)) && (!version || row.version === version) &&
      (!tag || tags.some((value) => String(value).toLowerCase() === tag));
  }).sort((a,b) => String(b.created_at || "").localeCompare(String(a.created_at || "")));
  const start = (page - 1) * PAGE_SIZE;
  return json({ items: filtered.slice(start, start + PAGE_SIZE).map(toEntry), page, limit: PAGE_SIZE, hasMore: filtered.length > start + PAGE_SIZE });
}
async function getDetail(id, cfg) {
  const row = await findRecord(cfg, id);
  if (!row || row.id === "seed-placeholder") return fail("Сохранение не найдено", 404);
  return json(toEntry(row));
}
async function serveObject(id, cfg, photo = false) {
  const row = await findRecord(cfg, id);
  const key = row && (photo ? row.photo_key : row.object_key);
  if (!key) return fail(photo ? "Фото не найдено" : "Сохранение не найдено", 404);
  let bytes;
  try { bytes = await downloadObject(cfg, key); } catch { return fail("Файл не найден", 404); }
  const mime = photo ? (key.endsWith(".png") ? "image/png" : key.endsWith(".webp") ? "image/webp" : "image/jpeg") : "application/zip";
  const headers = { "content-type": mime, "cache-control": "public, max-age=3600" };
  if (!photo) headers["content-disposition"] = 'attachment; filename="save-' + id + '.zip"';
  return new Response(bytes, { headers });
}
async function deleteSave(id, request, cfg) {
  const body = await request.json().catch(() => ({}));
  if (typeof body.deleteToken !== "string" || !body.deleteToken) return fail("Нужен токен удаления", 401);
  const row = await findRecord(cfg, id);
  if (!row || row.id === "seed-placeholder") return fail("Публикация не найдена", 404);
  const supplied = sha256(encoder.encode(body.deleteToken));
  if (!equalHash(supplied, String(row.delete_token_hash || ""))) return fail("Неверный токен удаления", 403);
  if (row.photo_key) await deleteObject(cfg, row.photo_key);
  if (row.object_key) await deleteObject(cfg, row.object_key);
  await deleteRecord(cfg, id);
  return json({ deleted: true });
}
async function handle(request) {
  const url = new URL(request.url);
  const path = normalizePath(url.pathname);
  if (request.method === "OPTIONS") return new Response(null, { status: 204 });
  if (path === "/health" && request.method === "GET") return json({ ok: true, service: "srml-save-catalog" });
  let cfg;
  try { cfg = dbConfig(); } catch (error) { return fail(error.message, 503); }
  if (path === "/stage" && request.method === "POST") return stageChunk(request, cfg);
  if (path === "/stage" && request.method === "DELETE") {
    const body = await request.json().catch(() => ({}));
    if (!validSession(body.sessionId)) return fail("Некорректная сессия");
    await cleanupStage(cfg, body.sessionId, Math.min(4, Number(body.saveChunks) || 0), Math.min(4, Number(body.photoChunks) || 0));
    return json({ cleaned: true });
  }
  if (path === "/publish" && request.method === "POST") return publish(request, cfg);
  if (path === "/saves" && request.method === "GET") return listSaves(url, cfg);
  const downloadMatch = path.match(/^\/saves\/([0-9a-f-]+)\/download$/i);
  if (downloadMatch && request.method === "GET") return serveObject(downloadMatch[1], cfg, false);
  const photoMatch = path.match(/^\/photo\/([0-9a-f-]+)$/i);
  if (photoMatch && request.method === "GET") return serveObject(photoMatch[1], cfg, true);
  const detailMatch = path.match(/^\/saves\/([0-9a-f-]+)$/i);
  if (detailMatch && request.method === "GET") return getDetail(detailMatch[1], cfg);
  if (detailMatch && request.method === "DELETE") return deleteSave(detailMatch[1], request, cfg);
  return fail("Маршрут не найден", 404);
}
export default async (request) => {
  try { return await handle(request); }
  catch (error) {
    console.error("Catalog API error:", error?.message || "unknown");
    const status = Number(error?.status);
    return json({ error: status >= 400 && status < 500 ? (error.message || "Ошибка DBByte") : "Внутренняя ошибка сервера" }, status >= 400 && status < 500 ? status : 500);
  }
};