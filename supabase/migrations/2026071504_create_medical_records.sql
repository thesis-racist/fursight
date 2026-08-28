begin;

create schema if not exists fursight_private;

revoke all privileges
on schema fursight_private
from public, anon;

create table public.medical_records (
    id uuid not null default gen_random_uuid(),
    user_id uuid not null,
    pet_id uuid not null,
    record_type text not null,
    title text not null,
    occurred_on date not null,
    provider_name text,
    next_due_on date,
    notes text not null default '',
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    constraint medical_records_pkey
        primary key (id),
    constraint medical_records_id_owner_pet_key
        unique (id, user_id, pet_id),
    constraint medical_records_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint medical_records_pet_owner_fkey
        foreign key (pet_id, user_id)
        references public.pets(id, user_id)
        on delete cascade,
    constraint medical_records_type_check
        check (
            record_type in (
                'VACCINATION',
                'DEWORMING',
                'VET_VISIT',
                'DIAGNOSIS',
                'PRESCRIPTION',
                'LAB_RESULT',
                'SURGERY',
                'OTHER'
            )
        ),
    constraint medical_records_title_check
        check (
            char_length(btrim(title)) between 1 and 200
        ),
    constraint medical_records_provider_name_check
        check (
            provider_name is null
            or char_length(btrim(provider_name)) between 1 and 200
        ),
    constraint medical_records_notes_length_check
        check (char_length(notes) <= 5000),
    constraint medical_records_next_due_check
        check (
            next_due_on is null
            or next_due_on >= occurred_on
        )
);

alter table public.medical_records
    enable row level security;

revoke all privileges
on table public.medical_records
from public, anon, authenticated;

grant select, insert, update, delete
on table public.medical_records
to authenticated;

grant all privileges
on table public.medical_records
to service_role;

create policy medical_records_select_own
on public.medical_records
for select
to authenticated
using ((select auth.uid()) = user_id);

create policy medical_records_insert_own
on public.medical_records
for insert
to authenticated
with check ((select auth.uid()) = user_id);

create policy medical_records_update_own
on public.medical_records
for update
to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create policy medical_records_delete_own
on public.medical_records
for delete
to authenticated
using ((select auth.uid()) = user_id);

create index medical_records_user_occurred_created_idx
on public.medical_records (
    user_id,
    occurred_on desc,
    created_at desc
);

create index medical_records_pet_occurred_created_idx
on public.medical_records (
    pet_id,
    occurred_on desc,
    created_at desc
);

create index medical_records_user_next_due_idx
on public.medical_records (
    user_id,
    next_due_on
)
where next_due_on is not null;

create trigger update_medical_records_updated_at
before update on public.medical_records
for each row
execute function public.update_updated_at_column();

create table public.medical_record_attachments (
    id uuid not null default gen_random_uuid(),
    user_id uuid not null,
    pet_id uuid not null,
    medical_record_id uuid not null,
    storage_path text not null,
    original_file_name text not null,
    mime_type text not null,
    size_bytes bigint not null,
    created_at timestamp with time zone not null default now(),
    constraint medical_record_attachments_pkey
        primary key (id),
    constraint medical_record_attachments_storage_path_key
        unique (storage_path),
    constraint medical_record_attachments_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint medical_record_attachments_record_owner_fkey
        foreign key (
            medical_record_id,
            user_id,
            pet_id
        )
        references public.medical_records (
            id,
            user_id,
            pet_id
        )
        on delete cascade,
    constraint medical_record_attachments_path_check
        check (
            char_length(storage_path) <= 1024
            and storage_path like (
                user_id::text
                || '/'
                || pet_id::text
                || '/'
                || medical_record_id::text
                || '/'
                || id::text
                || '.%'
            )
            and position('..' in storage_path) = 0
            and position(chr(92) in storage_path) = 0
        ),
    constraint medical_record_attachments_file_name_check
        check (
            char_length(btrim(original_file_name))
            between 1 and 255
        ),
    constraint medical_record_attachments_mime_type_check
        check (
            mime_type in (
                'application/pdf',
                'image/png',
                'image/jpeg',
                'image/jpg',
                'image/webp'
            )
        ),
    constraint medical_record_attachments_size_check
        check (
            size_bytes between 1 and 10485760
        )
);

alter table public.medical_record_attachments
    enable row level security;

revoke all privileges
on table public.medical_record_attachments
from public, anon, authenticated;

grant select, insert, delete
on table public.medical_record_attachments
to authenticated;

grant all privileges
on table public.medical_record_attachments
to service_role;

create policy medical_record_attachments_select_own
on public.medical_record_attachments
for select
to authenticated
using ((select auth.uid()) = user_id);

create policy medical_record_attachments_insert_own
on public.medical_record_attachments
for insert
to authenticated
with check ((select auth.uid()) = user_id);

create policy medical_record_attachments_delete_own
on public.medical_record_attachments
for delete
to authenticated
using ((select auth.uid()) = user_id);

create index medical_record_attachments_record_created_idx
on public.medical_record_attachments (
    medical_record_id,
    created_at
);

create index medical_record_attachments_user_pet_created_idx
on public.medical_record_attachments (
    user_id,
    pet_id,
    created_at desc
);

create or replace function
fursight_private.is_owned_medical_record_path(
    object_name text
)
returns boolean
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
    folders text[];
    current_user_id uuid;
begin
    current_user_id := auth.uid();

    if current_user_id is null then
        return false;
    end if;

    folders := storage.foldername(object_name);

    if coalesce(array_length(folders, 1), 0) <> 3 then
        return false;
    end if;

    if folders[1] <> current_user_id::text then
        return false;
    end if;

    if storage.filename(object_name) !~*
        '^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}\.[a-z0-9]{1,10}$'
    then
        return false;
    end if;

    begin
        return exists (
            select 1
            from public.medical_records
            where user_id = current_user_id
              and pet_id = folders[2]::uuid
              and id = folders[3]::uuid
        );
    exception
        when invalid_text_representation then
            return false;
    end;
end;
$$;

revoke all privileges
on function
fursight_private.is_owned_medical_record_path(text)
from public, anon, authenticated, service_role;

grant usage
on schema fursight_private
to authenticated;

grant execute
on function
fursight_private.is_owned_medical_record_path(text)
to authenticated;

drop policy if exists medical_record_files_select_own
on storage.objects;

drop policy if exists medical_record_files_insert_own
on storage.objects;

drop policy if exists medical_record_files_delete_own
on storage.objects;

create policy medical_record_files_select_own
on storage.objects
for select
to authenticated
using (
    bucket_id = 'medical-records'
    and fursight_private.is_owned_medical_record_path(name)
);

create policy medical_record_files_insert_own
on storage.objects
for insert
to authenticated
with check (
    bucket_id = 'medical-records'
    and fursight_private.is_owned_medical_record_path(name)
);

create policy medical_record_files_delete_own
on storage.objects
for delete
to authenticated
using (
    bucket_id = 'medical-records'
    and coalesce(
        array_length(storage.foldername(name), 1),
        0
    ) = 3
    and (storage.foldername(name))[1] =
        (select auth.uid())::text
);

commit;
