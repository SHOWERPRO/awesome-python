-- SHOWERPRO server-side automation for Supabase
-- Run after ../schema.sql in the Supabase SQL Editor.
-- All notification writes happen inside trusted database triggers, not from Android clients.

create or replace function public.showerpro_create_profile_for_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  requested_username text;
  safe_username text;
begin
  requested_username := coalesce(new.raw_user_meta_data ->> 'username', '');
  safe_username := lower(regexp_replace(requested_username, '[^a-zA-Z0-9_]', '', 'g'));

  if char_length(safe_username) < 3 then
    safe_username := 'user';
  end if;
  -- Add a stable user-specific suffix to avoid collisions between sign-ups.
  safe_username := left(safe_username, 17) || '_' || substr(replace(new.id::text, '-', ''), 1, 6);

  insert into public.profiles (id, username, display_name)
  values (
    new.id,
    safe_username,
    left(coalesce(new.raw_user_meta_data ->> 'display_name', ''), 60)
  )
  on conflict (id) do nothing;

  return new;
end;
$$;

drop trigger if exists showerpro_auth_user_created on auth.users;
create trigger showerpro_auth_user_created
after insert on auth.users
for each row execute function public.showerpro_create_profile_for_new_user();

create or replace function public.showerpro_notify_follow()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if new.follower_id <> new.followed_id then
    insert into public.notifications (recipient_id, actor_id, kind)
    values (new.followed_id, new.follower_id, 'follow');
  end if;
  return new;
end;
$$;

drop trigger if exists showerpro_follow_notification on public.follows;
create trigger showerpro_follow_notification
after insert on public.follows
for each row execute function public.showerpro_notify_follow();

create or replace function public.showerpro_notify_like()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  post_author uuid;
begin
  select author_id into post_author
  from public.posts
  where id = new.post_id and not is_hidden;

  if post_author is not null and post_author <> new.user_id then
    insert into public.notifications (recipient_id, actor_id, kind, post_id)
    values (post_author, new.user_id, 'like', new.post_id);
  end if;
  return new;
end;
$$;

drop trigger if exists showerpro_like_notification on public.post_likes;
create trigger showerpro_like_notification
after insert on public.post_likes
for each row execute function public.showerpro_notify_like();

create or replace function public.showerpro_notify_comment()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  post_author uuid;
begin
  select author_id into post_author
  from public.posts
  where id = new.post_id and not is_hidden;

  if post_author is not null and post_author <> new.author_id then
    insert into public.notifications (recipient_id, actor_id, kind, post_id)
    values (post_author, new.author_id, 'comment', new.post_id);
  end if;
  return new;
end;
$$;

drop trigger if exists showerpro_comment_notification on public.comments;
create trigger showerpro_comment_notification
after insert on public.comments
for each row execute function public.showerpro_notify_comment();

-- Clients can read their own notification rows, but cannot create or rewrite events.
revoke insert, update, delete on public.notifications from anon, authenticated;
grant select on public.notifications to authenticated;
grant update (read_at) on public.notifications to authenticated;

-- Basic anti-abuse limits enforced by the database as a final guard.
alter table public.posts
  add constraint posts_body_length_guard check (char_length(body) <= 5000);
