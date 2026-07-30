begin;

create extension if not exists pgtap with schema extensions;

select plan(26);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_record_attachments'::regclass
          and conname =
              'medical_record_attachments_extension_matches_mime_check'
          and contype = 'c'
    ),
    'attachment extension-to-MIME constraint exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_record_attachments'::regclass
          and conname =
              'medical_record_attachments_original_file_name_safe_check'
          and contype = 'c'
    ),
    'safe original filename constraint exists'
);

select ok(
    (
        select prosrc like
            '%public.medical_record_attachments%'
        from pg_proc
        where oid =
            'fursight_private.is_owned_medical_record_path(text)'::regprocedure
    ),
    'Storage path helper requires registered attachment metadata'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'fursight_private.is_owned_medical_record_path(text)'::regprocedure
    ),
    true,
    'medical-record path helper remains security definer'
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
    'medical-record path helper controls search_path'
);

select is(
    has_function_privilege(
        'authenticated',
        'fursight_private.is_owned_medical_record_path(text)',
        'EXECUTE'
    ),
    true,
    'authenticated may execute the Storage policy helper'
);

select is(
    has_function_privilege(
        'anon',
        'fursight_private.is_owned_medical_record_path(text)',
        'EXECUTE'
    ),
    false,
    'anon cannot execute the Storage policy helper'
);

select is(
    has_function_privilege(
        'service_role',
        'fursight_private.is_owned_medical_record_path(text)',
        'EXECUTE'
    ),
    false,
    'service_role cannot directly execute the Storage policy helper'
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
    'exactly three medical-record Storage policies exist'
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
    'medical-record reads require registered attachment metadata'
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
    'medical-record uploads require registered attachment metadata'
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
          and qual like '%filename%'
    ),
    'medical-record deletion is restricted to a structured user path'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname like
              'medical_record_files_%'
          and cmd = 'UPDATE'
    ),
    0,
    'medical-record objects cannot be overwritten through UPDATE'
);

insert into auth.users (
    id,
    email
)
values
    (
        '61111111-1111-4111-8111-111111111111',
        'phase23-medical-a@example.test'
    ),
    (
        '62222222-2222-4222-8222-222222222222',
        'phase23-medical-b@example.test'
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
values
    (
        '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '61111111-1111-4111-8111-111111111111',
        'DOG',
        'Medical A',
        'Mixed',
        'Unknown',
        0
    ),
    (
        '6bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '62222222-2222-4222-8222-222222222222',
        'CAT',
        'Medical B',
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
values
    (
        '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '61111111-1111-4111-8111-111111111111',
        '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        'OTHER',
        'Medical storage A',
        current_date
    ),
    (
        '6cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '62222222-2222-4222-8222-222222222222',
        '6bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        'OTHER',
        'Medical storage B',
        current_date
    );

select lives_ok(
    $$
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
            '6daaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '61111111-1111-4111-8111-111111111111',
            '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '61111111-1111-4111-8111-111111111111/'
                || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6daaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa.pdf',
            'vaccination.pdf',
            'application/pdf',
            1024
        )
    $$,
    'valid PDF attachment metadata is accepted'
);

select lives_ok(
    $$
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
            '6dbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            '61111111-1111-4111-8111-111111111111',
            '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '61111111-1111-4111-8111-111111111111/'
                || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6dbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb.jpeg',
            'laboratory-result.jpeg',
            'image/jpeg',
            2048
        )
    $$,
    'valid JPEG attachment metadata is accepted'
);

select lives_ok(
    $$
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
            '6dcccccc-cccc-4ccc-8ccc-cccccccccccc',
            '62222222-2222-4222-8222-222222222222',
            '6bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            '6cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            '62222222-2222-4222-8222-222222222222/'
                || '6bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
                || '6cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
                || '6dcccccc-cccc-4ccc-8ccc-cccccccccccc.pdf',
            'other-user.pdf',
            'application/pdf',
            512
        )
    $$,
    'another user may register owned attachment metadata'
);

select throws_ok(
    $$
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
            '6d111111-1111-4111-8111-111111111111',
            '61111111-1111-4111-8111-111111111111',
            '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '61111111-1111-4111-8111-111111111111/'
                || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6d111111-1111-4111-8111-111111111111.png',
            'wrong-extension.png',
            'application/pdf',
            100
        )
    $$,
    '23514',
    null,
    'PDF metadata cannot use a PNG storage extension'
);

select throws_ok(
    $$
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
            '6d222222-2222-4222-8222-222222222222',
            '61111111-1111-4111-8111-111111111111',
            '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '61111111-1111-4111-8111-111111111111/'
                || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6d222222-2222-4222-8222-222222222222.pdf',
            'wrong-extension.pdf',
            'image/png',
            100
        )
    $$,
    '23514',
    null,
    'PNG metadata cannot use a PDF storage extension'
);

select throws_ok(
    $$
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
            '6d333333-3333-4333-8333-333333333333',
            '61111111-1111-4111-8111-111111111111',
            '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '61111111-1111-4111-8111-111111111111/'
                || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6d333333-3333-4333-8333-333333333333.pdf',
            'folder/report.pdf',
            'application/pdf',
            100
        )
    $$,
    '23514',
    null,
    'original filenames containing a slash are rejected'
);

select throws_ok(
    $$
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
            '6d444444-4444-4444-8444-444444444444',
            '61111111-1111-4111-8111-111111111111',
            '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '61111111-1111-4111-8111-111111111111/'
                || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6d444444-4444-4444-8444-444444444444.pdf',
            'folder' || chr(92) || 'report.pdf',
            'application/pdf',
            100
        )
    $$,
    '23514',
    null,
    'original filenames containing a backslash are rejected'
);

select throws_ok(
    $$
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
            '6d555555-5555-4555-8555-555555555555',
            '61111111-1111-4111-8111-111111111111',
            '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '61111111-1111-4111-8111-111111111111/'
                || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '6d555555-5555-4555-8555-555555555555.pdf',
            'report' || chr(10) || '.pdf',
            'application/pdf',
            100
        )
    $$,
    '23514',
    null,
    'original filenames containing control characters are rejected'
);

set local role authenticated;
set local request.jwt.claim.sub =
    '61111111-1111-4111-8111-111111111111';

select is(
    fursight_private.is_owned_medical_record_path(
        '61111111-1111-4111-8111-111111111111/'
        || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '6daaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa.pdf'
    ),
    true,
    'registered owned attachment path is accepted'
);

select is(
    fursight_private.is_owned_medical_record_path(
        '61111111-1111-4111-8111-111111111111/'
        || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '6caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '6d999999-9999-4999-8999-999999999999.pdf'
    ),
    false,
    'unregistered path beneath an owned record is rejected'
);

select is(
    fursight_private.is_owned_medical_record_path(
        '62222222-2222-4222-8222-222222222222/'
        || '6bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
        || '6cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
        || '6dcccccc-cccc-4ccc-8ccc-cccccccccccc.pdf'
    ),
    false,
    'another user registered attachment path is rejected'
);

select is(
    fursight_private.is_owned_medical_record_path(
        '61111111-1111-4111-8111-111111111111/'
        || 'not-a-uuid/'
        || 'also-not-a-uuid/'
        || '6d999999-9999-4999-8999-999999999999.pdf'
    ),
    false,
    'malformed UUID folders are rejected safely'
);

select is(
    fursight_private.is_owned_medical_record_path(
        '61111111-1111-4111-8111-111111111111/'
        || '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
        || '6d999999-9999-4999-8999-999999999999.pdf'
    ),
    false,
    'paths with the wrong folder count are rejected'
);

select * from finish();

rollback;
