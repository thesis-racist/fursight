begin;

create extension if not exists pgtap
with schema extensions;

select plan(22);

select ok(
    to_regprocedure(
        'fursight_private.cleanup_expired_rate_limit_counters()'
    ) is not null,
    'rate-limit cleanup function exists'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'fursight_private.cleanup_expired_rate_limit_counters()'
            ::regprocedure
    ),
    true,
    'rate-limit cleanup function is security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'fursight_private.cleanup_expired_rate_limit_counters()'
            ::regprocedure
    ),
    'rate-limit cleanup function controls search_path'
);

select is(
    has_function_privilege(
        'anon',
        'fursight_private.cleanup_expired_rate_limit_counters()',
        'EXECUTE'
    ),
    false,
    'anon cannot execute rate-limit cleanup'
);

select is(
    has_function_privilege(
        'authenticated',
        'fursight_private.cleanup_expired_rate_limit_counters()',
        'EXECUTE'
    ),
    false,
    'authenticated cannot execute rate-limit cleanup'
);

select is(
    has_function_privilege(
        'service_role',
        'fursight_private.cleanup_expired_rate_limit_counters()',
        'EXECUTE'
    ),
    false,
    'service role cannot directly execute rate-limit cleanup'
);

select ok(
    exists (
        select 1
        from pg_indexes
        where schemaname = 'public'
          and tablename = 'ai_rate_limits'
          and indexname = 'ai_rate_limits_window_start_idx'
    ),
    'AI rate-limit cleanup index exists'
);

select ok(
    exists (
        select 1
        from pg_indexes
        where schemaname = 'public'
          and tablename = 'vet_search_rate_limits'
          and indexname = 'vet_search_rate_limits_window_start_idx'
    ),
    'vet-search rate-limit cleanup index exists'
);

select ok(
    exists (
        select 1
        from cron.job
        where jobname = 'fursight-cleanup-rate-limit-counters'
    ),
    'rate-limit cleanup cron job exists'
);

select results_eq(
    $$
        select schedule
        from cron.job
        where jobname = 'fursight-cleanup-rate-limit-counters'
    $$,
    array['17 3 * * *'::text],
    'rate-limit cleanup cron job runs daily at 03:17 UTC'
);

select results_eq(
    $$
        select command
        from cron.job
        where jobname = 'fursight-cleanup-rate-limit-counters'
    $$,
    array[
        'select fursight_private.cleanup_expired_rate_limit_counters();'
        ::text
    ],
    'rate-limit cleanup cron job calls the private cleanup function'
);

select results_eq(
    $$
        select active
        from cron.job
        where jobname = 'fursight-cleanup-rate-limit-counters'
    $$,
    array[true],
    'rate-limit cleanup cron job is active'
);

insert into auth.users (
    id,
    email
)
values (
    '96666666-6666-4666-8666-666666666666',
    'phase23-rate-limit@example.test'
);

insert into public.ai_rate_limits (
    user_id,
    window_start,
    request_count
)
values
    (
        '96666666-6666-4666-8666-666666666666',
        date_trunc('hour', now()) - interval '8 days',
        1
    ),
    (
        '96666666-6666-4666-8666-666666666666',
        date_trunc('hour', now()) - interval '7 days',
        2
    ),
    (
        '96666666-6666-4666-8666-666666666666',
        date_trunc('hour', now()) - interval '1 day',
        3
    );

insert into public.vet_search_rate_limits (
    user_id,
    window_start,
    request_count
)
values
    (
        '96666666-6666-4666-8666-666666666666',
        date_trunc('hour', now()) - interval '8 days',
        1
    ),
    (
        '96666666-6666-4666-8666-666666666666',
        date_trunc('hour', now()) - interval '7 days',
        2
    ),
    (
        '96666666-6666-4666-8666-666666666666',
        date_trunc('hour', now()) - interval '1 day',
        3
    );

create temporary table phase23_cleanup_result as
select fursight_private.cleanup_expired_rate_limit_counters()
    as payload;

select results_eq(
    $$
        select (payload ->> 'ai_deleted')::bigint
        from phase23_cleanup_result
    $$,
    array[1::bigint],
    'cleanup deletes one expired AI counter'
);

select results_eq(
    $$
        select (payload ->> 'vet_deleted')::bigint
        from phase23_cleanup_result
    $$,
    array[1::bigint],
    'cleanup deletes one expired vet-search counter'
);

select is(
    (
        select count(*)
        from public.ai_rate_limits
        where window_start <
            date_trunc('hour', now()) - interval '7 days'
    ),
    0::bigint,
    'expired AI counters are removed'
);

select is(
    (
        select count(*)
        from public.ai_rate_limits
        where window_start >=
            date_trunc('hour', now()) - interval '7 days'
    ),
    2::bigint,
    'AI counters at or inside the retention boundary remain'
);

select is(
    (
        select count(*)
        from public.vet_search_rate_limits
        where window_start <
            date_trunc('hour', now()) - interval '7 days'
    ),
    0::bigint,
    'expired vet-search counters are removed'
);

select is(
    (
        select count(*)
        from public.vet_search_rate_limits
        where window_start >=
            date_trunc('hour', now()) - interval '7 days'
    ),
    2::bigint,
    'vet-search counters at or inside the retention boundary remain'
);

create temporary table phase23_second_cleanup_result as
select fursight_private.cleanup_expired_rate_limit_counters()
    as payload;

select results_eq(
    $$
        select (payload ->> 'ai_deleted')::bigint
        from phase23_second_cleanup_result
    $$,
    array[0::bigint],
    'a second cleanup is idempotent for AI counters'
);

select results_eq(
    $$
        select (payload ->> 'vet_deleted')::bigint
        from phase23_second_cleanup_result
    $$,
    array[0::bigint],
    'a second cleanup is idempotent for vet-search counters'
);

set local role service_role;

select ok(
    public.consume_ai_quota(
        '96666666-6666-4666-8666-666666666666',
        10
    ),
    'AI quota consumption still works after cleanup'
);

select ok(
    public.consume_vet_search_quota(
        '96666666-6666-4666-8666-666666666666',
        10
    ),
    'vet-search quota consumption still works after cleanup'
);

reset role;

select * from finish();

rollback;
