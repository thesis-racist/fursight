begin;

create or replace function public.update_updated_at_column()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

create or replace function public.handle_google_identity_link()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if new.provider = 'google' then
        update auth.users
        set email_confirmed_at = now()
        where id = new.user_id
          and email_confirmed_at is null;
    end if;

    return new;
end;
$$;

revoke all privileges
on function public.update_updated_at_column()
from public, anon, authenticated, service_role;

revoke all privileges
on function public.handle_google_identity_link()
from public, anon, authenticated, service_role;

revoke all privileges
on function public.rls_auto_enable()
from public, anon, authenticated, service_role;

revoke all privileges
on table public.user_profiles
from public, anon, authenticated;

grant select, insert, update
on table public.user_profiles
to authenticated;

grant all privileges
on table public.user_profiles
to service_role;

drop policy if exists "Users can view own profile"
on public.user_profiles;

drop policy if exists "Users can insert own profile"
on public.user_profiles;

drop policy if exists "Users can update own profile"
on public.user_profiles;

drop policy if exists "Users can delete own profile"
on public.user_profiles;

drop policy if exists user_profiles_select_own
on public.user_profiles;

drop policy if exists user_profiles_insert_own
on public.user_profiles;

drop policy if exists user_profiles_update_own
on public.user_profiles;

create policy user_profiles_select_own
on public.user_profiles
for select
to authenticated
using ((select auth.uid()) = id);

create policy user_profiles_insert_own
on public.user_profiles
for insert
to authenticated
with check ((select auth.uid()) = id);

create policy user_profiles_update_own
on public.user_profiles
for update
to authenticated
using ((select auth.uid()) = id)
with check ((select auth.uid()) = id);

drop policy if exists "Public can view avatars"
on storage.objects;

drop policy if exists "Users can upload own avatar"
on storage.objects;

drop policy if exists "Users can update own avatar"
on storage.objects;

drop policy if exists "Users can delete own avatar"
on storage.objects;

drop policy if exists "Users can view pet images x0itpi_0"
on storage.objects;

drop policy if exists "Users can upload their own pet images"
on storage.objects;

drop policy if exists "Users can delete their own pet images x0itpi_0"
on storage.objects;

drop policy if exists avatars_public_read
on storage.objects;

drop policy if exists avatars_insert_own
on storage.objects;

drop policy if exists avatars_update_own
on storage.objects;

drop policy if exists avatars_delete_own
on storage.objects;

drop policy if exists pet_images_public_read
on storage.objects;

drop policy if exists pet_images_insert_own
on storage.objects;

drop policy if exists pet_images_delete_own
on storage.objects;

create policy avatars_public_read
on storage.objects
for select
to anon, authenticated
using (bucket_id = 'avatars');

create policy avatars_insert_own
on storage.objects
for insert
to authenticated
with check (
    bucket_id = 'avatars'
    and (
        (
            coalesce(
                array_length(storage.foldername(name), 1),
                0
            ) = 0
            and storage.filename(name) like
                ((select auth.uid())::text || '\_%')
                escape '\'
        )
        or
        (storage.foldername(name))[1] =
            (select auth.uid())::text
    )
);

create policy avatars_update_own
on storage.objects
for update
to authenticated
using (
    bucket_id = 'avatars'
    and (
        (
            coalesce(
                array_length(storage.foldername(name), 1),
                0
            ) = 0
            and storage.filename(name) like
                ((select auth.uid())::text || '\_%')
                escape '\'
        )
        or
        (storage.foldername(name))[1] =
            (select auth.uid())::text
    )
)
with check (
    bucket_id = 'avatars'
    and (
        (
            coalesce(
                array_length(storage.foldername(name), 1),
                0
            ) = 0
            and storage.filename(name) like
                ((select auth.uid())::text || '\_%')
                escape '\'
        )
        or
        (storage.foldername(name))[1] =
            (select auth.uid())::text
    )
);

create policy avatars_delete_own
on storage.objects
for delete
to authenticated
using (
    bucket_id = 'avatars'
    and (
        (
            coalesce(
                array_length(storage.foldername(name), 1),
                0
            ) = 0
            and storage.filename(name) like
                ((select auth.uid())::text || '\_%')
                escape '\'
        )
        or
        (storage.foldername(name))[1] =
            (select auth.uid())::text
    )
);

create policy pet_images_public_read
on storage.objects
for select
to anon, authenticated
using (bucket_id = 'pet-images');

create policy pet_images_insert_own
on storage.objects
for insert
to authenticated
with check (
    bucket_id = 'pet-images'
    and (storage.foldername(name))[1] =
        (select auth.uid())::text
);

create policy pet_images_delete_own
on storage.objects
for delete
to authenticated
using (
    bucket_id = 'pet-images'
    and (storage.foldername(name))[1] =
        (select auth.uid())::text
);

commit;
