/**
 * Lumix Anonymous Crash Report Relay (Cloudflare Worker -> Telegram)
 *
 * Setup:
 * 1. Create a Worker in Cloudflare Dashboard -> paste this file -> Deploy.
 * 2. Settings -> Variables and Secrets -> add TWO secrets:
 *    - BOT_TOKEN (Secret): token from @BotFather
 *    - CHAT_ID   (Secret): your personal Telegram numeric ID (or private channel -100...)
 * 3. Open your bot in Telegram and press Start once.
 *    The bot does NOT reply to /start or any user messages (complete silence for everyone else).
 *    Crash notifications are sent ONLY to CHAT_ID.
 */

const MAX_BODY_BYTES = 16 * 1024;
const MAX_STACK_CHARS = 2800;
const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_MAX_PER_IP = 6;

const ipBuckets = new Map();

function escapeHtml(text) {
  return String(text ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;");
}

function isRateLimited(ip) {
  const now = Date.now();
  const entry = ipBuckets.get(ip);
  if (!entry || now - entry.start > RATE_LIMIT_WINDOW_MS) {
    ipBuckets.set(ip, { start: now, count: 1 });
    return false;
  }
  entry.count += 1;
  return entry.count > RATE_LIMIT_MAX_PER_IP;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    // Healthcheck
    if (request.method === "GET" && url.pathname === "/") {
      return new Response("ok", { status: 200 });
    }

    if (request.method !== "POST" || (url.pathname !== "/crash" && url.pathname !== "/")) {
      return new Response("Not Found", { status: 404 });
    }

    if (!env.BOT_TOKEN || !env.CHAT_ID) {
      return new Response("Worker not configured", { status: 500 });
    }

    const clientIp = request.headers.get("CF-Connecting-IP") || "unknown";
    if (isRateLimited(clientIp)) {
      return new Response("Too Many Requests", { status: 429 });
    }

    const raw = await request.text();
    if (!raw || raw.length > MAX_BODY_BYTES) {
      return new Response("Payload Too Large", { status: 413 });
    }

    let payload;
    try {
      payload = JSON.parse(raw);
    } catch {
      return new Response("Invalid JSON", { status: 400 });
    }

    const incidentId = String(payload.incidentId || "").trim().toUpperCase();
    if (!/^LX-[A-Z0-9]{6,10}$/.test(incidentId)) {
      return new Response("Invalid incidentId", { status: 400 });
    }

    const version = escapeHtml(String(payload.appVersion || "unknown").slice(0, 32));
    const platform = escapeHtml(String(payload.platform || "unknown").slice(0, 48));
    const osVersion = escapeHtml(String(payload.osVersion || "").slice(0, 64));
    const arch = escapeHtml(String(payload.arch || "").slice(0, 24));
    const core = escapeHtml(String(payload.coreEngine || "unknown").slice(0, 32));
    const excClass = escapeHtml(String(payload.exceptionClass || "Exception").slice(0, 120));
    const message = escapeHtml(String(payload.message || "").slice(0, 400));
    const stack = escapeHtml(String(payload.stackTrace || "").slice(0, MAX_STACK_CHARS));
    const ts = escapeHtml(String(payload.timestamp || new Date().toISOString()).slice(0, 40));

    const text = [
      `🐞 <b>Lumix Crash Report</b>`,
      `<b>ID:</b> <code>${incidentId}</code>`,
      `<b>Версия:</b> <code>${version}</code>`,
      `<b>Платформа:</b> ${platform}${osVersion ? ` (${osVersion})` : ""}${arch ? ` · ${arch}` : ""}`,
      `<b>Ядро:</b> <code>${core}</code>`,
      `<b>Время:</b> ${ts}`,
      `<b>Ошибка:</b> <code>${excClass}</code>`,
      message ? `<b>Сообщение:</b> ${message}` : null,
      stack ? `\n<pre>${stack}</pre>` : null,
    ]
      .filter(Boolean)
      .join("\n");

    const tgResp = await fetch(`https://api.telegram.org/bot${env.BOT_TOKEN}/sendMessage`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        chat_id: env.CHAT_ID,
        text: text.slice(0, 4000),
        parse_mode: "HTML",
        disable_web_page_preview: true,
      }),
    });

    if (!tgResp.ok) {
      return new Response("Upstream error", { status: 502 });
    }

    return new Response(JSON.stringify({ ok: true, incidentId }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  },
};
