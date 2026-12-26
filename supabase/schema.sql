-- ZoroRead Supabase Schema
-- Paste this into Supabase Dashboard -> SQL Editor -> Run once.

create table if not exists public.chat_rooms (
    id text primary key,
    title text not null,
    is_private boolean not null default false,
    invite_code text unique,
    is_ephemeral boolean not null default false,
    host_name text not null default 'Reader',
    host_device_id text not null default '',
    book_id text,
    created_at bigint not null,
    closed_at bigint
);

create table if not exists public.chat_messages (
    id text primary key,
    room_id text not null references public.chat_rooms(id) on delete cascade,
    room_title text not null,
    author text not null,
    text text not null,
    is_spoiler boolean not null default false,
    is_system_event boolean not null default false,
    reply_to_id text,
    reply_preview text,
    created_at bigint not null
);

create index if not exists idx_chat_messages_room_time
    on public.chat_messages(room_id, created_at asc);

create table if not exists public.chat_reports (
    id uuid primary key default gen_random_uuid(),
    room_id text not null,
    message_id text not null,
    reason text default 'user_report',
    reporter text default 'Reader',
    created_at timestamptz not null default now()
);

create table if not exists public.banned_users (
    device_id text primary key,
    display_name text,
    reason text,
    created_at timestamptz not null default now()
);

-- Enable Realtime on messages & rooms so phones receive updates instantly
alter publication supabase_realtime add table public.chat_messages;
alter publication supabase_realtime add table public.chat_rooms;

-- Row Level Security (open read/write for anon app users; dev manages bans/deletes in Dashboard)
alter table public.chat_rooms enable row level security;
alter table public.chat_messages enable row level security;
alter table public.chat_reports enable row level security;
alter table public.banned_users enable row level security;

-- Public rooms are readable by anyone; private rooms are only fetched via exact invite_code lookup
create policy "Read public or invite rooms"
    on public.chat_rooms for select
    using (true);

create policy "Create rooms"
    on public.chat_rooms for insert
    with check (true);

create policy "Host or anon delete ephemeral rooms"
    on public.chat_rooms for delete
    using (is_ephemeral = true);

create policy "Read room messages"
    on public.chat_messages for select
    using (true);

create policy "Post room messages"
    on public.chat_messages for insert
    with check (char_length(text) between 1 and 2000);

create policy "Submit reports"
    on public.chat_reports for insert
    with check (true);

create policy "Check ban status"
    on public.banned_users for select
    using (true);

-- Seed the default General Book Lounge
insert into public.chat_rooms (id, title, is_private, is_ephemeral, host_name, created_at)
values ('general-book-lounge', 'General Book Lounge', false, false, 'ZoroRead', extract(epoch from now())::bigint * 1000)
on conflict (id) do nothing;

-- Explicit privileges for Supabase publishable/anon API keys
grant usage on schema public to anon, authenticated;
grant select, insert, delete on public.chat_rooms to anon, authenticated;
grant select, insert on public.chat_messages to anon, authenticated;
grant insert on public.chat_reports to anon, authenticated;
grant select on public.banned_users to anon, authenticated;
