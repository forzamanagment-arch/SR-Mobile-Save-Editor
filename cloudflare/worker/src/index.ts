import { Unzip, UnzipInflate } from "fflate";

interface Env {
  DB: D1Database;
  DBBYTE_TOKEN?: string;
  DBBYTE_BUCKET?: string;
  ALLOWED_ORIGIN?: string;
}
interface D1PreparedStatement {
  bind(...values: unknown[]): D1PreparedStatement;
  first<T = Record<string, unknown>>(): Promise<T | null>;
  run(): Promise<unknown>;
  all<T = Record<string, unknown>>(): Promise<{ results?: T[] }>;
}
interface D1Database {
  prepare(query: string): D1PreparedStatement;
}
const MAX_SAVE = 10 * 1024 * 1024;
const MAX_PHOTO = 1 * 1024 * 1024;
const MAX_MULTIPART_BODY = 12 * 1024 * 1024;
const MAX_EXPANDED = 24 * 1024 * 1024;
const encoder = new TextEncoder();
function bucket(env: Env): string {
  return env.DBBYTE_BUCKET || "srml-saves";
}
function dbbyteUrl(env: Env, action: string): string {
  if (!env.DBBYTE_TOKEN) throw new Error("DBBYTE_TOKEN is not configured");
  return `https://api.dbbyte.com/storage/${encodeURIComponent(bucket(env))}/${action}`;
}
async function uploadObject(env: Env, filename: string, bytes: Uint8Array, contentType: string): Promise<string> {
  const form = new FormData();
  const body = new ArrayBuffer(bytes.byteLength);
  new Uint8Array(body).set(bytes);
  form.append("file", new Blob([body], { type: contentType }), filename);
  const response = await fetch(dbbyteUrl(env, "upload"), {
    method: "POST",
    headers: { Authorization: `Bearer ${env.DBBYTE_TOKEN}` },
    body: form,
  });
  const result = await response.json().catch(() => ({})) as { name?: string; key?: string; error?: string };
  // DBByte download/delete routes address objects by their original file name, not the internal key.
  if (!response.ok || !result.name) throw new Error(result.error || `DBByte upload failed (${response.status})`);
  return result.name;
}
async function downloadObject(env: Env, key: string): Promise<Response> {
  const response = await fetch(dbbyteUrl(env, `download/${encodeURIComponent(key)}`), {
    headers: { Authorization: `Bearer ${env.DBBYTE_TOKEN}` },
  });
  if (!response.ok) throw new Error(`DBByte download failed (${response.status})`);
  return response;
}
async function deleteObject(env: Env, key: string): Promise<void> {
  const response = await fetch(dbbyteUrl(env, `delete/${encodeURIComponent(key)}`), {
    method: "DELETE",
    headers: { Authorization: `Bearer ${env.DBBYTE_TOKEN}` },
  });
  if (!response.ok) throw new Error(`DBByte delete failed (${response.status})`);
}


