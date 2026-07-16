begin;

create extension if not exists pgtap with schema extensions;

select plan(55);

select ok(
    to_regclass(
        'public.chat_conversations'
    ) is not null,
    'chat_conversations exists'
);

select ok(
    to_regclass(
        'public.chat_messages'
    ) is not null,
    'chat_messages exists'
);

select is(
    (
        select array_agg(
            column_name::text
            order by ordinal_position
        )
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'chat_conversations'
    ),
    array[
        'id',
        'user_id',
        'title',
        'created_at',
        'updated_at',
        'last_message_at'
    ]::text[],
    'chat_conversations has the expected columns'
);

select is(
    (
        select array_agg(
            column_name::text
            order by ordinal_position
        )
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'chat_messages'
    ),
    array[
        'id',
        'conversation_id',
        'user_id',
        'exchange_id',
        'role',
        'content',
        'context_pet_ids',
        'provider_model',
        'created_at'
    ]::text[],
    'chat_messages has the expected columns'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.chat_conversations'::regclass
          and conname =
              'chat_conversations_pkey'
          and contype = 'p'
    ),
    'chat_conversations primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.chat_conversations'::regclass
          and conname =
              'chat_conversations_id_user_id_key'
          and contype = 'u'
    ),
    'chat_conversations composite ownership key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.chat_conversations'::regclass
          and conname =
              'chat_conversations_user_id_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'chat_conversations user foreign key cascades'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.chat_messages'::regclass
          and conname =
              'chat_messages_pkey'
          and contype = 'p'
    ),
    'chat_messages primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.chat_messages'::regclass
          and conname =
              'chat_messages_exchange_role_key'
          and contype = 'u'
    ),
    'chat message exchanges are idempotent per role'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.chat_messages'::regclass
          and conname =
              'chat_messages_conversation_owner_fkey'
          and contype = 'f'
          and confdeltype = 'c'
          and pg_get_constraintdef(oid) like
              '%FOREIGN KEY (conversation_id, user_id)%'
    ),
    'chat messages enforce conversation ownership'
);

select is(
    (
        select count(*)::integer
        from pg_constraint
        where conrelid =
            'public.chat_conversations'::regclass
          and conname =
              'chat_conversations_title_check'
    ),
    1,
    'conversation title validation exists'
);

select is(
    (
        select count(*)::integer
        from pg_constraint
        where conrelid =
            'public.chat_messages'::regclass
          and conname in (
              'chat_messages_role_check',
              'chat_messages_content_check',
              'chat_messages_context_pet_ids_check',
              'chat_messages_provider_model_check'
          )
    ),
    4,
    'all chat message validation constraints exist'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid =
            'public.chat_conversations'::regclass
    ),
    true,
    'RLS is enabled on chat_conversations'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid =
            'public.chat_messages'::regclass
    ),
    true,
    'RLS is enabled on chat_messages'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'chat_conversations'
    ),
    3,
    'chat_conversations has three ownership policies'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'chat_messages'
    ),
    1,
    'chat_messages has one read-only ownership policy'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'chat_conversations'
          and policyname =
              'chat_conversations_update_own'
          and cmd = 'UPDATE'
          and qual like '%auth.uid%'
          and with_check like '%auth.uid%'
    ),
    'conversation update checks old and new ownership'
);

select ok(
    not exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'chat_conversations'
          and cmd = 'INSERT'
    ),
    'authenticated users cannot directly insert conversations'
);

select ok(
    not exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'chat_messages'
          and cmd in (
              'INSERT',
              'UPDATE',
              'DELETE'
          )
    ),
    'chat messages have no direct client write policies'
);

select is(
    has_table_privilege(
        'anon',
        'public.chat_conversations',
        'SELECT'
    ),
    false,
    'anon cannot select conversations'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.chat_conversations',
        'SELECT'
    ),
    true,
    'authenticated can select conversations'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.chat_conversations',
        'title',
        'UPDATE'
    ),
    true,
    'authenticated can update conversation titles'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.chat_conversations',
        'user_id',
        'UPDATE'
    ),
    false,
    'authenticated cannot update conversation ownership'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.chat_conversations',
        'INSERT'
    ),
    false,
    'authenticated cannot insert conversations'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.chat_conversations',
        'DELETE'
    ),
    true,
    'authenticated can delete conversations'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.chat_messages',
        'SELECT'
    ),
    true,
    'authenticated can select chat messages'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.chat_messages',
        'INSERT'
    ),
    false,
    'authenticated cannot insert chat messages'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.chat_messages',
        'UPDATE'
    ),
    false,
    'authenticated cannot update chat messages'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.chat_messages',
        'DELETE'
    ),
    false,
    'authenticated cannot delete individual chat messages'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid =
            'public.chat_conversations'::regclass
          and tgname =
              'update_chat_conversations_updated_at'
          and not tgisinternal
    ),
    'chat_conversations updated_at trigger exists'
);

