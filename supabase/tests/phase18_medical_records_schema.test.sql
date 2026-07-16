begin;

create extension if not exists pgtap with schema extensions;

select plan(50);

select ok(
    to_regclass('public.medical_records') is not null,
    'public.medical_records exists'
);

select ok(
    to_regclass(
        'public.medical_record_attachments'
    ) is not null,
    'public.medical_record_attachments exists'
);

select is(
    (
        select array_agg(
            column_name::text
            order by ordinal_position
        )
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'medical_records'
    ),
    array[
        'id',
        'user_id',
        'pet_id',
        'record_type',
        'title',
        'occurred_on',
        'provider_name',
        'next_due_on',
        'notes',
        'created_at',
        'updated_at'
    ]::text[],
    'medical_records has the expected columns'
);

select is(
    (
        select array_agg(
            column_name::text
            order by ordinal_position
        )
        from information_schema.columns
        where table_schema = 'public'
          and table_name =
              'medical_record_attachments'
    ),
    array[
        'id',
        'user_id',
        'pet_id',
        'medical_record_id',
        'storage_path',
        'original_file_name',
        'mime_type',
        'size_bytes',
        'created_at'
    ]::text[],
    'medical_record_attachments has the expected columns'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_records'::regclass
          and conname = 'medical_records_pkey'
          and contype = 'p'
    ),
    'medical_records primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_records'::regclass
          and conname =
              'medical_records_id_owner_pet_key'
          and contype = 'u'
    ),
    'medical_records composite ownership key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_records'::regclass
          and conname =
              'medical_records_user_id_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'medical_records user foreign key cascades'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_records'::regclass
          and conname =
              'medical_records_pet_owner_fkey'
          and contype = 'f'
          and confdeltype = 'c'
          and pg_get_constraintdef(oid) like
              '%FOREIGN KEY (pet_id, user_id)%'
    ),
    'medical_records enforces same-user pet ownership'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_record_attachments'::regclass
          and conname =
              'medical_record_attachments_pkey'
          and contype = 'p'
    ),
    'attachment primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_record_attachments'::regclass
          and conname =
              'medical_record_attachments_storage_path_key'
          and contype = 'u'
    ),
    'attachment storage path is unique'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_record_attachments'::regclass
          and conname =
              'medical_record_attachments_user_id_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'attachment user foreign key cascades'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.medical_record_attachments'::regclass
          and conname =
              'medical_record_attachments_record_owner_fkey'
          and contype = 'f'
          and confdeltype = 'c'
          and pg_get_constraintdef(oid) like
              '%FOREIGN KEY (medical_record_id, user_id, pet_id)%'
    ),
    'attachment references a record with matching owner and pet'
);

select is(
    (
        select count(*)::integer
        from pg_constraint
        where conrelid =
            'public.medical_records'::regclass
          and conname in (
              'medical_records_type_check',
              'medical_records_title_check',
              'medical_records_provider_name_check',
              'medical_records_notes_length_check',
              'medical_records_next_due_check'
          )
    ),
    5,
    'all medical record validation constraints exist'
);

select is(
    (
        select count(*)::integer
        from pg_constraint
        where conrelid =
            'public.medical_record_attachments'::regclass
          and conname in (
              'medical_record_attachments_path_check',
              'medical_record_attachments_file_name_check',
              'medical_record_attachments_mime_type_check',
              'medical_record_attachments_size_check'
          )
    ),
    4,
    'all attachment validation constraints exist'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid =
            'public.medical_records'::regclass
    ),
    true,
    'RLS is enabled on medical_records'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid =
            'public.medical_record_attachments'::regclass
    ),
    true,
    'RLS is enabled on medical_record_attachments'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'medical_records'
    ),
    4,
    'medical_records has four ownership policies'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename =
              'medical_record_attachments'
    ),
    3,
    'attachments has three immutable ownership policies'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'medical_records'
          and policyname =
              'medical_records_update_own'
          and cmd = 'UPDATE'
          and qual like '%auth.uid%'
          and with_check like '%auth.uid%'
    ),
    'medical record update checks old and new ownership'
);

select ok(
    not exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename =
              'medical_record_attachments'
          and cmd = 'UPDATE'
    ),
    'attachment metadata is immutable'
);

select is(
    has_table_privilege(
        'anon',
        'public.medical_records',
        'SELECT'
    ),
    false,
    'anon cannot select medical_records'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_records',
        'SELECT'
    ),
    true,
    'authenticated can select medical_records'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_records',
        'INSERT'
    ),
    true,
    'authenticated can insert medical_records'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_records',
        'UPDATE'
    ),
    true,
    'authenticated can update medical_records'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_records',
        'DELETE'
    ),
    true,
    'authenticated can delete medical_records'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_records',
        'TRUNCATE'
    ),
    false,
    'authenticated cannot truncate medical_records'
);

select is(
    has_table_privilege(
        'anon',
        'public.medical_record_attachments',
        'SELECT'
    ),
    false,
    'anon cannot select attachment metadata'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_record_attachments',
        'SELECT'
    ),
    true,
    'authenticated can select attachment metadata'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_record_attachments',
        'INSERT'
    ),
    true,
    'authenticated can insert attachment metadata'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_record_attachments',
        'DELETE'
    ),
    true,
    'authenticated can delete attachment metadata'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_record_attachments',
        'UPDATE'
    ),
    false,
    'authenticated cannot update attachment metadata'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.medical_record_attachments',
        'TRUNCATE'
    ),
    false,
    'authenticated cannot truncate attachment metadata'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid =
            'public.medical_records'::regclass
          and tgname =
              'update_medical_records_updated_at'
          and not tgisinternal
    ),
    'medical_records updated_at trigger exists'
);

