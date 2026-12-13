-- Удаление сообщений «только у себя». Выполнить в Supabase SQL editor.
create table if not exists public.message_hidden (
  message_id uuid references public.messages(id) on delete cascade,
  user_id uuid references auth.users(id) on delete cascade,
  primary key (message_id, user_id)
);
alter table public.message_hidden enable row level security;
create policy "hidden_select_own" on public.message_hidden for select to authenticated using (user_id = auth.uid());
create policy "hidden_insert_own" on public.message_hidden for insert to authenticated with check (user_id = auth.uid());
