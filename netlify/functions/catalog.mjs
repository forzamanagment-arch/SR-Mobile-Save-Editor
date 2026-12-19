export default async (request) => {
  const url = new URL(request.url);
  if (url.pathname.endsWith("/health") && request.method === "GET") {
    return new Response(JSON.stringify({ ok: true, service: "srml-save-catalog", phase: "migration" }), {
      status: 200,
      headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" },
    });
  }
  return new Response(JSON.stringify({ error: "Catalog migration is not complete yet" }), {
    status: 503,
    headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" },
  });
};
