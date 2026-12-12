-- Токены устройств для пушей
create table device_tokens (
  token text primary key,
  user_id uuid references profiles(id) on delete cascade,
  created_at timestamptz default now()
);
alter table device_tokens enable row level security;
create policy "own tokens" on device_tokens for all to authenticated
  using (user_id = auth.uid()) with check (user_id = auth.uid());
