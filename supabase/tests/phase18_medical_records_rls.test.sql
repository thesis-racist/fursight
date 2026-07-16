begin;

create extension if not exists pgtap with schema extensions;

select plan(21);

insert into auth.users (
    id,
    email
)
values
    (
        '41111111-1111-4111-8111-111111111111',
        'phase18-user-a@example.test'
    ),
    (
        '42222222-2222-4222-8222-222222222222',
        'phase18-user-b@example.test'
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
        '4aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '41111111-1111-4111-8111-111111111111',
        'DOG',
        'User A Medical Pet',
        'Mixed',
        'Unknown',
        0
    ),
    (
        '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '42222222-2222-4222-8222-222222222222',
        'CAT',
        'User B Medical Pet',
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
        '4caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '41111111-1111-4111-8111-111111111111',
        '4aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        'VET_VISIT',
        'User A visit',
        current_date
    ),
    (
        '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '42222222-2222-4222-8222-222222222222',
        '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        'LAB_RESULT',
        'User B result',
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
values
    (
        '4daaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '41111111-1111-4111-8111-111111111111',
        '4aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '4caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '41111111-1111-4111-8111-111111111111/'
            || '4aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
            || '4caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
            || '4daaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa.pdf',
        'user-a.pdf',
        'application/pdf',
        100
    ),
    (
        '4dbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '42222222-2222-4222-8222-222222222222',
        '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '42222222-2222-4222-8222-222222222222/'
            || '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
            || '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
            || '4dbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb.pdf',
        'user-b.pdf',
        'application/pdf',
        100
    );

set local role authenticated;
set local request.jwt.claim.sub =
    '41111111-1111-4111-8111-111111111111';

select results_eq(
    $$select count(*) from public.medical_records$$,
    array[1::bigint],
    'User A sees only User A medical records'
);

select results_eq(
    $$
        select count(*)
        from public.medical_record_attachments
    $$,
    array[1::bigint],
    'User A sees only User A attachment metadata'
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
            '4c111111-1111-4111-8111-111111111111',
            '41111111-1111-4111-8111-111111111111',
            '4aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'VACCINATION',
            'User A vaccination',
            current_date
        )
    $$,
    'User A can insert a medical record for User A pet'
);

select throws_ok(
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
            '4c222222-2222-4222-8222-222222222222',
            '42222222-2222-4222-8222-222222222222',
            '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            'OTHER',
            'Cross-user record',
            current_date
        )
    $$,
    '42501',
    null,
    'User A cannot insert a row owned by User B'
);

select throws_ok(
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
            '4c333333-3333-4333-8333-333333333333',
            '41111111-1111-4111-8111-111111111111',
            '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            'OTHER',
            'Mismatched pet owner',
            current_date
        )
    $$,
    '23503',
    null,
    'User A cannot create a record for User B pet'
);

select results_eq(
    $$
        update public.medical_records
        set title = 'Updated by User A'
        where id =
            '4caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
        returning title
    $$,
    $$values ('Updated by User A'::text)$$,
    'User A can update User A medical record'
);

select is_empty(
    $$
        update public.medical_records
        set title = 'Attempted cross-user update'
        where id =
            '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        returning id
    $$,
    'User A cannot update User B medical record'
);

select throws_ok(
    $$
        update public.medical_records
        set
            user_id =
                '42222222-2222-4222-8222-222222222222',
            pet_id =
                '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        where id =
            '4caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
    $$,
    '42501',
    null,
    'User A cannot transfer medical-record ownership'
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
            '4d111111-1111-4111-8111-111111111111',
            '41111111-1111-4111-8111-111111111111',
            '4aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '4c111111-1111-4111-8111-111111111111',
            '41111111-1111-4111-8111-111111111111/'
                || '4aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa/'
                || '4c111111-1111-4111-8111-111111111111/'
                || '4d111111-1111-4111-8111-111111111111.pdf',
            'new-user-a.pdf',
            'application/pdf',
            100
        )
    $$,
    'User A can insert attachment metadata for User A record'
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
            '4d222222-2222-4222-8222-222222222222',
            '42222222-2222-4222-8222-222222222222',
            '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            '42222222-2222-4222-8222-222222222222/'
                || '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
                || '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
                || '4d222222-2222-4222-8222-222222222222.pdf',
            'cross-user.pdf',
            'application/pdf',
            100
        )
    $$,
    '42501',
    null,
    'User A cannot insert attachment metadata as User B'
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
            '4d333333-3333-4333-8333-333333333333',
            '41111111-1111-4111-8111-111111111111',
            '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            '41111111-1111-4111-8111-111111111111/'
                || '4bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
                || '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb/'
                || '4d333333-3333-4333-8333-333333333333.pdf',
            'mismatched-record.pdf',
            'application/pdf',
            100
        )
    $$,
    '23503',
    null,
    'User A cannot attach metadata to User B record'
);

select throws_ok(
    $$
        update public.medical_record_attachments
        set original_file_name = 'changed.pdf'
        where id =
            '4daaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
    $$,
    '42501',
    null,
    'attachment metadata cannot be updated by clients'
);

select is_empty(
    $$
        delete from public.medical_record_attachments
        where id =
            '4dbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        returning id
    $$,
    'User A cannot delete User B attachment metadata'
);

select results_eq(
    $$
        delete from public.medical_record_attachments
        where id =
            '4d111111-1111-4111-8111-111111111111'
        returning id
    $$,
    $$
        values (
            '4d111111-1111-4111-8111-111111111111'::uuid
        )
    $$,
    'User A can delete User A attachment metadata'
);

select is_empty(
    $$
        delete from public.medical_records
        where id =
            '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        returning id
    $$,
    'User A cannot delete User B medical record'
);

select results_eq(
    $$
        delete from public.medical_records
        where id =
            '4c111111-1111-4111-8111-111111111111'
        returning id
    $$,
    $$
        values (
            '4c111111-1111-4111-8111-111111111111'::uuid
        )
    $$,
    'User A can delete User A medical record'
);

reset role;
set local role anon;
set local request.jwt.claim.sub =
    '00000000-0000-0000-0000-000000000000';

select throws_ok(
    $$select count(*) from public.medical_records$$,
    '42501',
    null,
    'Anonymous role cannot read medical_records'
);

select throws_ok(
    $$
        select count(*)
        from public.medical_record_attachments
    $$,
    '42501',
    null,
    'Anonymous role cannot read attachment metadata'
);

reset role;
set local role authenticated;
set local request.jwt.claim.sub =
    '42222222-2222-4222-8222-222222222222';

select results_eq(
    $$select count(*) from public.medical_records$$,
    array[1::bigint],
    'User B sees only User B medical record'
);

select results_eq(
    $$
        select count(*)
        from public.medical_record_attachments
    $$,
    array[1::bigint],
    'User B sees only User B attachment metadata'
);

reset role;

delete from public.medical_records
where id = '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb';

select results_eq(
    $$
        select count(*)
        from public.medical_record_attachments
        where medical_record_id =
            '4cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
    $$,
    array[0::bigint],
    'Deleting a medical record cascades attachment metadata'
);

select * from finish();

rollback;
