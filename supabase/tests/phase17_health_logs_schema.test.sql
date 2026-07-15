begin;

create extension if not exists pgtap with schema extensions;

select plan(36);

select ok(
    to_regclass('public.health_logs') is not null,
    'public.health_logs exists'
);

select is(
    (
        select array_agg(
            column_name::text
            order by ordinal_position
        )
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'health_logs'
    ),
    array[
        'id',
        'user_id',
        'pet_id',
        'logged_on',
        'log_type',
        'category_code',
        'numeric_value',
        'unit',
        'note',
        'created_at',
        'updated_at'
    ]::text[],
    'health_logs has the expected columns in order'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.health_logs'::regclass
          and conname = 'health_logs_pkey'
          and contype = 'p'
    ),
    'health_logs primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.health_logs'::regclass
          and conname = 'health_logs_user_id_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'health_logs user foreign key cascades on account deletion'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.health_logs'::regclass
          and conname = 'health_logs_pet_owner_fkey'
          and contype = 'f'
          and confdeltype = 'c'
          and pg_get_constraintdef(oid) like
              '%FOREIGN KEY (pet_id, user_id)%'
          and pg_get_constraintdef(oid) like
              '%REFERENCES%pets(id, user_id)%'
          and pg_get_constraintdef(oid) like
              '%ON DELETE CASCADE%'
    ),
    'health_logs enforces same-user pet ownership'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.pets'::regclass
          and conname = 'pets_id_user_id_key'
          and contype = 'u'
    ),
    'pets has the composite ownership key'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.health_logs'::regclass
          and conname = 'health_logs_log_type_check'
          and contype = 'c'
    ),
    'health_logs log type constraint exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.health_logs'::regclass
          and conname = 'health_logs_note_length_check'
          and contype = 'c'
    ),
    'health_logs note length constraint exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.health_logs'::regclass
          and conname = 'health_logs_value_shape_check'
          and contype = 'c'
    ),
    'health_logs structured value constraint exists'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid = 'public.health_logs'::regclass
    ),
    true,
    'RLS is enabled on health_logs'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'health_logs'
    ),
    4,
    'health_logs has four authenticated ownership policies'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'health_logs'
          and policyname = 'health_logs_select_own'
          and cmd = 'SELECT'
          and 'authenticated' = any(roles)
          and qual like '%auth.uid%'
    ),
    'health_logs select policy is owner-scoped'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'health_logs'
          and policyname = 'health_logs_insert_own'
          and cmd = 'INSERT'
          and 'authenticated' = any(roles)
          and with_check like '%auth.uid%'
    ),
    'health_logs insert policy is owner-scoped'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'health_logs'
          and policyname = 'health_logs_update_own'
          and cmd = 'UPDATE'
          and 'authenticated' = any(roles)
          and qual like '%auth.uid%'
          and with_check like '%auth.uid%'
    ),
    'health_logs update policy checks old and new ownership'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'health_logs'
          and policyname = 'health_logs_delete_own'
          and cmd = 'DELETE'
          and 'authenticated' = any(roles)
          and qual like '%auth.uid%'
    ),
    'health_logs delete policy is owner-scoped'
);

select is(
    has_table_privilege(
        'anon',
        'public.health_logs',
        'SELECT'
    ),
    false,
    'anon has no health_logs select grant'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.health_logs',
        'SELECT'
    ),
    true,
    'authenticated can select health_logs subject to RLS'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.health_logs',
        'INSERT'
    ),
    true,
    'authenticated can insert health_logs subject to RLS'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.health_logs',
        'UPDATE'
    ),
    true,
    'authenticated can update health_logs subject to RLS'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.health_logs',
        'DELETE'
    ),
    true,
    'authenticated can delete health_logs subject to RLS'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.health_logs',
        'TRUNCATE'
    ),
    false,
    'authenticated cannot truncate health_logs'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.pets',
        'TRUNCATE'
    ),
    false,
    'authenticated cannot truncate pets'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'pets'
          and policyname in (
              'pets_select_own',
              'pets_insert_own',
              'pets_update_own',
              'pets_delete_own'
          )
    ),
    4,
    'pets uses four stable ownership policies'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'pets'
          and policyname = 'pets_update_own'
          and cmd = 'UPDATE'
          and qual like '%auth.uid%'
          and with_check like '%auth.uid%'
    ),
    'pets update policy prevents ownership transfer'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid = 'public.health_logs'::regclass
          and tgname = 'update_health_logs_updated_at'
          and not tgisinternal
    ),
    'health_logs updated_at trigger exists'
);

