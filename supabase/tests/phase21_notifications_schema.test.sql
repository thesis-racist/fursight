begin;

create extension if not exists pgtap with schema extensions;

select plan(53);

select ok(
    to_regclass(
        'public.notification_preferences'
    ) is not null,
    'notification_preferences exists'
);

select ok(
    to_regclass('public.notifications') is not null,
    'notifications exists'
);

select is(
    (
        select array_agg(
            column_name::text
            order by ordinal_position
        )
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'notification_preferences'
    ),
    array[
        'user_id',
        'notifications_enabled',
        'reminders_enabled',
        'reminder_days_before',
        'time_zone',
        'created_at',
        'updated_at'
    ]::text[],
    'notification_preferences has expected columns'
);

select is(
    (
        select array_agg(
            column_name::text
            order by ordinal_position
        )
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'notifications'
    ),
    array[
        'id',
        'user_id',
        'pet_id',
        'medical_record_id',
        'notification_type',
        'title',
        'message',
        'due_on',
        'lead_days',
        'read_at',
        'dismissed_at',
        'created_at'
    ]::text[],
    'notifications has expected columns'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.notification_preferences'::regclass
          and conname = 'notification_preferences_pkey'
          and contype = 'p'
    ),
    'notification preferences primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.notification_preferences'::regclass
          and conname =
              'notification_preferences_user_id_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'notification preference user foreign key cascades'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.notification_preferences'::regclass
          and conname =
              'notification_preferences_days_check'
          and contype = 'c'
    ),
    'reminder-day validation exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.notification_preferences'::regclass
          and conname =
              'notification_preferences_time_zone_length_check'
          and contype = 'c'
    ),
    'time-zone length validation exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.notifications'::regclass
          and conname = 'notifications_pkey'
          and contype = 'p'
    ),
    'notifications primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.notifications'::regclass
          and conname = 'notifications_user_id_fkey'
          and contype = 'f'
          and confdeltype = 'c'
    ),
    'notification user foreign key cascades'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.notifications'::regclass
          and conname =
              'notifications_medical_record_owner_fkey'
          and contype = 'f'
          and confdeltype = 'c'
          and pg_get_constraintdef(oid) like
              '%FOREIGN KEY (medical_record_id, user_id, pet_id)%'
    ),
    'notification record relation enforces owner and pet'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.notifications'::regclass
          and conname =
              'notifications_medical_due_key'
          and contype = 'u'
    ),
    'medical reminder deduplication key exists'
);

select is(
    (
        select count(*)::integer
        from pg_constraint
        where conrelid = 'public.notifications'::regclass
          and conname in (
              'notifications_type_check',
              'notifications_title_check',
              'notifications_message_check',
              'notifications_lead_days_check'
          )
    ),
    4,
    'all notification validation constraints exist'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid =
            'public.notification_preferences'::regclass
    ),
    true,
    'RLS is enabled on notification_preferences'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid = 'public.notifications'::regclass
    ),
    true,
    'RLS is enabled on notifications'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'notification_preferences'
    ),
    2,
    'notification preferences has two owner policies'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'notifications'
    ),
    2,
    'notifications has two owner policies'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'notification_preferences'
          and policyname =
              'notification_preferences_select_own'
          and cmd = 'SELECT'
          and 'authenticated' = any(roles)
          and qual like '%auth.uid%'
    ),
    'preference select policy is owner-scoped'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'notification_preferences'
          and policyname =
              'notification_preferences_update_own'
          and cmd = 'UPDATE'
          and qual like '%auth.uid%'
          and with_check like '%auth.uid%'
    ),
    'preference update checks old and new ownership'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'notifications'
          and policyname = 'notifications_select_own'
          and cmd = 'SELECT'
          and qual like '%auth.uid%'
    ),
    'notification select policy is owner-scoped'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'notifications'
          and policyname = 'notifications_update_own'
          and cmd = 'UPDATE'
          and qual like '%auth.uid%'
          and with_check like '%auth.uid%'
    ),
    'notification update checks old and new ownership'
);

select is(
    has_table_privilege(
        'anon',
        'public.notification_preferences',
        'SELECT'
    ),
    false,
    'anon cannot select notification preferences'
);

