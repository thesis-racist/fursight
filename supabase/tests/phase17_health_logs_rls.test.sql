begin;

create extension if not exists pgtap with schema extensions;

select plan(13);

insert into auth.users (
    id,
    email
)
values
    (
        '21111111-1111-4111-8111-111111111111',
        'phase17-user-a@example.test'
    ),
    (
        '22222222-2222-4222-8222-222222222222',
        'phase17-user-b@example.test'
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
        'baaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '21111111-1111-4111-8111-111111111111',
        'DOG',
        'User A Pet',
        'Mixed',
        'Unknown',
        0
    ),
    (
        'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '22222222-2222-4222-8222-222222222222',
        'CAT',
        'User B Pet',
        'Mixed',
        'Unknown',
        0
    );

insert into public.health_logs (
    id,
    user_id,
    pet_id,
    logged_on,
    log_type,
    category_code,
    numeric_value,
    note
)
values
    (
        'caaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '21111111-1111-4111-8111-111111111111',
        'baaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        current_date,
        'APPETITE',
        'NORMAL',
        3,
        'User A log'
    ),
    (
        'cbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '22222222-2222-4222-8222-222222222222',
        'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        current_date,
        'ENERGY',
        'JOY',
        null,
        'User B log'
    );

set local role authenticated;
set local request.jwt.claim.sub =
    '21111111-1111-4111-8111-111111111111';

select results_eq(
    $$select count(*) from public.health_logs$$,
    array[1::bigint],
    'User A sees only User A health logs'
);

select lives_ok(
    $$
        insert into public.health_logs (
            id,
            user_id,
            pet_id,
            logged_on,
            log_type,
            category_code,
            note
        )
        values (
            'c1111111-1111-4111-8111-111111111111',
            '21111111-1111-4111-8111-111111111111',
            'baaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'STOOL',
            'NORMAL',
            'User A inserted log'
        )
    $$,
    'User A can insert a log for User A pet'
);

select throws_ok(
    $$
        insert into public.health_logs (
            id,
            user_id,
            pet_id,
            logged_on,
            log_type,
            note
        )
        values (
            'c2222222-2222-4222-8222-222222222222',
            '22222222-2222-4222-8222-222222222222',
            'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            current_date,
            'NOTES',
            'Cross-user insert'
        )
    $$,
    '42501',
    null,
    'User A cannot insert a row owned by User B'
);

select throws_ok(
    $$
        insert into public.health_logs (
            id,
            user_id,
            pet_id,
            logged_on,
            log_type,
            note
        )
        values (
            'c3333333-3333-4333-8333-333333333333',
            '21111111-1111-4111-8111-111111111111',
            'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            current_date,
            'NOTES',
            'Mismatched pet owner'
        )
    $$,
    '23503',
    null,
    'User A cannot attach a log to User B pet'
);

select results_eq(
    $$
        update public.health_logs
        set note = 'Updated by owner'
        where id =
            'caaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
        returning note
    $$,
    $$values ('Updated by owner'::text)$$,
    'User A can update User A health log'
);

select is_empty(
    $$
        update public.health_logs
        set note = 'Attempted cross-user update'
        where id =
            'cbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        returning id
    $$,
    'User A cannot update User B health log'
);

select throws_ok(
    $$
        update public.health_logs
        set
            user_id =
                '22222222-2222-4222-8222-222222222222',
            pet_id =
                'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        where id =
            'caaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
    $$,
    '42501',
    null,
    'User A cannot transfer a health log to User B'
);

select is_empty(
    $$
        delete from public.health_logs
        where id =
            'cbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        returning id
    $$,
    'User A cannot delete User B health log'
);

select results_eq(
    $$
        delete from public.health_logs
        where id =
            'c1111111-1111-4111-8111-111111111111'
        returning id
    $$,
    $$
        values (
            'c1111111-1111-4111-8111-111111111111'::uuid
        )
    $$,
    'User A can delete User A health log'
);

set local request.jwt.claim.sub =
    '22222222-2222-4222-8222-222222222222';

select results_eq(
    $$select count(*) from public.health_logs$$,
    array[1::bigint],
    'User B sees only User B health logs'
);

select results_eq(
    $$
        update public.health_logs
        set note = 'Updated by User B'
        where id =
            'cbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
        returning note
    $$,
    $$values ('Updated by User B'::text)$$,
    'User B can update User B health log'
);

reset role;
set local role anon;
set local request.jwt.claim.sub =
    '00000000-0000-0000-0000-000000000000';

select throws_ok(
    $$select count(*) from public.health_logs$$,
    '42501',
    null,
    'Anonymous role cannot read health_logs'
);

reset role;

delete from public.pets
where id = 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb';

select results_eq(
    $$
        select count(*)
        from public.health_logs
        where pet_id =
            'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
    $$,
    array[0::bigint],
    'Deleting a pet cascades to its health logs'
);

select * from finish();

rollback;
