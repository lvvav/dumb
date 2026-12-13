-- Посты и комментарии. Выполнить в Supabase SQL editor.
create table if not exists public.posts (
  id uuid primary key default gen_random_uuid(),
  author_id uuid not null references auth.users(id) on delete cascade,
  body text not null,
  views int not null default 0,
  created_at timestamptz not null default now()
);
create table if not exists public.post_comments (
  id uuid primary key default gen_random_uuid(),
  post_id uuid not null references public.posts(id) on delete cascade,
  author_id uuid not null references auth.users(id) on delete cascade,
  body text not null,
  created_at timestamptz not null default now()
);
alter table public.posts enable row level security;
alter table public.post_comments enable row level security;
create policy "posts_read" on public.posts for select to authenticated using (true);
create policy "posts_insert_own" on public.posts for insert to authenticated with check (author_id = auth.uid());
create policy "posts_delete_own" on public.posts for delete to authenticated using (author_id = auth.uid());
create policy "comments_read" on public.post_comments for select to authenticated using (true);
create policy "comments_insert_own" on public.post_comments for insert to authenticated with check (author_id = auth.uid());
create policy "comments_delete_own" on public.post_comments for delete to authenticated using (author_id = auth.uid());
create or replace function public.increment_post_views(p_id uuid)
returns void language sql security definer set search_path = public as $$
  update public.posts set views = views + 1 where id = p_id;
$$;
