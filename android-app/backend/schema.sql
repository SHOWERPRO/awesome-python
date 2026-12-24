-- SHOWERPRO Supabase backend foundation
-- Apply only in a new Supabase project after reviewing the project settings.
-- This creates the online data model; it does NOT connect the Android app by itself.

create extension if not exists pgcrypto;

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text not null unique check (char_length(username) between 3 and 24),
  display_name text not null default '',
  avatar_path text,
  created_at timestamptz not null default now()
);

create table if not exists public.posts (
  id uuid primary key default gen_random_uuid(),
  author_id uuid not null references public.profiles(id) on delete cascade,
  body text not null default '' check (char_length(body) <= 5000),
  media_path text,
  media_type text check (media_type in ('image','video') or media_type is null),
  created_at timestamptz not null default now(),
  is_hidden boolean not null default false
);

create table if not exists public.comments (
  id uuid primary key default gen_random_uuid(),
  post_id uuid not null references public.posts(id) on delete cascade,
  author_id uuid not null references public.profiles(id) on delete cascade,
  body text not null check (char_length(body) between 1 and 1500),
  created_at timestamptz not null default now(),
  is_hidden boolean not null default false
);

create table if not exists public.follows (
  follower_id uuid not null references public.profiles(id) on delete cascade,
  followed_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (follower_id, followed_id),
  check (follower_id <> followed_id)
);

create table if not exists public.post_likes (
  user_id uuid not null references public.profiles(id) on delete cascade,
  post_id uuid not null references public.posts(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, post_id)
);

create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null references public.profiles(id) on delete cascade,
  post_id uuid references public.posts(id) on delete cascade,
  comment_id uuid references public.comments(id) on delete cascade,
  reason text not null check (char_length(reason) between 2 and 500),
  status text not null default 'pending' check (status in ('pending','reviewed','dismissed','actioned')),
  created_at timestamptz not null default now(),
  check (post_id is not null or comment_id is not null)
);

create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  recipient_id uuid not null references public.profiles(id) on delete cascade,
  actor_id uuid references public.profiles(id) on delete set null,
  kind text not null check (kind in ('follow','like','comment','moderation')),
  post_id uuid references public.posts(id) on delete cascade,
  created_at timestamptz not null default now(),
  read_at timestamptz
);

create index if not exists posts_created_at_idx on public.posts(created_at desc);
create index if not exists comments_post_created_idx on public.comments(post_id, created_at);
create index if not exists notifications_recipient_created_idx on public.notifications(recipient_id, created_at desc);

alter table public.profiles enable row level security;
alter table public.posts enable row level security;
alter table public.comments enable row level security;
alter table public.follows enable row level security;
alter table public.post_likes enable row level security;
alter table public.reports enable row level security;
alter table public.notifications enable row level security;

create policy "Profiles readable to signed in users" on public.profiles for select to authenticated using (true);
create policy "Users create own profile" on public.profiles for insert to authenticated with check (id = auth.uid());
create policy "Users update own profile" on public.profiles for update to authenticated using (id = auth.uid()) with check (id = auth.uid());

create policy "Signed in users read visible posts" on public.posts for select to authenticated using (not is_hidden or author_id = auth.uid());
create policy "Users create own posts" on public.posts for insert to authenticated with check (author_id = auth.uid());
create policy "Users update own posts" on public.posts for update to authenticated using (author_id = auth.uid()) with check (author_id = auth.uid());
create policy "Users delete own posts" on public.posts for delete to authenticated using (author_id = auth.uid());

create policy "Signed in users read visible comments" on public.comments for select to authenticated using (not is_hidden or author_id = auth.uid());
create policy "Users create own comments" on public.comments for insert to authenticated with check (author_id = auth.uid());
create policy "Users delete own comments" on public.comments for delete to authenticated using (author_id = auth.uid());

create policy "Follows visible to signed in users" on public.follows for select to authenticated using (true);
create policy "Users follow as themselves" on public.follows for insert to authenticated with check (follower_id = auth.uid());
create policy "Users unfollow themselves" on public.follows for delete to authenticated using (follower_id = auth.uid());

create policy "Likes visible to signed in users" on public.post_likes for select to authenticated using (true);
create policy "Users like as themselves" on public.post_likes for insert to authenticated with check (user_id = auth.uid());
create policy "Users remove own likes" on public.post_likes for delete to authenticated using (user_id = auth.uid());

create policy "Users submit own reports" on public.reports for insert to authenticated with check (reporter_id = auth.uid());
create policy "Users see own reports" on public.reports for select to authenticated using (reporter_id = auth.uid());

create policy "Users read own notifications" on public.notifications for select to authenticated using (recipient_id = auth.uid());
create policy "Users mark own notifications read" on public.notifications for update to authenticated using (recipient_id = auth.uid()) with check (recipient_id = auth.uid());

-- Create a private Storage bucket named 'showerpro-media' in Supabase Dashboard.
-- Keep it private; serve media through authenticated, short-lived signed URLs.
-- Do not put the Supabase service-role key in the Android app.