select is(
    has_table_privilege(
        'anon',
        'public.notifications',
        'SELECT'
    ),
    false,
    'anon cannot select notifications'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.notification_preferences',
        'SELECT'
    ),
    true,
    'authenticated can select notification preferences'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.notification_preferences',
        'INSERT'
    ),
    false,
    'authenticated cannot insert notification preferences'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.notification_preferences',
        'DELETE'
    ),
    false,
    'authenticated cannot delete notification preferences'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.notification_preferences',
        'notifications_enabled',
        'UPDATE'
    ),
    true,
    'authenticated can update notification enablement'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.notification_preferences',
        'reminders_enabled',
        'UPDATE'
    ),
    true,
    'authenticated can update reminder enablement'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.notification_preferences',
        'reminder_days_before',
        'UPDATE'
    ),
    true,
    'authenticated can update reminder lead days'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.notification_preferences',
        'time_zone',
        'UPDATE'
    ),
    true,
    'authenticated can update notification time zone'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.notification_preferences',
        'user_id',
        'UPDATE'
    ),
    false,
    'authenticated cannot update preference ownership'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.notifications',
        'SELECT'
    ),
    true,
    'authenticated can select notifications'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.notifications',
        'INSERT'
    ),
    false,
    'authenticated cannot insert notifications'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.notifications',
        'DELETE'
    ),
    false,
    'authenticated cannot delete notifications'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.notifications',
        'read_at',
        'UPDATE'
    ),
    true,
    'authenticated can mark notifications read'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.notifications',
        'dismissed_at',
        'UPDATE'
    ),
    true,
    'authenticated can dismiss notifications'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.notifications',
        'title',
        'UPDATE'
    ),
    false,
    'authenticated cannot change generated titles'
);

select is(
    has_table_privilege(
        'service_role',
        'public.notifications',
        'INSERT'
    ),
    true,
    'service role can generate notifications'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid = 'auth.users'::regclass
          and tgname =
              'on_auth_user_created_notification_preferences'
          and not tgisinternal
    ),
    'new Auth users receive notification preferences'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid =
            'public.notification_preferences'::regclass
          and tgname =
              'validate_notification_preference_time_zone'
          and not tgisinternal
    ),
    'notification time-zone validation trigger exists'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid =
            'public.notification_preferences'::regclass
          and tgname =
              'update_notification_preferences_updated_at'
          and not tgisinternal
    ),
    'notification preference updated_at trigger exists'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid =
            'public.notification_preferences'::regclass
          and tgname =
              'cleanup_notifications_for_preference_change'
          and not tgisinternal
    ),
    'preference cleanup trigger exists'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid = 'public.medical_records'::regclass
          and tgname =
              'cleanup_notifications_for_medical_due_change'
          and not tgisinternal
    ),
    'medical due-date cleanup trigger exists'
);

select ok(
    to_regprocedure(
        'public.generate_due_medical_reminders(timestamp with time zone)'
    ) is not null,
    'due-reminder generation function exists'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'public.generate_due_medical_reminders(timestamp with time zone)'::regprocedure
    ),
    true,
    'due-reminder function is security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'public.generate_due_medical_reminders(timestamp with time zone)'::regprocedure
    ),
    'due-reminder function has controlled search_path'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.generate_due_medical_reminders(timestamp with time zone)',
        'EXECUTE'
    ),
    false,
    'authenticated cannot generate reminders directly'
);

select is(
    has_function_privilege(
        'service_role',
        'public.generate_due_medical_reminders(timestamp with time zone)',
        'EXECUTE'
    ),
    true,
    'service role can generate reminders'
);

select is(
    (
        select count(*)::integer
        from pg_proc
        where oid in (
            'public.validate_notification_preference_time_zone()'::regprocedure,
            'public.handle_new_notification_preferences()'::regprocedure,
            'public.cleanup_notifications_for_preference_change()'::regprocedure,
            'public.cleanup_notifications_for_medical_due_change()'::regprocedure
        )
          and has_function_privilege(
              'authenticated',
              oid,
              'EXECUTE'
          )
    ),
    0,
    'authenticated cannot directly call notification trigger functions'
);

select ok(
    exists (
        select 1
        from pg_extension
        where extname = 'pg_cron'
    ),
    'pg_cron extension is enabled'
);

select is(
    (
        select count(*)::integer
        from cron.job
        where jobname =
            'fursight-generate-due-medical-reminders'
          and active
    ),
    1,
    'one active due-reminder cron job exists'
);

select ok(
    exists (
        select 1
        from cron.job
        where jobname =
            'fursight-generate-due-medical-reminders'
          and schedule = '5 * * * *'
          and command like
              '%generate_due_medical_reminders%'
    ),
    'due-reminder cron job has the expected schedule and command'
);

select is(
    (
        select count(*)::integer
        from pg_indexes
        where schemaname = 'public'
          and tablename = 'notifications'
          and indexname in (
              'notifications_user_active_created_idx',
              'notifications_user_due_idx',
              'notifications_medical_record_idx'
          )
    ),
    3,
    'three notification query indexes exist'
);

select * from finish();

rollback;