function json(data: unknown, status = 200, origin = "*"): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "content-type": "application/json; charset=utf-8",
      "access-control-allow-origin": origin,
      "access-control-allow-methods": "GET,POST,DELETE,OPTIONS",
      "access-control-allow-headers": "content-type",
      "cache-control": "no-store",
    },
  });
}
function hex(bytes: Uint8Array): string {
  return [...bytes].map((b) => b.toString(16).padStart(2, "0")).join("");
}
async function sha256(bytes: Uint8Array): Promise<string> {
  const copy = new Uint8Array(bytes.length);
  copy.set(bytes);
  return hex(new Uint8Array(await crypto.subtle.digest("SHA-256", copy.buffer)));
}
async function readBoundedBody(request: Request, maxBytes: number): Promise<Uint8Array> {
  const declared = Number(request.headers.get("content-length") || "0");
  if (declared > maxBytes) throw new Error("Размер запроса превышает 12 МБ");
  if (!request.body) return new Uint8Array();
  const reader = request.body.getReader();
  const chunks: Uint8Array[] = [];
  let total = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      total += value.byteLength;
      if (total > maxBytes) {
        await reader.cancel();
        throw new Error("Размер запроса превышает 12 МБ");
      }
      chunks.push(value);
    }
  } finally {
    reader.releaseLock();
  }
  const body = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) { body.set(chunk, offset); offset += chunk.byteLength; }
  return body;
}
function safeText(value: FormDataEntryValue | null, max: number): string {
  return typeof value === "string" ? value.trim().slice(0, max) : "";
}
function validVersion(value: string): boolean {
  return /^\d+\.\d+\.\d+$/.test(value);
}
function findBytes(data: Uint8Array, needle: Uint8Array, start = 0, end = data.length): number {
  outer: for (let i = start; i <= end - needle.length; i++) {
    for (let j = 0; j < needle.length; j++) if (data[i + j] !== needle[j]) continue outer;
    return i;
  }
  return -1;
}
function readVersion(payload: Uint8Array): string {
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
function hasZipEndRecord(data: Uint8Array): boolean {
  const start = Math.max(0, data.length - 65_557);
  for (let i = data.length - 22; i >= start; i--) {
    if (data[i] === 0x50 && data[i + 1] === 0x4b && data[i + 2] === 0x05 && data[i + 3] === 0x06) {
      const commentLength = data[i + 20] | (data[i + 21] << 8);
      if (i + 22 + commentLength === data.length) return true;
    }
  }
  return false;
}
async function extractGameSave(zipBytes: Uint8Array): Promise<Uint8Array> {
  if (!hasZipEndRecord(zipBytes)) throw new Error("ZIP-архив повреждён или обрезан");
  let entryCount = 0;
  let game: Uint8Array | undefined;
  let gameChunks: Uint8Array[] = [];
  let gameSize = 0;
  let totalExpanded = 0;
  let gameCount = 0;
  let failure: Error | undefined;
  const unzip = new Unzip((file) => {
    if (++entryCount > 128) { failure = new Error("В архиве слишком много файлов"); return; }
    const isGame = file.name === "gamesave-sav";
    if (isGame && ++gameCount > 1) failure = new Error("В архиве несколько gamesave-sav");
    file.ondata = (err, chunk, final) => {
      if (err) { failure = new Error("Повреждён ZIP-архив"); return; }
      totalExpanded += chunk.length;
      if (totalExpanded > MAX_EXPANDED) { failure = new Error("Распакованный архив превышает допустимый размер"); return; }
      if (isGame && !failure) {
        gameSize += chunk.length;
        if (gameSize > MAX_SAVE) { failure = new Error("gamesave-sav превышает 10 МБ"); return; }
        gameChunks.push(chunk);
      }
      if (isGame && final && !failure) {
        game = new Uint8Array(gameSize);
        let offset = 0;
        for (const part of gameChunks) { game.set(part, offset); offset += part.length; }
        gameChunks = [];
      }
    };
    file.start();
  });
  unzip.register(UnzipInflate);
  try { unzip.push(zipBytes, true); } catch { throw new Error("Не удалось прочитать ZIP-архив"); }
  if (failure) throw failure;
  if (gameCount !== 1 || !game) throw new Error("В архиве не найден корректный gamesave-sav");
  return game;
}
async function parseSave(file: File): Promise<{ version: string; hash: string }> {
  if (file.size < 100) throw new Error("Файл слишком маленький или повреждён");
  if (file.size > MAX_SAVE) throw new Error("Размер сохранения превышает 10 МБ");
  if (file.name.toLowerCase().endsWith(".sav")) throw new Error("Файлы с расширением .sav не принимаются");
  const bytes = new Uint8Array(await file.arrayBuffer());
  const game = await extractGameSave(bytes);
  const version = readVersion(game);
  // Structural checks shared with the Android editor: one player block and inventory marker records.
  const playerMarker = Uint8Array.from([0x04, 0x53, 0x52, 0x50, 0x4c, 0x0e, 0x00, 0x00, 0x00, 0x00, 0x30]);
  const inventoryMarker = Uint8Array.from([0x04, 0x53, 0x52, 0x41, 0x44, 0x02, 0x00, 0x00, 0x00, 0x00, 0x30]);
  const players: number[] = [];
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
  return { version, hash: await sha256(bytes) };
}
function imageType(bytes: Uint8Array): "image/jpeg" | "image/png" | "image/webp" | null {
  if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) return "image/jpeg";
  if (bytes.length >= 8 && [137,80,78,71,13,10,26,10].every((v,i) => bytes[i] === v)) return "image/png";
  if (bytes.length >= 12 && String.fromCharCode(...bytes.slice(0,4)) === "RIFF" &&
      String.fromCharCode(...bytes.slice(8,12)) === "WEBP") return "image/webp";
  return null;
}
function randomId(): string { return crypto.randomUUID(); }
async function handle(request: Request, env: Env, origin: string): Promise<Response> {
  const url = new URL(request.url);
  if (request.method === "OPTIONS") return new Response(null, { headers: {
    "access-control-allow-origin": origin, "access-control-allow-methods": "GET,POST,DELETE,OPTIONS",
    "access-control-allow-headers": "content-type",
  }});
  if (url.pathname === "/api/health" && request.method === "GET") return json({ ok: true }, 200, origin);

  if (url.pathname === "/api/publish" && request.method === "POST") {
    let form: FormData;
    try {
      const boundedBody = await readBoundedBody(request, MAX_MULTIPART_BODY);
      const bodyBuffer = new ArrayBuffer(boundedBody.byteLength);
      new Uint8Array(bodyBuffer).set(boundedBody);
      const boundedRequest = new Request(request.url, { method: "POST", headers: request.headers, body: bodyBuffer });
      form = await boundedRequest.formData();
    } catch (error) {
      const message = error instanceof Error ? error.message : "Некорректная multipart-загрузка";
      return json({ error: message }, message.includes("12 МБ") ? 413 : 400, origin);
    }
    const file = form.get("file");
    if (!(file instanceof File)) return json({ error: "Добавь файл сохранения" }, 400, origin);
    const title = safeText(form.get("title"), 80);
    const description = safeText(form.get("description"), 1000);
    if (!title) return json({ error: "Укажи название публикации" }, 400, origin);
    let parsed: { version: string; hash: string };
    try { parsed = await parseSave(file); } catch (e) {
      return json({ error: e instanceof Error ? e.message : "Проверка сохранения не пройдена" }, 422, origin);
    }
    const customTags = [...new Set(form.getAll("tag").filter((x): x is string => typeof x === "string")
      .map(x => x.trim().toLowerCase())
      .filter(x => x !== "save" && x !== parsed.version.toLowerCase())
      .filter(x => /^[\p{L}\p{N}_-]{1,24}$/u.test(x)))].slice(0, 2);
    const tags = ["Save", parsed.version, ...customTags];
    const duplicate = await env.DB.prepare("SELECT id FROM saves WHERE sha256 = ?").bind(parsed.hash).first<{id:string}>();
    if (duplicate) return json({ error: "Это сохранение уже опубликовано", existingId: duplicate.id }, 409, origin);

    const id = randomId();
    let photoKey: string | null = null;
    let objectKey: string | null = null;
    const photo = form.get("photo");
    const deleteToken = randomId() + randomId();
    const deleteTokenHash = await sha256(encoder.encode(deleteToken));
    try {
      if (photo instanceof File && photo.size > 0) {
        if (photo.size > MAX_PHOTO) return json({ error: "Фотография должна весить не больше 1 МБ" }, 413, origin);
        const photoBytes = new Uint8Array(await photo.arrayBuffer());
        const type = imageType(photoBytes);
        if (!type) return json({ error: "Поддерживаются только JPEG, PNG и WebP" }, 415, origin);
        const ext = type === "image/jpeg" ? "jpg" : type === "image/png" ? "png" : "webp";
        photoKey = await uploadObject(env, `cover-${id}.${ext}`, photoBytes, type);
      }
      const saveBytes = new Uint8Array(await file.arrayBuffer());
      objectKey = await uploadObject(env, `save-${id}.zip`, saveBytes, "application/zip");
      await env.DB.prepare(
        "INSERT INTO saves (id,title,description,version,tags_json,sha256,object_key,photo_key,delete_token_hash,created_at) VALUES (?,?,?,?,?,?,?,?,?,?)"
      ).bind(id,title,description,parsed.version,JSON.stringify(tags),parsed.hash,objectKey,photoKey,deleteTokenHash,new Date().toISOString()).run();
    } catch (e) {
      if (objectKey) await deleteObject(env, objectKey).catch(() => undefined);
      if (photoKey) await deleteObject(env, photoKey).catch(() => undefined);
      throw e;
    }
    return json({ id, title, version: parsed.version, tags, deleteToken }, 201, origin);
  }

  if (url.pathname === "/api/saves" && request.method === "GET") {
    const q = (url.searchParams.get("q") || "").trim().slice(0,80);
    const version = (url.searchParams.get("version") || "").trim().slice(0,32);
    const tag = (url.searchParams.get("tag") || "").trim().slice(0,24);
    const page = Math.max(1, Math.min(10000, Number(url.searchParams.get("page") || "1") || 1));
    const limit = 20;
    const rows = await env.DB.prepare(
      `SELECT id,title,description,version,tags_json,photo_key,created_at FROM saves
       WHERE (? = '' OR title LIKE '%' || ? || '%' OR description LIKE '%' || ? || '%')
       AND (? = '' OR version = ?)
       AND (? = '' OR EXISTS (SELECT 1 FROM json_each(saves.tags_json) WHERE value = ?))
       ORDER BY created_at DESC LIMIT ? OFFSET ?`
    ).bind(q,q,q,version,version,tag,tag,limit,(page-1)*limit).all();
    const items = (rows.results || []).map((row: any) => ({ id:row.id,title:row.title,description:row.description,version:row.version,
      tags:JSON.parse(String(row.tags_json)),photoUrl:row.photo_key ? `/api/photo/${row.id}` : null,createdAt:row.created_at }));
    return json({ items, page, limit }, 200, origin);
  }

  const detailMatch = url.pathname.match(/^\/api\/saves\/([\w-]+)$/);
  if (detailMatch && request.method === "GET") {
    const row = await env.DB.prepare(
      "SELECT id,title,description,version,tags_json,photo_key,created_at FROM saves WHERE id = ?"
    ).bind(detailMatch[1]).first<any>();
    if (!row) return json({ error: "Сохранение не найдено" }, 404, origin);
    return json({ id:row.id,title:row.title,description:row.description,version:row.version,
      tags:JSON.parse(String(row.tags_json)),photoUrl:row.photo_key ? `/api/photo/${row.id}` : null,createdAt:row.created_at },200,origin);
  }

  const photoMatch = url.pathname.match(/^\/api\/photo\/([\w-]+)$/);
  if (photoMatch && request.method === "GET") {
    const row = await env.DB.prepare("SELECT photo_key FROM saves WHERE id = ?").bind(photoMatch[1]).first<{photo_key:string|null}>();
    if (!row?.photo_key) return json({ error: "Фото не найдено" }, 404, origin);
    let object: Response;
    try { object = await downloadObject(env, row.photo_key); }
    catch { return json({ error: "Фото не найдено" }, 404, origin); }
    return new Response(object.body, { headers: { "content-type": object.headers.get("content-type") || "application/octet-stream",
      "cache-control":"public, max-age=3600", "access-control-allow-origin":origin }});
  }

  const downloadMatch = url.pathname.match(/^\/api\/saves\/([\w-]+)\/download$/);
  if (downloadMatch && request.method === "GET") {
    const row = await env.DB.prepare("SELECT object_key,title FROM saves WHERE id = ?").bind(downloadMatch[1]).first<{object_key:string,title:string}>();
    if (!row) return json({ error: "Сохранение не найдено" }, 404, origin);
    let object: Response;
    try { object = await downloadObject(env, row.object_key); }
    catch { return json({ error: "Файл не найден" }, 404, origin); }
    return new Response(object.body, { headers: { "content-type":"application/zip",
      "content-disposition": `attachment; filename="save-${downloadMatch[1]}.zip"`,
      "access-control-allow-origin":origin, "cache-control":"public, max-age=3600" }});
  }

  const deleteMatch = url.pathname.match(/^\/api\/saves\/([\w-]+)$/);
  if (deleteMatch && request.method === "DELETE") {
    const body = await request.json().catch(() => ({})) as { deleteToken?: string };
    if (!body.deleteToken) return json({ error: "Нужен токен удаления" }, 401, origin);
    const tokenHash = await sha256(encoder.encode(body.deleteToken));
    const row = await env.DB.prepare("SELECT object_key,photo_key FROM saves WHERE id = ? AND delete_token_hash = ?")
      .bind(deleteMatch[1],tokenHash).first<{object_key:string,photo_key:string|null}>();
    if (!row) return json({ error: "Неверный токен или публикация не найдена" }, 403, origin);
    // Delete remote objects first. Keep the D1 row if DBByte rejects a delete,
    // so the publication remains visible and can be retried instead of becoming orphaned.
    await deleteObject(env, row.object_key);
    if (row.photo_key) await deleteObject(env, row.photo_key);
    await env.DB.prepare("DELETE FROM saves WHERE id = ?").bind(deleteMatch[1]).run();
    return json({ deleted:true },200,origin);
  }
  return json({ error: "Маршрут не найден" },404,origin);
}
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const origin = env.ALLOWED_ORIGIN || "*";
    try { return await handle(request,env,origin); }
    catch (error) {
      console.error("API error", error);
      return json({ error:"Внутренняя ошибка сервера" },500,origin);
    }
  },
};