select ok(
    to_regclass(
        'public.health_logs_user_logged_on_created_at_idx'
    ) is not null,
    'health_logs user/date index exists'
);

select ok(
    to_regclass(
        'public.health_logs_pet_logged_on_created_at_idx'
    ) is not null,
    'health_logs pet/date index exists'
);

select ok(
    to_regclass(
        'public.health_logs_pet_type_logged_on_idx'
    ) is not null,
    'health_logs pet/type/date index exists'
);

insert into auth.users (
    id,
    email
)
values (
    '11111111-1111-4111-8111-111111111111',
    'phase17-schema-user@example.test'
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
    'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
    '11111111-1111-4111-8111-111111111111',
    'DOG',
    'Schema Pet',
    'Mixed',
    'Unknown',
    0
);

select lives_ok(
    $$
        insert into public.health_logs (
            user_id,
            pet_id,
            logged_on,
            log_type,
            category_code,
            numeric_value,
            note
        )
        values (
            '11111111-1111-4111-8111-111111111111',
            'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'APPETITE',
            'VERY_GOOD',
            5,
            'Ate normally'
        )
    $$,
    'valid appetite log is accepted'
);

select lives_ok(
    $$
        insert into public.health_logs (
            user_id,
            pet_id,
            logged_on,
            log_type,
            numeric_value,
            unit,
            note
        )
        values (
            '11111111-1111-4111-8111-111111111111',
            'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'WEIGHT',
            8.25,
            'kg',
            'Measured before breakfast'
        )
    $$,
    'valid weight log is accepted'
);

select throws_ok(
    $$
        insert into public.health_logs (
            user_id,
            pet_id,
            logged_on,
            log_type,
            note
        )
        values (
            '11111111-1111-4111-8111-111111111111',
            'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'UNKNOWN',
            ''
        )
    $$,
    '23514',
    null,
    'unknown log type is rejected'
);

select throws_ok(
    $$
        insert into public.health_logs (
            user_id,
            pet_id,
            logged_on,
            log_type,
            category_code,
            numeric_value,
            note
        )
        values (
            '11111111-1111-4111-8111-111111111111',
            'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'APPETITE',
            'VERY_GOOD',
            6,
            ''
        )
    $$,
    '23514',
    null,
    'appetite score above five is rejected'
);

select throws_ok(
    $$
        insert into public.health_logs (
            user_id,
            pet_id,
            logged_on,
            log_type,
            category_code,
            note
        )
        values (
            '11111111-1111-4111-8111-111111111111',
            'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'ENERGY',
            'SLEEPY',
            ''
        )
    $$,
    '23514',
    null,
    'unknown energy category is rejected'
);

select throws_ok(
    $$
        insert into public.health_logs (
            user_id,
            pet_id,
            logged_on,
            log_type,
            note
        )
        values (
            '11111111-1111-4111-8111-111111111111',
            'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'WEIGHT',
            ''
        )
    $$,
    '23514',
    null,
    'weight log without a numeric kilogram value is rejected'
);

select throws_ok(
    $$
        insert into public.health_logs (
            user_id,
            pet_id,
            logged_on,
            log_type,
            category_code,
            note
        )
        values (
            '11111111-1111-4111-8111-111111111111',
            'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'NOTES',
            'UNEXPECTED',
            ''
        )
    $$,
    '23514',
    null,
    'notes log cannot contain a structured category'
);

select throws_ok(
    $$
        insert into public.health_logs (
            user_id,
            pet_id,
            logged_on,
            log_type,
            note
        )
        values (
            '11111111-1111-4111-8111-111111111111',
            'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa',
            current_date,
            'NOTES',
            repeat('x', 2001)
        )
    $$,
    '23514',
    null,
    'health log note over 2000 characters is rejected'
);

select * from finish();

rollback;
