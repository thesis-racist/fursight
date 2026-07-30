begin;

alter table public.medical_record_attachments
    add constraint
        medical_record_attachments_extension_matches_mime_check
    check (
        (
            mime_type = 'application/pdf'
            and lower(storage_path) ~ '[.]pdf$'
        )
        or (
            mime_type = 'image/png'
            and lower(storage_path) ~ '[.]png$'
        )
        or (
            mime_type in ('image/jpeg', 'image/jpg')
            and lower(storage_path) ~ '[.](jpg|jpeg)$'
        )
        or (
            mime_type = 'image/webp'
            and lower(storage_path) ~ '[.]webp$'
        )
    )
    not valid;

alter table public.medical_record_attachments
    validate constraint
        medical_record_attachments_extension_matches_mime_check;

alter table public.medical_record_attachments
    add constraint
        medical_record_attachments_original_file_name_safe_check
    check (
        position('/' in original_file_name) = 0
        and position(chr(92) in original_file_name) = 0
        and original_file_name !~ '[[:cntrl:]]'
    )
    not valid;

alter table public.medical_record_attachments
    validate constraint
        medical_record_attachments_original_file_name_safe_check;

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
        '^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}[.](pdf|png|jpe?g|webp)$'
    then
        return false;
    end if;

    begin
        return exists (
            select 1
            from public.medical_record_attachments as attachment
            where attachment.user_id = current_user_id
              and attachment.pet_id = folders[2]::uuid
              and attachment.medical_record_id = folders[3]::uuid
              and attachment.storage_path = object_name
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
    and storage.filename(name) ~*
        '^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}[.](pdf|png|jpe?g|webp)$'
);

commit;