select ok(
    to_regclass(
        'public.medical_records_user_occurred_created_idx'
    ) is not null,
    'medical records user timeline index exists'
);

select ok(
    to_regclass(
        'public.medical_records_pet_occurred_created_idx'
    ) is not null,
    'medical records pet timeline index exists'
);

select ok(
    to_regclass(
        'public.medical_records_user_next_due_idx'
    ) is not null,
    'medical records next-due index exists'
);

select ok(
    to_regclass(
        'public.medical_record_attachments_record_created_idx'
    ) is not null,
    'attachment record index exists'
);

select ok(
    to_regclass(
        'public.medical_record_attachments_user_pet_created_idx'
    ) is not null,
    'attachment user-pet index exists'
);

insert into auth.users (
    id,
    email
)
values (
    '31111111-1111-4111-8111-111111111111',
    'phase18-schema-user@example.test'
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
    'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '31111111-1111-4111-8111-111111111111',
    'DOG',
    'Medical Schema Pet',
    'Mixed',
    'Unknown',
    0
);

select lives_ok(
    $$
        insert into public.medical_records (
            id,
            user_id,
            pet_id,
            record_type,
            title,
            occurred_on,
            provider_name,
            next_due_on,
            notes
        )
        values (
            'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'VACCINATION',
            'Rabies vaccination',
            current_date,
            'Sample Veterinary Clinic',
            current_date + 365,
            'One-year follow-up'
        )
    $$,
    'valid vaccination record is accepted'
);

select lives_ok(
    $$
        insert into public.medical_records (
            id,
            user_id,
            pet_id,
            record_type,
            title,
            occurred_on
        )
        values (
            'e1111111-1111-4111-8111-111111111111',
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'LAB_RESULT',
            'Blood chemistry result',
            current_date
        )
    $$,
    'valid lab result is accepted'
);

select throws_ok(
    $$
        insert into public.medical_records (
            user_id,
            pet_id,
            record_type,
            title,
            occurred_on
        )
        values (
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'UNKNOWN',
            'Unknown record',
            current_date
        )
    $$,
    '23514',
    null,
    'unknown medical record type is rejected'
);

select throws_ok(
    $$
        insert into public.medical_records (
            user_id,
            pet_id,
            record_type,
            title,
            occurred_on
        )
        values (
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'OTHER',
            '   ',
            current_date
        )
    $$,
    '23514',
    null,
    'blank medical record title is rejected'
);

select throws_ok(
    $$
        insert into public.medical_records (
            user_id,
            pet_id,
            record_type,
            title,
            occurred_on,
            next_due_on
        )
        values (
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'VACCINATION',
            'Invalid due date',
            current_date,
            current_date - 1
        )
    $$,
    '23514',
    null,
    'next due date before occurrence is rejected'
);

select throws_ok(
    $$
        insert into public.medical_records (
            user_id,
            pet_id,
            record_type,
            title,
            occurred_on,
            notes
        )
        values (
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'OTHER',
            'Long note',
            current_date,
            repeat('x', 5001)
        )
    $$,
    '23514',
    null,
    'medical record notes over 5000 characters are rejected'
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
            'faaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '31111111-1111-4111-8111-111111111111/'
                || 'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'faaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa.pdf',
            'rabies-certificate.pdf',
            'application/pdf',
            4096
        )
    $$,
    'valid attachment metadata is accepted'
);

select throws_ok(
    $$
        insert into public.medical_record_attachments (
            user_id,
            pet_id,
            medical_record_id,
            storage_path,
            original_file_name,
            mime_type,
            size_bytes
        )
        values (
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '31111111-1111-4111-8111-111111111111/'
                || 'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'bad.txt',
            'bad.txt',
            'text/plain',
            100
        )
    $$,
    '23514',
    null,
    'unsupported attachment MIME type is rejected'
);

select throws_ok(
    $$
        insert into public.medical_record_attachments (
            user_id,
            pet_id,
            medical_record_id,
            storage_path,
            original_file_name,
            mime_type,
            size_bytes
        )
        values (
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '31111111-1111-4111-8111-111111111111/'
                || 'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'oversized.pdf',
            'oversized.pdf',
            'application/pdf',
            10485761
        )
    $$,
    '23514',
    null,
    'attachment over 10 MiB is rejected'
);

select throws_ok(
    $$
        insert into public.medical_record_attachments (
            user_id,
            pet_id,
            medical_record_id,
            storage_path,
            original_file_name,
            mime_type,
            size_bytes
        )
        values (
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'wrong-user/'
                || 'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'file.pdf',
            'file.pdf',
            'application/pdf',
            100
        )
    $$,
    '23514',
    null,
    'attachment path inconsistent with ownership is rejected'
);

select throws_ok(
    $$
        insert into public.medical_record_attachments (
            user_id,
            pet_id,
            medical_record_id,
            storage_path,
            original_file_name,
            mime_type,
            size_bytes
        )
        values (
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '31111111-1111-4111-8111-111111111111/'
                || 'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'blank.pdf',
            '   ',
            'application/pdf',
            100
        )
    $$,
    '23514',
    null,
    'blank original filename is rejected'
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
            'f2222222-2222-4222-8222-222222222222',
            '31111111-1111-4111-8111-111111111111',
            'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '31111111-1111-4111-8111-111111111111/'
                || 'daaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'eaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || 'f3333333-3333-4333-8333-333333333333.pdf',
            'mismatched-id.pdf',
            'application/pdf',
            100
        )
    $$,
    '23514',
    null,
    'attachment path filename must use the attachment ID'
);

select * from finish();

rollback;