select ok(
    to_regclass(
        'public.chat_conversations_user_last_message_idx'
    ) is not null,
    'conversation history index exists'
);

select ok(
    to_regclass(
        'public.chat_messages_conversation_created_idx'
    ) is not null,
    'conversation message-order index exists'
);

select ok(
    to_regclass(
        'public.chat_messages_user_created_idx'
    ) is not null,
    'user message-history index exists'
);

select ok(
    to_regprocedure(
        'public.persist_chat_exchange(uuid,uuid,uuid,uuid[],text,text,text)'
    ) is not null,
    'chat persistence function exists'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'public.persist_chat_exchange(uuid,uuid,uuid,uuid[],text,text,text)'::regprocedure
    ),
    true,
    'chat persistence function is security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'public.persist_chat_exchange(uuid,uuid,uuid,uuid[],text,text,text)'::regprocedure
    ),
    'chat persistence function has a controlled search_path'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.persist_chat_exchange(uuid,uuid,uuid,uuid[],text,text,text)',
        'EXECUTE'
    ),
    false,
    'authenticated cannot call the chat persistence function'
);

select is(
    has_function_privilege(
        'service_role',
        'public.persist_chat_exchange(uuid,uuid,uuid,uuid[],text,text,text)',
        'EXECUTE'
    ),
    true,
    'service_role can call the chat persistence function'
);

insert into auth.users (
    id,
    email
)
values
    (
        '61111111-1111-4111-8111-111111111111',
        'phase19-schema-user-a@example.test'
    ),
    (
        '62222222-2222-4222-8222-222222222222',
        'phase19-schema-user-b@example.test'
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
        'Chat Pet A',
        'Mixed',
        'Unknown',
        0
    ),
    (
        '6bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '62222222-2222-4222-8222-222222222222',
        'CAT',
        'Chat Pet B',
        'Mixed',
        'Unknown',
        0
    );

select lives_ok(
    $$
        select public.persist_chat_exchange(
            '61111111-1111-4111-8111-111111111111',
            null,
            '6c111111-1111-4111-8111-111111111111',
            array[
                '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
            ]::uuid[],
            'What should I monitor today?',
            'Monitor appetite, energy, stool, and hydration.',
            'Phi-4-mini-instruct'
        )
    $$,
    'a valid first exchange is persisted'
);

select is(
    (
        select count(*)::integer
        from public.chat_conversations
        where user_id =
            '61111111-1111-4111-8111-111111111111'
    ),
    1,
    'the first exchange creates one conversation'
);

select is(
    (
        select count(*)::integer
        from public.chat_messages
        where user_id =
            '61111111-1111-4111-8111-111111111111'
    ),
    2,
    'the first exchange creates two messages'
);

select is(
    (
        select array_agg(
            role
            order by created_at, id
        )
        from public.chat_messages
        where user_id =
            '61111111-1111-4111-8111-111111111111'
    ),
    array[
        'USER',
        'ASSISTANT'
    ]::text[],
    'user and assistant messages are ordered'
);

select is(
    (
        select title
        from public.chat_conversations
        where user_id =
            '61111111-1111-4111-8111-111111111111'
    ),
    'What should I monitor today?',
    'conversation title is derived from the first message'
);

select is(
    (
        select context_pet_ids
        from public.chat_messages
        where user_id =
            '61111111-1111-4111-8111-111111111111'
          and role = 'USER'
    ),
    array[
        '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
    ]::uuid[],
    'owned pet context is stored'
);

select is(
    (
        select provider_model
        from public.chat_messages
        where user_id =
            '61111111-1111-4111-8111-111111111111'
          and role = 'ASSISTANT'
    ),
    'Phi-4-mini-instruct',
    'assistant provider model is stored'
);

select lives_ok(
    $$
        select public.persist_chat_exchange(
            '61111111-1111-4111-8111-111111111111',
            (
                select id
                from public.chat_conversations
                where user_id =
                    '61111111-1111-4111-8111-111111111111'
            ),
            '6c222222-2222-4222-8222-222222222222',
            array[
                '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
            ]::uuid[],
            'What if appetite drops?',
            'Contact a veterinarian if the change is severe or persistent.',
            'Phi-4-mini-instruct'
        )
    $$,
    'a valid follow-up exchange is persisted'
);

