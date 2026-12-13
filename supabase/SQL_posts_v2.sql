-- Лайки и архив постов. Выполнить в Supabase SQL editor (после SQL_posts.sql).
create table if not exists public.post_likes (
  post_id uuid references public.posts(id) on delete cascade,
  user_id uuid references auth.users(id) on delete cascade,
  primary key (post_id, user_id)
);
alter table public.posts add column if not exists archived boolean not null default false;
alter table public.post_likes enable row level security;
create policy "likes_read" on public.post_likes for select to authenticated using (true);
create policy "likes_insert_own" on public.post_likes for insert to authenticated with check (user_id = auth.uid());
create policy "likes_delete_own" on public.post_likes for delete to authenticated using (user_id = auth.uid());
create policy "posts_update_own" on public.posts for update to authenticated using (author_id = auth.uid()) with check (author_id = auth.uid());
