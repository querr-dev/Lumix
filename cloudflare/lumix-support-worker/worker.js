/**
 * Lumix Support Bot (Cloudflare Worker <-> Telegram Webhook)
 *
 * Zero-DB, zero-KV, 100% free (up to 100k req/day on Cloudflare Workers).
 * Keeps your personal Telegram account completely private.
 *
 * Setup (takes ~2 minutes):
 * 1. Create a new bot in @BotFather -> copy BOT_TOKEN.
 * 2. Create a Worker in Cloudflare Dashboard (e.g. `lumix-support`) -> paste this file -> Deploy.
 * 3. Worker Settings -> Variables and Secrets -> add secrets:
 *    - BOT_TOKEN       (Secret): token from @BotFather
 *    - ADMIN_CHAT_ID   (Secret): your personal Telegram numeric ID
 *    - WEBHOOK_SECRET  (Secret, optional): any random string (recommended)
 * 4. Register the webhook (open once in browser, replacing placeholders):
 *    https://api.telegram.org/bot<BOT_TOKEN>/setWebhook?url=https://<WORKER_DOMAIN>/webhook&secret_token=<WEBHOOK_SECRET>
 * 5. Open your bot in Telegram and press Start once.
 *
 * Usage:
 * - Any user message (text, photo, screenshot, document, voice, video) is forwarded to ADMIN_CHAT_ID
 *   with a `#u<user_id>` tag (plus detected `#LX-XXXXXX` crash ID if mentioned).
 * - To reply to a user: simply press Reply on their ticket message in Telegram and send text/photo/file.
 * - Your personal Telegram username and ID are NEVER shown to users.
 */

const RATE_LIMIT_WINDOW_MS = 60_000;
const RATE_LIMIT_MAX_PER_USER = 6;
const userBuckets = new Map();

