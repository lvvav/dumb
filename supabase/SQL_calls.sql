create table calls (
  id uuid primary key default gen_random_uuid(),
  chat_id uuid references chats(id) on delete cascade,
  caller_id uuid references profiles(id) on delete set null,
  status text not null default 'ringing' check (status in ('ringing', 'active', 'ended')),
  created_at timestamptz default now()
);
alter table calls enable row level security;
alter table calls replica identity full;
create policy "members read calls" on calls for select to authenticated
  using (exists (select 1 from chat_members m where m.chat_id = calls.chat_id and m.user_id = auth.uid()));
create policy "members start calls" on calls for insert to authenticated
  with check (caller_id = auth.uid() and exists (select 1 from chat_members m where m.chat_id = calls.chat_id and m.user_id = auth.uid()));
create policy "members update calls" on calls for update to authenticated
  using (exists (select 1 from chat_members m where m.chat_id = calls.chat_id and m.user_id = auth.uid()));
alter publication supabase_realtime add table calls;
