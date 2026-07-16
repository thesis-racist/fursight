begin;

create extension if not exists pgtap with schema extensions;

select plan(56);

select ok(
    to_regclass(
        'public.push_device_registrations'
    ) is not null,
    'push_device_registrations exists'
);

select ok(
    to_regclass(
        'public.push_notification_deliveries'
    ) is not null,
    'push_notification_deliveries exists'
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
              'push_device_registrations'
    ),
    array[
        'id',
        'user_id',
        'installation_id',
        'fcm_token',
        'platform',
        'app_version',
        'is_active',
        'last_seen_at',
        'disabled_at',
        'created_at',
        'updated_at'
    ]::text[],
    'device registration columns are correct'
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
              'push_notification_deliveries'
    ),
    array[
        'id',
        'notification_id',
        'user_id',
        'device_registration_id',
        'status',
        'attempt_count',
        'next_attempt_at',
        'claimed_at',
        'sent_at',
        'provider_message_id',
        'last_error_code',
        'created_at',
        'updated_at'
    ]::text[],
    'push delivery columns are correct'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.push_device_registrations'::regclass
          and conname =
              'push_device_registrations_pkey'
          and contype = 'p'
    ),
    'device registration primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.push_device_registrations'::regclass
          and conname =
              'push_device_registrations_installation_id_key'
          and contype = 'u'
    ),
    'installation IDs are unique'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.push_device_registrations'::regclass
          and conname =
              'push_device_registrations_fcm_token_key'
          and contype = 'u'
    ),
    'FCM tokens are unique'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.push_device_registrations'::regclass
          and conname =
              'push_device_registrations_user_id_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'device registrations cascade from Auth users'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.push_notification_deliveries'::regclass
          and conname =
              'push_notification_deliveries_notification_device_key'
          and contype = 'u'
    ),
    'notification-device deliveries are unique'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.push_notification_deliveries'::regclass
          and conname =
              'push_notification_deliveries_notification_owner_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'delivery notification ownership cascades'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.push_notification_deliveries'::regclass
          and conname =
              'push_notification_deliveries_device_owner_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'delivery device ownership cascades'
);

select is(
    (
        select count(*)::integer
        from pg_constraint
        where conrelid =
            'public.push_device_registrations'::regclass
          and conname in (
              'push_device_registrations_platform_check',
              'push_device_registrations_token_check',
              'push_device_registrations_app_version_check',
              'push_device_registrations_active_check'
          )
    ),
    4,
    'device validation constraints exist'
);

select is(
    (
        select count(*)::integer
        from pg_constraint
        where conrelid =
            'public.push_notification_deliveries'::regclass
          and conname in (
              'push_notification_deliveries_status_check',
              'push_notification_deliveries_attempt_count_check',
              'push_notification_deliveries_provider_message_check',
              'push_notification_deliveries_error_code_check',
              'push_notification_deliveries_state_check'
          )
    ),
    5,
    'delivery validation constraints exist'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid =
            'public.push_device_registrations'::regclass
    ),
    true,
    'RLS is enabled on device registrations'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid =
            'public.push_notification_deliveries'::regclass
    ),
    true,
    'RLS is enabled on push deliveries'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename =
              'push_device_registrations'
    ),
    0,
    'device registrations have no client policies'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename =
              'push_notification_deliveries'
    ),
    0,
    'push deliveries have no client policies'
);

select is(
    has_table_privilege(
        'anon',
        'public.push_device_registrations',
        'SELECT'
    ),
    false,
    'anon cannot read device registrations'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.push_device_registrations',
        'SELECT'
    ),
    false,
    'authenticated cannot read device registrations'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.push_device_registrations',
        'INSERT'
    ),
    false,
    'authenticated cannot directly insert registrations'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.push_device_registrations',
        'UPDATE'
    ),
    false,
    'authenticated cannot directly update registrations'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.push_device_registrations',
        'DELETE'
    ),
    false,
    'authenticated cannot directly delete registrations'
);

select is(
    has_table_privilege(
        'service_role',
        'public.push_device_registrations',
        'SELECT'
    ),
    true,
    'service role can read device registrations'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.push_notification_deliveries',
        'SELECT'
    ),
    false,
    'authenticated cannot read push deliveries'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.push_notification_deliveries',
        'INSERT'
    ),
    false,
    'authenticated cannot insert push deliveries'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.push_notification_deliveries',
        'UPDATE'
    ),
    false,
    'authenticated cannot update push deliveries'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.push_notification_deliveries',
        'DELETE'
    ),
    false,
    'authenticated cannot delete push deliveries'
);

