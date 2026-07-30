begin;

create extension if not exists pgtap with schema extensions;

select plan(14);

select ok(
    exists (
        select 1
        from storage.buckets
        where id = 'medical-records'
          and public is false
          and file_size_limit = 10485760
          and allowed_mime_types @> array[
              'application/pdf',
              'image/png',
              'image/jpeg',
              'image/jpg',
              'image/webp'
          ]::text[]
    ),
    'medical-records bucket is private with expected limits'
);

select ok(
    to_regprocedure(
        'fursight_private.is_owned_medical_record_path(text)'
    ) is not null,
    'medical-record path ownership helper exists'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'fursight_private.is_owned_medical_record_path(text)'::regprocedure
    ),
    true,
    'medical-record path helper is security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'fursight_private.is_owned_medical_record_path(text)'::regprocedure
    ),
    'medical-record path helper has a controlled search_path'
);

select is(
    has_function_privilege(
        'authenticated',
        'fursight_private.is_owned_medical_record_path(text)',
        'EXECUTE'
    ),
    true,
    'authenticated may execute the private policy helper'
);

select is(
    has_function_privilege(
        'anon',
        'fursight_private.is_owned_medical_record_path(text)',
        'EXECUTE'
    ),
    false,
    'anon cannot execute the private policy helper'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname in (
              'medical_record_files_select_own',
              'medical_record_files_insert_own',
              'medical_record_files_delete_own'
          )
    ),
    3,
    'three medical-record Storage policies exist'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname =
              'medical_record_files_select_own'
          and cmd = 'SELECT'
          and 'authenticated' = any(roles)
          and qual like
              '%is_owned_medical_record_path%'
    ),
    'medical-record file read requires record ownership'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname =
              'medical_record_files_insert_own'
          and cmd = 'INSERT'
          and 'authenticated' = any(roles)
          and with_check like
              '%is_owned_medical_record_path%'
    ),
    'medical-record file upload requires record ownership'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname =
              'medical_record_files_delete_own'
          and cmd = 'DELETE'
          and 'authenticated' = any(roles)
          and qual like '%auth.uid%'
          and qual like '%foldername%'
    ),
    'medical-record file deletion requires the user folder'
);

insert into auth.users (
    id,
    email
)
values (
    '51111111-1111-4111-8111-111111111111',
    'phase18-storage-user@example.test'
);

insert into public.pets (
    id,
    user_id,
    species,
    name,
    breed,
    sex,
    birth_date_millis
)
values (
    '5aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '51111111-1111-4111-8111-111111111111',
    'DOG',
    'Storage Policy Pet',
    'Mixed',
    'Unknown',
    0
);

insert into public.medical_records (
    id,
    user_id,
    pet_id,
    record_type,
    title,
    occurred_on
)
values (
    '5baaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '51111111-1111-4111-8111-111111111111',
    '5aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    'OTHER',
    'Storage policy record',
    current_date
);

insert into public.medical_record_attachments (
    id,
    user_id,
    pet_id,
    medical_record_id,
    storage_path,
    original_file_name,
    mime_type,
    size_bytes
)
values (
    '5c111111-1111-4111-8111-111111111111',
    '51111111-1111-4111-8111-111111111111',
    '5aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '5baaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '51111111-1111-4111-8111-111111111111/'
        || '5aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '5baaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '5c111111-1111-4111-8111-111111111111.pdf',
    'registered-storage-policy-file.pdf',
    'application/pdf',
    1024
);

set local role authenticated;
set local request.jwt.claim.sub =
    '51111111-1111-4111-8111-111111111111';

select is(
    fursight_private.is_owned_medical_record_path(
        '51111111-1111-4111-8111-111111111111/'
        || '5aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '5baaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '5c111111-1111-4111-8111-111111111111.pdf'
    ),
    true,
    'owned record path is accepted'
);

select is(
    fursight_private.is_owned_medical_record_path(
        '52222222-2222-4222-8222-222222222222/'
        || '5aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '5baaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '5c111111-1111-4111-8111-111111111111.pdf'
    ),
    false,
    'another user folder is rejected'
);

select is(
    fursight_private.is_owned_medical_record_path(
        '51111111-1111-4111-8111-111111111111/'
        || 'not-a-uuid/'
        || 'also-not-a-uuid/'
        || '5c111111-1111-4111-8111-111111111111.pdf'
    ),
    false,
    'malformed UUID folders are rejected safely'
);

select is(
    fursight_private.is_owned_medical_record_path(
        '51111111-1111-4111-8111-111111111111/'
        || '5aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '5c111111-1111-4111-8111-111111111111.pdf'
    ),
    false,
    'path with the wrong folder count is rejected'
);

select * from finish();

rollback;
