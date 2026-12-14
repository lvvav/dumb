-- Реакции на сообщения: таблицы не было в базе, поэтому приложение получало ошибку "public.reactions not found".
-- Выполнить в Supabase → SQL Editor. Можно запускать несколько раз.

create table if not exists reactions (
  message_id uuid references messages(id) on delete cascade,
  user_id uuid references profiles(id) on delete cascade,
  emoji text not null,
  created_at timestamptz not null default now(),
  primary key (message_id, user_id, emoji)
);
alter table reactions enable row level security;

drop policy if exists "members read reactions" on reactions;
create policy "members read reactions" on reactions for select to authenticated
  using (exists (
    select 1 from messages m join chat_members c on c.chat_id = m.chat_id
    where m.id = reactions.message_id and c.user_id = auth.uid()));

drop policy if exists "own reactions insert" on reactions;
create policy "own reactions insert" on reactions for insert to authenticated
  with check (user_id = auth.uid());

drop policy if exists "own reactions delete" on reactions;
create policy "own reactions delete" on reactions for delete to authenticated
  using (user_id = auth.uid());

alter table reactions replica identity full;
do $$ begin
  alter publication supabase_realtime add table reactions;
exception when duplicate_object then null; end $$;
