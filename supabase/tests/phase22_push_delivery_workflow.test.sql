begin;

create extension if not exists pgtap with schema extensions;

select plan(37);

insert into auth.users (
    id,
    email
)
values
    (
        '81111111-1111-4111-8111-111111111111',
        'phase22-user-a@example.test'
    ),
    (
        '82222222-2222-4222-8222-222222222222',
        'phase22-user-b@example.test'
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
        '8aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '81111111-1111-4111-8111-111111111111',
        'DOG',
        'Push Pet A',
        'Mixed',
        'Unknown',
        0
    ),
    (
        '8bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '82222222-2222-4222-8222-222222222222',
        'CAT',
        'Push Pet B',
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
    occurred_on,
    next_due_on
)
values
    (
        '8caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '81111111-1111-4111-8111-111111111111',
        '8aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        'VACCINATION',
        'User A vaccination',
        date '2026-07-01',
        date '2026-07-30'
    ),
    (
        '8cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '82222222-2222-4222-8222-222222222222',
        '8bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        'DEWORMING',
        'User B deworming',
        date '2026-07-01',
        date '2026-07-30'
    );

insert into public.notifications (
    id,
    user_id,
    pet_id,
    medical_record_id,
    notification_type,
    title,
    message,
    due_on,
    lead_days,
    created_at
)
values
    (
        '8daaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '81111111-1111-4111-8111-111111111111',
        '8aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        '8caaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        'MEDICAL_DUE',
        'Vaccination reminder',
        'A pet medical reminder is due on 2026-07-30.',
        date '2026-07-30',
        7,
        timestamp with time zone
            '2026-07-23 00:00:00+00'
    ),
    (
        '8dbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '82222222-2222-4222-8222-222222222222',
        '8bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '8cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        'MEDICAL_DUE',
        'Deworming reminder',
        'A pet medical reminder is due on 2026-07-30.',
        date '2026-07-30',
        7,
        timestamp with time zone
            '2026-07-23 00:00:00+00'
    );

set local role authenticated;
set local request.jwt.claim.sub =
    '81111111-1111-4111-8111-111111111111';

select lives_ok(
    $$
        select public.register_push_device(
            '8eaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'token-user-a-abcdefghijklmnopqrstuvwxyz0123456789',
            '1.0.0'
        )
    $$,
    'User A can register an Android installation'
);

select throws_ok(
    $$
        select count(*)
        from public.push_device_registrations
    $$,
    '42501',
    null,
    'authenticated cannot read confidential registrations'
);

select throws_ok(
    $$
        insert into public.push_device_registrations (
            user_id,
            installation_id,
            fcm_token
        )
        values (
            '81111111-1111-4111-8111-111111111111',
            '8e111111-1111-4111-8111-111111111111',
            'direct-insert-token-abcdefghijklmnopqrstuvwxyz'
        )
    $$,
    '42501',
    null,
    'authenticated cannot directly insert registrations'
);

select lives_ok(
    $$
        select public.register_push_device(
            '8eaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            'refreshed-user-a-token-abcdefghijklmnopqrstuvwxyz',
            '1.0.1'
        )
    $$,
    'User A can refresh the same installation'
);

select throws_ok(
    $$
        select public.register_push_device(
            '8e111111-1111-4111-8111-111111111111',
            'short',
            '1.0.0'
        )
    $$,
    '22023',
    null,
    'short FCM tokens are rejected'
);

select throws_ok(
    $$
        select public.register_push_device(
            cast(null as uuid),
            'valid-looking-token-abcdefghijklmnopqrstuvwxyz012345',
            '1.0.0'
        )
    $$,
    '22023',
    null,
    'null installation identifiers are rejected'
);

reset role;
set local role authenticated;
set local request.jwt.claim.sub =
    '82222222-2222-4222-8222-222222222222';

select lives_ok(
    $$
        select public.register_push_device(
            '8ebbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
            'token-user-b-abcdefghijklmnopqrstuvwxyz0123456789',
            '1.0.0'
        )
    $$,
    'User B can register an Android installation'
);

select throws_ok(
    $$
        select public.register_push_device(
            '8e222222-2222-4222-8222-222222222222',
            'refreshed-user-a-token-abcdefghijklmnopqrstuvwxyz',
            '1.0.0'
        )
    $$,
    '23505',
    null,
    'a token cannot belong to two installations'
);

reset role;

select is(
    (
        select count(*)::integer
        from public.push_device_registrations
    ),
    2,
    'two server-visible registrations exist'
);

select is(
    (
        select app_version
        from public.push_device_registrations
        where installation_id =
            '8eaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
    ),
    '1.0.1',
    'registration refresh updates the app version'
);

select is(
    (
        select fcm_token
        from public.push_device_registrations
        where installation_id =
            '8eaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
    ),
    'refreshed-user-a-token-abcdefghijklmnopqrstuvwxyz',
    'registration refresh replaces the token'
);

select is(
    public.prepare_push_deliveries(
        timestamp with time zone
            '2026-07-23 01:00:00+00'
    ),
    2,
    'preparation creates one delivery per eligible user device'
);

select is(
    public.prepare_push_deliveries(
        timestamp with time zone
            '2026-07-23 01:01:00+00'
    ),
    0,
    'delivery preparation is idempotent'
);

select is(
    (
        select count(*)::integer
        from public.push_notification_deliveries
    ),
    2,
    'two delivery rows exist'
);

