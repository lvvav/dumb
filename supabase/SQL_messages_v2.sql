-- Ответы, правка, удаление сообщений
alter table messages add column if not exists reply_to uuid references messages(id) on delete set null;
alter table messages add column if not exists edited_at timestamptz;
alter table messages add column if not exists deleted boolean not null default false;
alter table messages replica identity full;

-- Редактировать и удалять можно только свои сообщения
create policy "own messages update" on messages for update to authenticated
  using (sender_id = auth.uid()) with check (sender_id = auth.uid());

-- Реакции
create table if not exists reactions (
  message_id uuid references messages(id) on delete cascade,
  user_id uuid references profiles(id) on delete cascade,
  emoji text not null,
  created_at timestamptz default now(),
  primary key (message_id, user_id, emoji)
);
alter table reactions enable row level security;
create policy "members read reactions" on reactions for select to authenticated
  using (exists (
    select 1 from messages m join chat_members c on c.chat_id = m.chat_id
    where m.id = reactions.message_id and c.user_id = auth.uid()));
create policy "own reactions insert" on reactions for insert to authenticated
  with check (user_id = auth.uid());
create policy "own reactions delete" on reactions for delete to authenticated
  using (user_id = auth.uid());
