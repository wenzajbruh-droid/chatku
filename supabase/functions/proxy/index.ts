// Meneruskan request ke penyedia AI (menghindari blokir CORS). Hanya host tetap ini.
const BASE: Record<string, string> = {
  vikey: "https://api.vikey.ai/v1",
  runcomputer: "https://api.runcomputer.id/v1",
};
const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};
const fail = (status: number, message: string) =>
  Response.json({ error: { message } }, { status, headers: cors });

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  const { provider, key, path, body } = await req.json().catch(() => ({}));
  if (!Object.hasOwn(BASE, provider) || !["models", "chat/completions"].includes(path) || !key) {
    return fail(400, "Penyedia atau API key belum diisi");
  }
  try {
    const r = await fetch(`${BASE[provider]}/${path}`, {
      method: path === "models" ? "GET" : "POST",
      headers: { Authorization: `Bearer ${key}`, "Content-Type": "application/json" },
      body: path === "models" ? undefined : JSON.stringify(body),
    });
    return new Response(r.body, {
      status: r.status,
      headers: { ...cors, "Content-Type": r.headers.get("Content-Type") ?? "application/json" },
    });
  } catch {
    return fail(502, "Penyedia tidak bisa dihubungi");
  }
});