select results_eq(
    $$
        select count(*)
        from public.claim_push_deliveries(
            1,
            timestamp with time zone
                '2026-07-23 01:02:00+00'
        )
    $$,
    array[1::bigint],
    'claim limit is respected'
);

select is(
    (
        select count(*)::integer
        from public.push_notification_deliveries
        where status = 'SENDING'
    ),
    1,
    'one delivery is marked sending'
);

select is(
    (
        select attempt_count::integer
        from public.push_notification_deliveries
        where status = 'SENDING'
    ),
    1,
    'claim increments the attempt count'
);

select lives_ok(
    $$
        select public.complete_push_delivery(
            (
                select id
                from public.push_notification_deliveries
                where status = 'SENDING'
            ),
            true,
            'projects/test/messages/success-1',
            null,
            false,
            false,
            null,
            timestamp with time zone
                '2026-07-23 01:03:00+00'
        )
    $$,
    'a successful delivery can be completed'
);

select is(
    (
        select count(*)::integer
        from public.push_notification_deliveries
        where status = 'SENT'
    ),
    1,
    'successful delivery is marked sent'
);

select results_eq(
    $$
        select count(*)
        from public.claim_push_deliveries(
            20,
            timestamp with time zone
                '2026-07-23 01:04:00+00'
        )
    $$,
    array[1::bigint],
    'the remaining delivery can be claimed'
);

select lives_ok(
    $$
        select public.complete_push_delivery(
            (
                select id
                from public.push_notification_deliveries
                where status = 'SENDING'
            ),
            false,
            null,
            'UNAVAILABLE',
            true,
            false,
            120,
            timestamp with time zone
                '2026-07-23 01:05:00+00'
        )
    $$,
    'a retryable provider failure can be recorded'
);

select is(
    (
        select count(*)::integer
        from public.push_notification_deliveries
        where status = 'RETRY'
    ),
    1,
    'retryable failure is queued for retry'
);

select is(
    (
        select next_attempt_at
        from public.push_notification_deliveries
        where status = 'RETRY'
    ),
    timestamp with time zone
        '2026-07-23 01:07:00+00',
    'provider retry delay is applied'
);

select results_eq(
    $$
        select count(*)
        from public.claim_push_deliveries(
            20,
            timestamp with time zone
                '2026-07-23 01:07:00+00'
        )
    $$,
    array[1::bigint],
    'retry becomes claimable after its delay'
);

select lives_ok(
    $$
        select public.complete_push_delivery(
            (
                select id
                from public.push_notification_deliveries
                where status = 'SENDING'
            ),
            false,
            null,
            'UNREGISTERED',
            false,
            true,
            null,
            timestamp with time zone
                '2026-07-23 01:08:00+00'
        )
    $$,
    'an invalid token failure can disable its device'
);

select is(
    (
        select count(*)::integer
        from public.push_notification_deliveries
        where status = 'FAILED'
    ),
    1,
    'permanent provider failure is marked failed'
);

select is(
    (
        select count(*)::integer
        from public.push_device_registrations
        where not is_active
    ),
    1,
    'invalid provider token disables one registration'
);

update public.notifications
set read_at =
    timestamp with time zone
        '2026-07-23 01:09:00+00'
where id =
    '8daaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';

select is(
    public.prepare_push_deliveries(
        timestamp with time zone
            '2026-07-23 01:10:00+00'
    ),
    0,
    'read notifications do not create new push deliveries'
);

select throws_ok(
    $$
        select *
        from public.claim_push_deliveries(
            0,
            now()
        )
    $$,
    '22023',
    null,
    'invalid claim limits are rejected'
);

select throws_ok(
    $$
        select public.prepare_push_deliveries(
            cast(null as timestamp with time zone)
        )
    $$,
    '22023',
    null,
    'null preparation timestamps are rejected'
);

select is(
    public.complete_push_delivery(
        '8f111111-1111-4111-8111-111111111111',
        true,
        'projects/test/messages/missing',
        null,
        false,
        false,
        null,
        now()
    ),
    false,
    'completing an unknown delivery returns false'
);

set local role authenticated;
set local request.jwt.claim.sub =
    '81111111-1111-4111-8111-111111111111';

select is(
    public.unregister_push_device(
        '8ebbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb'
    ),
    false,
    'User A cannot unregister User B installation'
);

select is(
    public.unregister_push_device(
        '8eaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
    ),
    true,
    'User A can unregister User A installation'
);

reset role;

select is(
    (
        select count(*)::integer
        from public.push_device_registrations
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    0,
    'User A registration is removed'
);

select is(
    (
        select count(*)::integer
        from public.push_notification_deliveries
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    0,
    'unregistering cascades User A delivery history'
);

delete from auth.users
where id =
    '82222222-2222-4222-8222-222222222222';

select is(
    (
        select count(*)::integer
        from public.push_device_registrations
        where user_id =
            '82222222-2222-4222-8222-222222222222'
    ),
    0,
    'deleting User B cascades its device registration'
);

set local role authenticated;
set local request.jwt.claim.sub =
    '00000000-0000-0000-0000-000000000000';

select throws_ok(
    $$
        select public.prepare_push_deliveries(now())
    $$,
    '42501',
    null,
    'authenticated cannot execute server delivery preparation'
);

reset role;

select * from finish();

rollback;
