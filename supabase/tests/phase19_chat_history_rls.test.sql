begin;

create extension if not exists pgtap with schema extensions;

select plan(17);

insert into auth.users (
    id,
    email
)
values
    (
        '71111111-1111-4111-8111-111111111111',
        'phase19-rls-user-a@example.test'
    ),
    (
        '72222222-2222-4222-8222-222222222222',
        'phase19-rls-user-b@example.test'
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
        '7aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '71111111-1111-4111-8111-111111111111',
        'DOG',
        'RLS Chat Pet A',
        'Mixed',
        'Unknown',
        0
    ),
    (
        '7bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '72222222-2222-4222-8222-222222222222',
        'CAT',
        'RLS Chat Pet B',
        'Mixed',
        'Unknown',
        0
    );

select public.persist_chat_exchange(
    '71111111-1111-4111-8111-111111111111',
    null,
    '7caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    array[
        '7aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
    ]::uuid[],
    'User A question',
    'User A answer',
    'Phi-4-mini-instruct'
);

select public.persist_chat_exchange(
    '72222222-2222-4222-8222-222222222222',
    null,
    '7cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
    array[
        '7bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
    ]::uuid[],
    'User B question',
    'User B answer',
    'Phi-4-mini-instruct'
);

set local role authenticated;
set local request.jwt.claim.sub =
    '71111111-1111-4111-8111-111111111111';

select results_eq(
    $$select count(*) from public.chat_conversations$$,
    array[1::bigint],
    'User A sees only User A conversation'
);

select results_eq(
    $$select count(*) from public.chat_messages$$,
    array[2::bigint],
    'User A sees only User A messages'
);

select results_eq(
    $$
        update public.chat_conversations
        set title = 'Renamed by User A'
        where user_id =
            '71111111-1111-4111-8111-111111111111'
        returning title
    $$,
    $$values ('Renamed by User A'::text)$$,
    'User A can rename User A conversation'
);

select is_empty(
    $$
        update public.chat_conversations
        set title = 'Cross-user rename'
        where user_id =
            '72222222-2222-4222-8222-222222222222'
        returning id
    $$,
    'User A cannot rename User B conversation'
);

select throws_ok(
    $$
        insert into public.chat_conversations (
            user_id,
            title
        )
        values (
            '71111111-1111-4111-8111-111111111111',
            'Direct insert'
        )
    $$,
    '42501',
    null,
    'authenticated users cannot directly insert conversations'
);

select throws_ok(
    $$
        insert into public.chat_messages (
            conversation_id,
            user_id,
            exchange_id,
            role,
            content,
            context_pet_ids
        )
        values (
            (
                select id
                from public.chat_conversations
                where user_id =
                    '71111111-1111-4111-8111-111111111111'
            ),
            '71111111-1111-4111-8111-111111111111',
            '7c111111-1111-4111-8111-111111111111',
            'USER',
            'Direct message insert',
            '{}'::uuid[]
        )
    $$,
    '42501',
    null,
    'authenticated users cannot directly insert messages'
);

select is_empty(
    $$
        delete from public.chat_conversations
        where user_id =
            '72222222-2222-4222-8222-222222222222'
        returning id
    $$,
    'User A cannot delete User B conversation'
);

select results_eq(
    $$
        delete from public.chat_conversations
        where user_id =
            '71111111-1111-4111-8111-111111111111'
        returning user_id
    $$,
    $$
        values (
            '71111111-1111-4111-8111-111111111111'::uuid
        )
    $$,
    'User A can delete User A conversation'
);

select results_eq(
    $$select count(*) from public.chat_messages$$,
    array[0::bigint],
    'deleting User A conversation cascades User A messages'
);

reset role;
set local role anon;
set local request.jwt.claim.sub =
    '00000000-0000-0000-0000-000000000000';

select throws_ok(
    $$select count(*) from public.chat_conversations$$,
    '42501',
    null,
    'anonymous role cannot read conversations'
);

select throws_ok(
    $$select count(*) from public.chat_messages$$,
    '42501',
    null,
    'anonymous role cannot read messages'
);

reset role;
set local role authenticated;
set local request.jwt.claim.sub =
    '72222222-2222-4222-8222-222222222222';

select results_eq(
    $$select count(*) from public.chat_conversations$$,
    array[1::bigint],
    'User B sees User B conversation'
);

select results_eq(
    $$select count(*) from public.chat_messages$$,
    array[2::bigint],
    'User B sees User B messages'
);

select results_eq(
    $$
        update public.chat_conversations
        set title = 'Renamed by User B'
        returning title
    $$,
    $$values ('Renamed by User B'::text)$$,
    'User B can rename User B conversation'
);

select throws_ok(
    $$
        update public.chat_messages
        set content = 'Changed'
    $$,
    '42501',
    null,
    'authenticated users cannot update chat messages'
);

select throws_ok(
    $$delete from public.chat_messages$$,
    '42501',
    null,
    'authenticated users cannot delete chat messages'
);

reset role;

delete from auth.users
where id = '72222222-2222-4222-8222-222222222222';

select is(
    (
        select count(*)::integer
        from public.chat_conversations
        where user_id =
            '72222222-2222-4222-8222-222222222222'
    ),
    0,
    'deleting an Auth user cascades conversations'
);

select * from finish();

rollback;