select is(
    has_table_privilege(
        'service_role',
        'public.push_notification_deliveries',
        'SELECT'
    ),
    true,
    'service role can read push deliveries'
);

select ok(
    to_regprocedure(
        'public.register_push_device(uuid,text,text)'
    ) is not null,
    'register_push_device exists'
);

select ok(
    to_regprocedure(
        'public.unregister_push_device(uuid)'
    ) is not null,
    'unregister_push_device exists'
);

select ok(
    to_regprocedure(
        'public.prepare_push_deliveries(timestamp with time zone)'
    ) is not null,
    'prepare_push_deliveries exists'
);

select ok(
    to_regprocedure(
        'public.claim_push_deliveries(integer,timestamp with time zone)'
    ) is not null,
    'claim_push_deliveries exists'
);

select ok(
    to_regprocedure(
        'public.complete_push_delivery(uuid,boolean,text,text,boolean,boolean,integer,timestamp with time zone)'
    ) is not null,
    'complete_push_delivery exists'
);

select ok(
    to_regprocedure(
        'public.invoke_push_dispatch()'
    ) is not null,
    'invoke_push_dispatch exists'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.register_push_device(uuid,text,text)',
        'EXECUTE'
    ),
    true,
    'authenticated can register its installation'
);

select is(
    has_function_privilege(
        'anon',
        'public.register_push_device(uuid,text,text)',
        'EXECUTE'
    ),
    false,
    'anon cannot register an installation'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.unregister_push_device(uuid)',
        'EXECUTE'
    ),
    true,
    'authenticated can unregister its installation'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.prepare_push_deliveries(timestamp with time zone)',
        'EXECUTE'
    ),
    false,
    'authenticated cannot prepare deliveries'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.claim_push_deliveries(integer,timestamp with time zone)',
        'EXECUTE'
    ),
    false,
    'authenticated cannot claim deliveries'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.complete_push_delivery(uuid,boolean,text,text,boolean,boolean,integer,timestamp with time zone)',
        'EXECUTE'
    ),
    false,
    'authenticated cannot complete deliveries'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.invoke_push_dispatch()',
        'EXECUTE'
    ),
    false,
    'authenticated cannot invoke the dispatcher'
);

select is(
    has_function_privilege(
        'service_role',
        'public.claim_push_deliveries(integer,timestamp with time zone)',
        'EXECUTE'
    ),
    true,
    'service role can claim deliveries'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'public.register_push_device(uuid,text,text)'::regprocedure
    ),
    true,
    'registration RPC is security definer'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'public.claim_push_deliveries(integer,timestamp with time zone)'::regprocedure
    ),
    true,
    'claim RPC is security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'public.register_push_device(uuid,text,text)'::regprocedure
    ),
    'registration RPC has a controlled search path'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'public.invoke_push_dispatch()'::regprocedure
    ),
    'dispatcher invocation has a controlled search path'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid =
            'public.push_device_registrations'::regclass
          and tgname =
              'update_push_device_registrations_updated_at'
          and not tgisinternal
    ),
    'device updated_at trigger exists'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid =
            'public.push_notification_deliveries'::regclass
          and tgname =
              'update_push_notification_deliveries_updated_at'
          and not tgisinternal
    ),
    'delivery updated_at trigger exists'
);

select ok(
    to_regclass(
        'public.push_device_registrations_user_active_idx'
    ) is not null,
    'device active index exists'
);

select ok(
    to_regclass(
        'public.push_notification_deliveries_claim_idx'
    ) is not null,
    'delivery claim index exists'
);

select ok(
    to_regclass(
        'public.push_notification_deliveries_user_created_idx'
    ) is not null,
    'delivery user index exists'
);

select ok(
    to_regclass(
        'public.push_notification_deliveries_notification_idx'
    ) is not null,
    'delivery notification index exists'
);

select ok(
    exists (
        select 1
        from pg_extension
        where extname = 'pg_net'
    ),
    'pg_net is enabled'
);

select is(
    (
        select count(*)::integer
        from cron.job
        where jobname =
            'fursight-dispatch-push-notifications'
          and schedule = '*/5 * * * *'
          and active
    ),
    1,
    'one active five-minute push dispatch job exists'
);

select ok(
    (
        select command like
            '%invoke_push_dispatch%'
        from cron.job
        where jobname =
            'fursight-dispatch-push-notifications'
    ),
    'Cron invokes the push dispatcher function'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.notifications'::regclass
          and conname =
              'notifications_id_user_id_key'
          and contype = 'u'
    ),
    'notifications has a composite ownership key'
);

select * from finish();

rollback;
