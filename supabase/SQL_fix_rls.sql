-- Fix: "infinite recursion detected in policy for relation chat_members"
-- Run once in Supabase SQL editor.

create or replace function public.is_chat_member(p_chat uuid)
returns boolean
language sql
security definer
stable
set search_path = public
as $$
  select exists (
    select 1 from public.chat_members m
    where m.chat_id = p_chat and m.user_id = auth.uid()
  );
$$;

do $$
declare r record;
begin
  for r in select policyname from pg_policies
           where schemaname = 'public' and tablename = 'chat_members' and cmd = 'SELECT'
  loop
    execute format('drop policy if exists %I on public.chat_members', r.policyname);
  end loop;
end $$;

create policy "chat_members_select"
on public.chat_members for select
to authenticated
using (user_id = auth.uid() or public.is_chat_member(chat_id));
