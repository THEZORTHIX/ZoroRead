-- ZoroRead v0.4.0 — Optional Strict RLS Upgrade (Run AFTER enabling Email Auth in Supabase)
-- Ties user profiles, follow requests, and private cloud backups directly to auth.uid()
-- so nobody can read someone else's backups or edit another user's profile.

drop policy if exists "Update profile" on public.user_profiles;
drop policy if exists "Create profile" on public.user_profiles;
create policy "Create own profile" on public.user_profiles
    for insert to authenticated
    with check (device_id = auth.uid()::text and char_length(handle) between 2 and 24);
create policy "Update own profile" on public.user_profiles
    for update to authenticated
    using (device_id = auth.uid()::text)
    with check (device_id = auth.uid()::text);

drop policy if exists "Send follow request" on public.follows;
drop policy if exists "Accept follow request" on public.follows;
drop policy if exists "Remove follow" on public.follows;
create policy "Send own follow request" on public.follows
    for insert to authenticated
    with check (follower_id = auth.uid()::text);
create policy "Target accepts follow request" on public.follows
    for update to authenticated
    using (target_id = auth.uid()::text)
    with check (target_id = auth.uid()::text);
create policy "Participant removes follow" on public.follows
    for delete to authenticated
    using (follower_id = auth.uid()::text or target_id = auth.uid()::text);

drop policy if exists "Read backup" on public.user_backups;
drop policy if exists "Create backup" on public.user_backups;
drop policy if exists "Update backup" on public.user_backups;
create policy "Read own backup" on public.user_backups
    for select to authenticated
    using (device_id = auth.uid()::text);
create policy "Create own backup" on public.user_backups
    for insert to authenticated
    with check (device_id = auth.uid()::text);
create policy "Update own backup" on public.user_backups
    for update to authenticated
    using (device_id = auth.uid()::text)
    with check (device_id = auth.uid()::text);

drop policy if exists "Host or anon delete ephemeral rooms" on public.chat_rooms;
create policy "Host deletes own ephemeral room" on public.chat_rooms
    for delete to authenticated
    using (is_ephemeral = true and host_device_id = auth.uid()::text);
