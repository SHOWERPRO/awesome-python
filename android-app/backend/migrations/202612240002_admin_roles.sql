-- SHOWERPRO administrator role.
-- The first administrator is assigned manually by the project owner in Supabase SQL Editor.
-- Never expose this table to client-side writes or ship a service-role key in the Android app.

create table if not exists public.app_roles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  role text not null check (role in ('admin','moderator')),
  created_at timestamptz not null default now()
);

alter table public.app_roles enable row level security;
revoke all on public.app_roles from anon, authenticated;

create or replace function public.is_showerpro_admin()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from public.app_roles r
    where r.user_id = auth.uid()
      and r.role = 'admin'
  );
$$;

revoke all on function public.is_showerpro_admin() from public;
grant execute on function public.is_showerpro_admin() to authenticated;

create policy "Admins moderate posts"
on public.posts for update to authenticated
using (public.is_showerpro_admin())
with check (public.is_showerpro_admin());

create policy "Admins moderate comments"
on public.comments for update to authenticated
using (public.is_showerpro_admin())
with check (public.is_showerpro_admin());

create policy "Admins review reports"
on public.reports for select to authenticated
using (public.is_showerpro_admin());

create policy "Admins update reports"
on public.reports for update to authenticated
using (public.is_showerpro_admin())
with check (public.is_showerpro_admin());

-- After the owner creates the SHOWERPRO account, assign its auth.users UUID:
-- insert into public.app_roles (user_id, role)
-- values ('PASTE-SHOWERPRO-AUTH-USER-UUID-HERE', 'admin')
-- on conflict (user_id) do update set role = excluded.role;
