-- ZoroRead v0.3.0 — Social Profiles, Follow Requests & Cloud Backup Schema
-- Paste into Supabase Dashboard -> SQL Editor -> New Query -> Run once.

create table if not exists public.user_profiles (
    device_id text primary key,
    handle text unique not null,
    display_name text not null,
    bio text not null default '',
    is_private boolean not null default true,
    currently_reading text,
    reading_progress integer not null default 0,
    updated_at bigint not null
);

create table if not exists public.follows (
    id text primary key, -- "{follower_id}::{target_id}"
    follower_id text not null references public.user_profiles(device_id) on delete cascade,
    follower_handle text not null,
    follower_name text not null,
    target_id text not null references public.user_profiles(device_id) on delete cascade,
    target_handle text not null,
    target_name text not null,
    status text not null check (status in ('pending', 'accepted')),
    created_at bigint not null
);

create index if not exists idx_follows_target on public.follows(target_id, status);
create index if not exists idx_follows_follower on public.follows(follower_id, status);

create table if not exists public.user_backups (
    device_id text primary key,
    handle text not null,
    backup_json text not null,
    updated_at bigint not null
);

-- Enable Row Level Security
alter table public.user_profiles enable row level security;
alter table public.follows enable row level security;
alter table public.user_backups enable row level security;

create policy "Read profiles" on public.user_profiles for select using (true);
create policy "Create profile" on public.user_profiles for insert with check (char_length(handle) between 2 and 24);
create policy "Update profile" on public.user_profiles for update using (true) with check (true);

create policy "Read follows" on public.follows for select using (true);
create policy "Send follow request" on public.follows for insert with check (true);
create policy "Accept follow request" on public.follows for update using (true) with check (true);
create policy "Remove follow" on public.follows for delete using (true);

create policy "Read backup" on public.user_backups for select using (true);
create policy "Create backup" on public.user_backups for insert with check (true);
create policy "Update backup" on public.user_backups for update using (true) with check (true);

-- Explicit privileges for Supabase publishable/anon API keys
grant select, insert, update on public.user_profiles to anon, authenticated;
grant select, insert, update, delete on public.follows to anon, authenticated;
grant select, insert, update on public.user_backups to anon, authenticated;
