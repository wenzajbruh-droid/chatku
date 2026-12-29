// Meneruskan request ke penyedia AI. Di Vercel karena batasnya 300 dtk (Supabase gratis ~150 dtk).
export const maxDuration = 300;

const BASE = { vikey: "https://api.vikey.ai/v1", runcomputer: "https://api.runcomputer.id/v1" };
const SUPABASE = "https://inbpwtcrimafhmsiecwy.supabase.co";
const ANON = "sb_publishable_U4ysIKv5-e-cujozON4mHg_sBRDFAVe";
const fail = (status, message) => Response.json({ error: { message } }, { status });

export async function POST(req) {
  // hanya pengguna yang sudah login, supaya tidak jadi proxy terbuka
  const user = await fetch(SUPABASE + "/auth/v1/user", { headers: { apikey: ANON, Authorization: req.headers.get("authorization") ?? "" } });
  if (!user.ok) return fail(401, "Sesi habis, silakan masuk lagi");
  const { provider, key, path, body } = await req.json().catch(() => ({}));
  if (!Object.hasOwn(BASE, provider) || !["models", "chat/completions"].includes(path) || !key) {
    return fail(400, "Penyedia atau API key belum diisi");
  }
  try {
    const r = await fetch(`${BASE[provider]}/${path}`, {
      method: path === "models" ? "GET" : "POST",
      headers: { Authorization: `Bearer ${key}`, "Content-Type": "application/json" },
      body: path === "models" ? undefined : JSON.stringify(body),
      signal: req.signal,
    });
    return new Response(r.body, { status: r.status, headers: { "Content-Type": r.headers.get("Content-Type") ?? "application/json" } });
  } catch {
    return fail(502, "Penyedia tidak bisa dihubungi");
  }
}
