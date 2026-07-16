begin;

create extension if not exists pgtap with schema extensions;

select plan(25);

select ok(
    to_regclass(
        'public.vet_search_rate_limits'
    ) is not null,
    'vet_search_rate_limits exists'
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
              'vet_search_rate_limits'
    ),
    array[
        'user_id',
        'window_start',
        'request_count'
    ]::text[],
    'vet_search_rate_limits has expected columns'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.vet_search_rate_limits'::regclass
          and conname =
              'vet_search_rate_limits_pkey'
          and contype = 'p'
    ),
    'vet search quota primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.vet_search_rate_limits'::regclass
          and conname =
              'vet_search_rate_limits_user_id_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'vet search quota user foreign key cascades'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.vet_search_rate_limits'::regclass
          and conname =
              'vet_search_rate_limits_request_count_check'
          and contype = 'c'
    ),
    'vet search quota count validation exists'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid =
            'public.vet_search_rate_limits'::regclass
    ),
    true,
    'RLS is enabled on vet search quota counters'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename =
              'vet_search_rate_limits'
    ),
    0,
    'vet search quota counters have no client policies'
);

select is(
    has_table_privilege(
        'anon',
        'public.vet_search_rate_limits',
        'SELECT'
    ),
    false,
    'anon cannot read vet search quota counters'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.vet_search_rate_limits',
        'SELECT'
    ),
    false,
    'authenticated cannot read vet search quota counters'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.vet_search_rate_limits',
        'INSERT'
    ),
    false,
    'authenticated cannot insert vet search quota counters'
);

select is(
    has_table_privilege(
        'service_role',
        'public.vet_search_rate_limits',
        'SELECT'
    ),
    true,
    'service_role can read vet search quota counters'
);

select ok(
    to_regprocedure(
        'public.consume_vet_search_quota(uuid,integer)'
    ) is not null,
    'vet search quota function exists'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'public.consume_vet_search_quota(uuid,integer)'::regprocedure
    ),
    true,
    'vet search quota function is security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'public.consume_vet_search_quota(uuid,integer)'::regprocedure
    ),
    'vet search quota function has a controlled search_path'
);

select is(
    has_function_privilege(
        'anon',
        'public.consume_vet_search_quota(uuid,integer)',
        'EXECUTE'
    ),
    false,
    'anon cannot consume vet search quota'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.consume_vet_search_quota(uuid,integer)',
        'EXECUTE'
    ),
    false,
    'authenticated cannot directly consume vet search quota'
);

select is(
    has_function_privilege(
        'service_role',
        'public.consume_vet_search_quota(uuid,integer)',
        'EXECUTE'
    ),
    true,
    'service_role can consume vet search quota'
);

insert into auth.users (
    id,
    email
)
values
    (
        '81111111-1111-4111-8111-111111111111',
        'phase20-quota-user-a@example.test'
    ),
    (
        '82222222-2222-4222-8222-222222222222',
        'phase20-quota-user-b@example.test'
    );

select is(
    public.consume_vet_search_quota(
        '81111111-1111-4111-8111-111111111111',
        2
    ),
    true,
    'first vet search is allowed'
);

select is(
    public.consume_vet_search_quota(
        '81111111-1111-4111-8111-111111111111',
        2
    ),
    true,
    'second vet search is allowed'
);

select is(
    public.consume_vet_search_quota(
        '81111111-1111-4111-8111-111111111111',
        2
    ),
    false,
    'vet search above the hourly limit is rejected'
);

select is(
    (
        select request_count
        from public.vet_search_rate_limits
        where user_id =
            '81111111-1111-4111-8111-111111111111'
          and window_start =
              date_trunc('hour', now())
    ),
    2,
    'rejected searches do not increment the counter'
);

select is(
    public.consume_vet_search_quota(
        '82222222-2222-4222-8222-222222222222',
        2
    ),
    true,
    'another user has an independent quota'
);

select is(
    public.consume_vet_search_quota(
        null,
        2
    ),
    false,
    'null user identifier is rejected'
);

select is(
    public.consume_vet_search_quota(
        '81111111-1111-4111-8111-111111111111',
        0
    ),
    false,
    'non-positive quota limit is rejected'
);

delete from auth.users
where id =
    '81111111-1111-4111-8111-111111111111';

select is(
    (
        select count(*)::integer
        from public.vet_search_rate_limits
        where user_id =
            '81111111-1111-4111-8111-111111111111'
    ),
    0,
    'deleting an Auth user cascades quota counters'
);

select * from finish();

rollback;
