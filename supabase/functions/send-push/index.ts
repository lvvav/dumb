// Вызывается базой: при новом сообщении (таблица messages) и при новом звонке (таблица calls).
// Секреты: FCM_PROJECT_ID, FCM_SERVICE_ACCOUNT, SUPABASE_SERVICE_ROLE_KEY (есть по умолчанию).
import { GoogleAuth } from "npm:google-auth-library@9";
import { createClient } from "npm:@supabase/supabase-js@2";

Deno.serve(async (req) => {
  const payload = await req.json();
  const record = payload.record;
  const isCall = payload.table === "calls";
  const senderId = isCall ? record.caller_id : record.sender_id;

  const sb = createClient(Deno.env.get("SUPABASE_URL")!, Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!);

  const { data: members } = await sb.from("chat_members").select("user_id")
    .eq("chat_id", record.chat_id).neq("user_id", senderId);
  const userIds = (members ?? []).map((m) => m.user_id);
  if (userIds.length === 0) return new Response("no recipients");

  const { data: tokens } = await sb.from("device_tokens").select("token").in("user_id", userIds);
  if (!tokens || tokens.length === 0) return new Response("no devices");

  const auth = new GoogleAuth({
    credentials: JSON.parse(Deno.env.get("FCM_SERVICE_ACCOUNT")!),
    scopes: ["https://www.googleapis.com/auth/firebase.messaging"],
  });
  const access = (await (await auth.getClient()).getAccessToken()).token;
  const url = `https://fcm.googleapis.com/v1/projects/${Deno.env.get("FCM_PROJECT_ID")}/messages:send`;

  await Promise.all(tokens.map((t) => {
    // Звонок — только данные (без notification), чтобы приложение само показало экран вызова
    const message = isCall
      ? { token: t.token, android: { priority: "high" }, data: { type: "call", call_id: record.id, chat_id: record.chat_id } }
      : { token: t.token, notification: { title: "Bloom", body: "Новое сообщение" }, data: { chat_id: record.chat_id } };
    return fetch(url, {
      method: "POST",
      headers: { Authorization: `Bearer ${access}`, "Content-Type": "application/json" },
      body: JSON.stringify({ message }),
    });
  }));
  return new Response("sent");
});
