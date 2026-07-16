begin;

create extension if not exists pgtap with schema extensions;

select plan(29);

insert into auth.users (
    id,
    email
)
values
    (
        '81111111-1111-4111-8111-111111111111',
        'phase21-user-a@example.test'
    ),
    (
        '82222222-2222-4222-8222-222222222222',
        'phase21-user-b@example.test'
    );

select is(
    (
        select count(*)::integer
        from public.notification_preferences
        where user_id in (
            '81111111-1111-4111-8111-111111111111',
            '82222222-2222-4222-8222-222222222222'
        )
    ),
    2,
    'new Auth users receive preference rows'
);

select is(
    (
        select reminder_days_before
        from public.notification_preferences
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    array[7, 1, 0]::smallint[],
    'default reminder lead days are seven one and zero'
);

select is(
    (
        select time_zone
        from public.notification_preferences
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    'Asia/Manila',
    'default notification time zone is Asia Manila'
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
        'Reminder Pet A',
        'Mixed',
        'Unknown',
        0
    ),
    (
        '8bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '82222222-2222-4222-8222-222222222222',
        'CAT',
        'Reminder Pet B',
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
        '8c000000-0000-4000-8000-000000000000',
        '81111111-1111-4111-8111-111111111111',
        '8aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        'VACCINATION',
        'Due today',
        date '2026-01-01',
        date '2026-07-16'
    ),
    (
        '8c111111-1111-4111-8111-111111111111',
        '81111111-1111-4111-8111-111111111111',
        '8aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        'DEWORMING',
        'Due tomorrow',
        date '2026-01-01',
        date '2026-07-17'
    ),
    (
        '8c777777-7777-4777-8777-777777777777',
        '81111111-1111-4111-8111-111111111111',
        '8aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        'VET_VISIT',
        'Due in seven days',
        date '2026-01-01',
        date '2026-07-23'
    ),
    (
        '8c222222-2222-4222-8222-222222222222',
        '81111111-1111-4111-8111-111111111111',
        '8aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
        'OTHER',
        'No matching lead day',
        date '2026-01-01',
        date '2026-07-18'
    ),
    (
        '8cbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        '82222222-2222-4222-8222-222222222222',
        '8bbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb',
        'LAB_RESULT',
        'User B due today',
        date '2026-01-01',
        date '2026-07-16'
    );

update public.notification_preferences
set reminders_enabled = false
where user_id =
    '82222222-2222-4222-8222-222222222222';

select is(
    public.generate_due_medical_reminders(
        timestamp with time zone
            '2026-07-16 00:30:00+00'
    ),
    3,
    'generator creates three matching User A reminders'
);

select is(
    (
        select count(*)::integer
        from public.notifications
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    3,
    'User A receives three reminders'
);

select is(
    (
        select array_agg(
            lead_days
            order by lead_days
        )
        from public.notifications
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    array[0, 1, 7]::smallint[],
    'generated reminders use configured lead days'
);

select results_eq(
    $$
        select title
        from public.notifications
        where user_id =
            '81111111-1111-4111-8111-111111111111'
        order by lead_days
    $$,
    $$
        values
            ('Vaccination reminder'::text),
            ('Deworming reminder'::text),
            ('Veterinary visit reminder'::text)
    $$,
    'generated titles match medical record types'
);

select is(
    public.generate_due_medical_reminders(
        timestamp with time zone
            '2026-07-16 01:30:00+00'
    ),
    0,
    'hourly rerun creates no duplicate reminders'
);

select is(
    (
        select count(*)::integer
        from public.notifications
    ),
    3,
    'deduplication preserves exactly three rows'
);

update public.notification_preferences
set reminders_enabled = true
where user_id =
    '82222222-2222-4222-8222-222222222222';

select is(
    public.generate_due_medical_reminders(
        timestamp with time zone
            '2026-07-16 02:30:00+00'
    ),
    1,
    'enabling User B creates User B due reminder'
);

set local role authenticated;
set local request.jwt.claim.sub =
    '81111111-1111-4111-8111-111111111111';

select is(
    (
        select count(*)::integer
        from public.notifications
    ),
    3,
    'User A sees only User A notifications'
);

select results_eq(
    $$
        update public.notifications
        set
            read_at = now(),
            dismissed_at = now()
        where medical_record_id =
            '8c000000-0000-4000-8000-000000000000'
        returning medical_record_id
    $$,
    $$
        values (
            '8c000000-0000-4000-8000-000000000000'::uuid
        )
    $$,
    'User A can mark and dismiss User A notification'
);

select throws_ok(
    $$
        update public.notifications
        set title = 'Changed by client'
    $$,
    '42501',
    null,
    'authenticated cannot change generated notification content'
);

select is_empty(
    $$
        update public.notifications
        set read_at = now()
        where user_id =
            '82222222-2222-4222-8222-222222222222'
        returning id
    $$,
    'User A cannot update User B notification'
);

select throws_ok(
    $$
        insert into public.notifications (
            user_id,
            pet_id,
            medical_record_id,
            notification_type,
            title,
            message,
            due_on,
            lead_days
        )
        values (
            '81111111-1111-4111-8111-111111111111',
            '8aaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            '8c000000-0000-4000-8000-000000000000',
            'MEDICAL_DUE',
            'Forged',
            'Forged',
            date '2026-07-16',
            0
        )
    $$,
    '42501',
    null,
    'authenticated cannot forge notifications'
);

select throws_ok(
    $$delete from public.notifications$$,
    '42501',
    null,
    'authenticated cannot delete notification rows'
);

select throws_ok(
    $$
        update public.notification_preferences
        set time_zone = 'Not/A_Time_Zone'
    $$,
    '23514',
    null,
    'invalid IANA time zone is rejected'
);

select throws_ok(
    $$
        select public.generate_due_medical_reminders(
            cast(null as timestamp with time zone)
        )
    $$,
    '42501',
    null,
    'authenticated cannot execute the generator'
);

reset role;

select is(
    (
        select count(*)::integer
        from public.notifications
        where user_id =
            '82222222-2222-4222-8222-222222222222'
    ),
    1,
    'User B has one generated reminder'
);

update public.notification_preferences
set reminder_days_before = array[1]::smallint[]
where user_id =
    '81111111-1111-4111-8111-111111111111';

select is(
    (
        select count(*)::integer
        from public.notifications
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    1,
    'changing lead days removes no-longer-configured reminders'
);

update public.notification_preferences
set notifications_enabled = false
where user_id =
    '81111111-1111-4111-8111-111111111111';

select is(
    (
        select count(*)::integer
        from public.notifications
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    0,
    'disabling notifications clears generated rows'
);

update public.notification_preferences
set notifications_enabled = true
where user_id =
    '81111111-1111-4111-8111-111111111111';

select is(
    public.generate_due_medical_reminders(
        timestamp with time zone
            '2026-07-16 03:30:00+00'
    ),
    1,
    'reenabling notifications allows regeneration'
);

update public.medical_records
set next_due_on = date '2026-08-01'
where id =
    '8c111111-1111-4111-8111-111111111111';

select is(
    (
        select count(*)::integer
        from public.notifications
        where medical_record_id =
            '8c111111-1111-4111-8111-111111111111'
    ),
    0,
    'changing a due date removes stale reminder rows'
);

update public.medical_records
set next_due_on = date '2026-07-17'
where id =
    '8c111111-1111-4111-8111-111111111111';

select is(
    public.generate_due_medical_reminders(
        timestamp with time zone
            '2026-07-16 04:30:00+00'
    ),
    1,
    'updated matching due date regenerates reminder'
);

delete from public.medical_records
where id =
    '8c111111-1111-4111-8111-111111111111';

select is(
    (
        select count(*)::integer
        from public.notifications
        where medical_record_id =
            '8c111111-1111-4111-8111-111111111111'
    ),
    0,
    'deleting a medical record cascades its notification'
);

delete from auth.users
where id =
    '82222222-2222-4222-8222-222222222222';

select is(
    (
        select count(*)::integer
        from public.notification_preferences
        where user_id =
            '82222222-2222-4222-8222-222222222222'
    ),
    0,
    'deleting an Auth user cascades preferences'
);

select is(
    (
        select count(*)::integer
        from public.notifications
        where user_id =
            '82222222-2222-4222-8222-222222222222'
    ),
    0,
    'deleting an Auth user cascades notifications'
);

select throws_ok(
    $$
        select public.generate_due_medical_reminders(
            cast(null as timestamp with time zone)
        )
    $$,
    '22023',
    null,
    'generator rejects a null run timestamp'
);

select is(
    public.generate_due_medical_reminders(
        timestamp with time zone
            '2026-10-01 00:00:00+00'
    ),
    0,
    'generator returns zero when no reminders match'
);

select * from finish();

rollback;
