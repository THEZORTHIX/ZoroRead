-- ZoroRead v0.9.0 — Temporary Book Drop (Upload PDF -> Friend Downloads -> Auto-Delete from Server)
-- Paste into Supabase Dashboard -> SQL Editor -> New Query -> Run once.

create table if not exists public.book_transfers (
    id text primary key,
    sender_id text not null,
    sender_handle text not null,
    sender_name text not null,
    recipient_handle text not null,
    title text not null,
    author text not null default 'Shared Book',
    format text not null default 'PDF',
    storage_path text not null,
    size_bytes bigint not null default 0,
    created_at bigint not null
);

create index if not exists idx_book_transfers_recipient
    on public.book_transfers(recipient_handle, created_at desc);

alter table public.book_transfers enable row level security;

create policy "Read book transfers" on public.book_transfers for select using (true);
create policy "Create book transfer" on public.book_transfers for insert with check (true);
create policy "Delete received book transfer" on public.book_transfers for delete using (true);

grant select, insert, delete on public.book_transfers to anon, authenticated;

-- Create private storage bucket for temporary book drops (auto-deleted after recipient downloads)
insert into storage.buckets (id, name, public, file_size_limit)
values ('book-drops', 'book-drops', false, 26214400)
on conflict (id) do nothing;

create policy "Upload book drop"
    on storage.objects for insert
    with check (bucket_id = 'book-drops');

create policy "Download book drop"
    on storage.objects for select
    using (bucket_id = 'book-drops');

create policy "Auto-delete book drop"
    on storage.objects for delete
    using (bucket_id = 'book-drops');