select is(
    (
        select count(*)::integer
        from public.chat_messages
        where user_id =
            '61111111-1111-4111-8111-111111111111'
    ),
    4,
    'the follow-up adds two messages'
);

select lives_ok(
    $$
        select public.persist_chat_exchange(
            '61111111-1111-4111-8111-111111111111',
            (
                select id
                from public.chat_conversations
                where user_id =
                    '61111111-1111-4111-8111-111111111111'
            ),
            '6c222222-2222-4222-8222-222222222222',
            array[
                '6aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
            ]::uuid[],
            'What if appetite drops?',
            'Contact a veterinarian if the change is severe or persistent.',
            'Phi-4-mini-instruct'
        )
    $$,
    'reusing the same exchange identifier is idempotent'
);

select is(
    (
        select count(*)::integer
        from public.chat_messages
        where user_id =
            '61111111-1111-4111-8111-111111111111'
    ),
    4,
    'an idempotent retry creates no duplicate messages'
);

select throws_ok(
    $$
        select public.persist_chat_exchange(
            '61111111-1111-4111-8111-111111111111',
            null,
            '6c333333-3333-4333-8333-333333333333',
            array[
                '6bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
            ]::uuid[],
            'Cross-user context',
            'This should not persist.',
            'Phi-4-mini-instruct'
        )
    $$,
    '42501',
    null,
    'another user pet cannot be stored as context'
);

select throws_ok(
    $$
        select public.persist_chat_exchange(
            '61111111-1111-4111-8111-111111111111',
            null,
            '6c444444-4444-4444-8444-444444444444',
            array[
                '70000000-0000-4000-8000-000000000001',
                '70000000-0000-4000-8000-000000000002',
                '70000000-0000-4000-8000-000000000003',
                '70000000-0000-4000-8000-000000000004',
                '70000000-0000-4000-8000-000000000005',
                '70000000-0000-4000-8000-000000000006',
                '70000000-0000-4000-8000-000000000007',
                '70000000-0000-4000-8000-000000000008',
                '70000000-0000-4000-8000-000000000009',
                '70000000-0000-4000-8000-000000000010',
                '70000000-0000-4000-8000-000000000011',
                '70000000-0000-4000-8000-000000000012',
                '70000000-0000-4000-8000-000000000013',
                '70000000-0000-4000-8000-000000000014',
                '70000000-0000-4000-8000-000000000015',
                '70000000-0000-4000-8000-000000000016',
                '70000000-0000-4000-8000-000000000017',
                '70000000-0000-4000-8000-000000000018',
                '70000000-0000-4000-8000-000000000019',
                '70000000-0000-4000-8000-000000000020',
                '70000000-0000-4000-8000-000000000021'
            ]::uuid[],
            'Too many pets',
            'This should not persist.',
            'Phi-4-mini-instruct'
        )
    $$,
    '22023',
    null,
    'more than twenty context pets is rejected'
);

select throws_ok(
    $$
        select public.persist_chat_exchange(
            '61111111-1111-4111-8111-111111111111',
            null,
            '6c555555-5555-4555-8555-555555555555',
            '{}'::uuid[],
            '   ',
            'This should not persist.',
            'Phi-4-mini-instruct'
        )
    $$,
    '22023',
    null,
    'blank user message is rejected'
);

select throws_ok(
    $$
        select public.persist_chat_exchange(
            '61111111-1111-4111-8111-111111111111',
            null,
            '6c666666-6666-4666-8666-666666666666',
            '{}'::uuid[],
            'Valid user message',
            '   ',
            'Phi-4-mini-instruct'
        )
    $$,
    '22023',
    null,
    'blank assistant message is rejected'
);

select lives_ok(
    $$
        select public.persist_chat_exchange(
            '62222222-2222-4222-8222-222222222222',
            null,
            '6c777777-7777-4777-8777-777777777777',
            array[
                '6bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
            ]::uuid[],
            'User B conversation',
            'User B response',
            'Phi-4-mini-instruct'
        )
    $$,
    'User B conversation can be created'
);

select throws_ok(
    $$
        select public.persist_chat_exchange(
            '61111111-1111-4111-8111-111111111111',
            (
                select id
                from public.chat_conversations
                where user_id =
                    '62222222-2222-4222-8222-222222222222'
            ),
            '6c888888-8888-4888-8888-888888888888',
            '{}'::uuid[],
            'Cross-user conversation',
            'This should not persist.',
            'Phi-4-mini-instruct'
        )
    $$,
    '42501',
    null,
    'another user conversation cannot be continued'
);

select * from finish();

rollback;
