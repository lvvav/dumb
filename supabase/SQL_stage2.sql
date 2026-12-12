-- Этап 2: статусы сообщений, закрепление, пересылка, реакции и статусы в реальном времени.
-- Выполнить в Supabase → SQL Editor после SQL_messages_v2.sql.

alter table messages add column if not exists pinned_at timestamptz;
alter table messages add column if not exists forwarded boolean not null default false;

-- Статусы: доставлено (приложение получило сообщение) и прочитано (чат открыт)
create table if not exists message_receipts (
  message_id uuid references messages(id) on delete cascade,
  user_id uuid references profiles(id) on delete cascade,
  delivered_at timestamptz,
  read_at timestamptz,
  primary key (message_id, user_id)
);
alter table message_receipts enable row level security;

create policy "members read receipts" on message_receipts for select to authenticated
  using (exists (
    select 1 from messages m join chat_members c on c.chat_id = m.chat_id
    where m.id = message_receipts.message_id and c.user_id = auth.uid()));
create policy "own receipts insert" on message_receipts for insert to authenticated
  with check (user_id = auth.uid());
create policy "own receipts update" on message_receipts for update to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());

-- Закрепление: любой участник чата может закрепить или открепить сообщение.
-- Обычный UPDATE разрешён только автору, поэтому используем функцию с проверкой членства.
create or replace function set_pinned(p_message uuid, p_pinned boolean)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not exists (
    select 1 from messages m join chat_members c on c.chat_id = m.chat_id
    where m.id = p_message and c.user_id = auth.uid()
  ) then
    raise exception 'not a member of this chat';
  end if;
  update messages set pinned_at = case when p_pinned then now() else null end where id = p_message;
end $$;

-- Реакции и статусы передаются в реальном времени
alter table reactions replica identity full;
alter table message_receipts replica identity full;
do $$ begin
  alter publication supabase_realtime add table reactions;
exception when duplicate_object then null; end $$;
do $$ begin
  alter publication supabase_realtime add table message_receipts;
exception when duplicate_object then null; end $$;