function escapeHtml(text) {
  return String(text ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;");
}

function isRateLimited(userId) {
  const now = Date.now();
  const entry = userBuckets.get(userId);
  if (!entry || now - entry.start > RATE_LIMIT_WINDOW_MS) {
    userBuckets.set(userId, { start: now, count: 1 });
    return false;
  }
  entry.count += 1;
  return entry.count > RATE_LIMIT_MAX_PER_USER;
}

function extractUserIdFromTicket(message) {
  const text = message?.text || message?.caption || "";
  const match = text.match(/#u(\d+)/);
  return match ? Number(match[1]) : null;
}

function extractCrashId(text) {
  const match = String(text ?? "").toUpperCase().match(/\bLX-[A-Z0-9]{4,10}\b/);
  return match ? match[0] : null;
}

async function tgCall(botToken, method, payload) {
  const resp = await fetch(`https://api.telegram.org/bot${botToken}/${method}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return resp.json().catch(() => ({ ok: false }));
}

function ticketCloseMarkup(userId) {
  return {
    inline_keyboard: [[{ text: "✅ Закрыть обращение", callback_data: `close:${userId}` }]],
  };
}

function formatUserHeader(from, crashId) {
  const fullName = [from.first_name, from.last_name].filter(Boolean).join(" ").trim() || "Пользователь";
  const handle = from.username ? ` (@${from.username})` : "";
  const crashLine = crashId ? `\n🐞 <b>ID сбоя:</b> <code>${escapeHtml(crashId)}</code>` : "";
  return `💬 <b>Обращение</b> #u${from.id}\n👤 ${escapeHtml(fullName)}${escapeHtml(handle)}${crashLine}`;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    // Healthcheck
    if (request.method === "GET" && url.pathname === "/") {
      return new Response("lumix-support ok", { status: 200 });
    }

    if (request.method !== "POST" || url.pathname !== "/webhook") {
      return new Response("Not found", { status: 404 });
    }

    // Mandatory secret token check
    if (!env.WEBHOOK_SECRET) {
      return new Response("Missing WEBHOOK_SECRET", { status: 500 });
    }
    const provided = request.headers.get("X-Telegram-Bot-Api-Secret-Token");
    if (!provided || provided !== env.WEBHOOK_SECRET) {
      return new Response("Forbidden", { status: 403 });
    }

    const botToken = env.BOT_TOKEN;
    const adminChatId = Number(env.ADMIN_CHAT_ID);
    if (!botToken || !adminChatId) {
      return new Response("Missing BOT_TOKEN or ADMIN_CHAT_ID", { status: 500 });
    }

    let update;
    try {
      update = await request.json();
    } catch {
      return new Response("Bad JSON", { status: 400 });
    }

    // ─── CALLBACK QUERY (admin pressed "Закрыть обращение") ──────────────────
    const cb = update?.callback_query;
    if (cb && cb.from && cb.data) {
      const cbFromId = cb.from.id;
      const cbChatId = cb.message?.chat?.id;
      const isCbAdmin = cbFromId === adminChatId || cbChatId === adminChatId;

      if (!isCbAdmin) {
        await tgCall(botToken, "answerCallbackQuery", {
          callback_query_id: cb.id,
          text: "Недостаточно прав",
          show_alert: true,
        });
        return new Response("ok", { status: 200 });
      }

      if (cb.data.startsWith("close:")) {
        const targetUserId = Number(cb.data.slice("close:".length));
        if (targetUserId > 0) {
          // Notify user that the ticket is closed
          await tgCall(botToken, "sendMessage", {
            chat_id: targetUserId,
            text: "✅ Ваше обращение закрыто. Если появятся новые вопросы — просто напишите сюда снова!",
          });

          // Mark ticket message as closed and remove the button
          const originalText = cb.message?.text || "";
          const originalCaption = cb.message?.caption || "";
          if (originalText) {
            await tgCall(botToken, "editMessageText", {
              chat_id: cbChatId,
              message_id: cb.message.message_id,
              parse_mode: "HTML",
              text: `${escapeHtml(originalText)}\n\n━━━━━━━━━━━━━━\n✅ <b>Обращение закрыто</b>`,
              reply_markup: { inline_keyboard: [] },
            });
          } else if (originalCaption) {
            await tgCall(botToken, "editMessageCaption", {
              chat_id: cbChatId,
              message_id: cb.message.message_id,
              parse_mode: "HTML",
              caption: `${escapeHtml(originalCaption)}\n\n━━━━━━━━━━━━━━\n✅ <b>Обращение закрыто</b>`,
              reply_markup: { inline_keyboard: [] },
            });
          } else {
            await tgCall(botToken, "editMessageReplyMarkup", {
              chat_id: cbChatId,
              message_id: cb.message.message_id,
              reply_markup: { inline_keyboard: [] },
            });
          }
        }

        await tgCall(botToken, "answerCallbackQuery", {
          callback_query_id: cb.id,
          text: "Обращение закрыто ✅",
        });
      }
      return new Response("ok", { status: 200 });
    }

    const msg = update?.message;
    if (!msg || !msg.from) {
      return new Response("ok", { status: 200 });
    }

    const chatId = msg.chat?.id;
    const fromId = msg.from.id;
    const isAdmin = fromId === adminChatId || chatId === adminChatId;

    // ─── ADMIN FLOW (replying to a user) ──────────────────────────────────────
    if (isAdmin) {
      if (msg.text === "/start" || msg.text === "/help") {
        await tgCall(botToken, "sendMessage", {
          chat_id: adminChatId,
          parse_mode: "HTML",
          text:
            "🛠 <b>Режим администратора поддержки Lumix</b>\n\n" +
            "Чтобы ответить пользователю, просто нажмите <b>Ответить (Reply)</b> на его обращение и отправьте текст, фото или файл.\n" +
            "Пользователь не увидит ваш аккаунт.",
        });
        return new Response("ok", { status: 200 });
      }

      const replied = msg.reply_to_message;
      if (!replied) {
        return new Response("ok", { status: 200 });
      }

      const targetUserId = extractUserIdFromTicket(replied);
      if (!targetUserId) {
        await tgCall(botToken, "sendMessage", {
          chat_id: adminChatId,
          text: "⚠️ Не удалось найти тег #u<id> в сообщении, на которое вы ответили.",
          reply_to_message_id: msg.message_id,
        });
        return new Response("ok", { status: 200 });
      }

      // Copy admin's reply (text, photo, document, voice, video, sticker) to user anonymously
      const copyRes = await tgCall(botToken, "copyMessage", {
        chat_id: targetUserId,
        from_chat_id: chatId,
        message_id: msg.message_id,
      });

      await tgCall(botToken, "sendMessage", {
        chat_id: adminChatId,
        reply_to_message_id: msg.message_id,
        text: copyRes?.ok
          ? `✅ Ответ отправлен пользователю #u${targetUserId}`
          : `❌ Не удалось отправить ответ (${copyRes?.description || "пользователь заблокировал бота"})`,
      });
      return new Response("ok", { status: 200 });
    }

    // ─── USER FLOW (sending question / screenshot / crash ID) ─────────────────
    if (msg.text === "/start") {
      await tgCall(botToken, "sendMessage", {
        chat_id: chatId,
        parse_mode: "HTML",
        text:
          "👋 <b>Поддержка Lumix</b>\n\n" +
          "Опишите вашу проблему или вопрос — можно прикрепить скриншот, файл или ID сбоя (например, <code>LX-XXXXXX</code> из раздела «Диагностика»).\n\n" +
          "ℹ️ <i>Lumix — VPN-клиент без собственных серверов. По вопросам тарифов и ключей обращайтесь к вашему провайдеру.</i>",
      });
      return new Response("ok", { status: 200 });
    }

    if (isRateLimited(fromId)) {
      await tgCall(botToken, "sendMessage", {
        chat_id: chatId,
        text: "⏳ Слишком много сообщений подряд. Подождите минуту и попробуйте снова.",
      });
      return new Response("ok", { status: 200 });
    }

    const rawText = msg.text || msg.caption || "";
    const crashId = extractCrashId(rawText);
    const header = formatUserHeader(msg.from, crashId);

    // Text message -> single clean ticket message with inline "Закрыть обращение" button
    if (msg.text) {
      await tgCall(botToken, "sendMessage", {
        chat_id: adminChatId,
        parse_mode: "HTML",
        text: `${header}\n\n${escapeHtml(msg.text)}`,
        reply_markup: ticketCloseMarkup(fromId),
      });
    } else {
      // Media message (photo / doc / video / voice) -> send header ticket + copy media right below
      const headerRes = await tgCall(botToken, "sendMessage", {
        chat_id: adminChatId,
        parse_mode: "HTML",
        text: rawText ? `${header}\n\n${escapeHtml(rawText)}` : header,
        reply_markup: ticketCloseMarkup(fromId),
      });
      await tgCall(botToken, "copyMessage", {
        chat_id: adminChatId,
        from_chat_id: chatId,
        message_id: msg.message_id,
        ...(headerRes?.result?.message_id
          ? { reply_to_message_id: headerRes.result.message_id }
          : {}),
      });
    }

    await tgCall(botToken, "sendMessage", {
      chat_id: chatId,
      text: "✅ Сообщение передано в поддержку Lumix. Ответ придёт прямо сюда.",
    });

    return new Response("ok", { status: 200 });
  },
};
