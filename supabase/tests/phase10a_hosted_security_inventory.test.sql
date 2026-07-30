\set ON_ERROR_STOP on

begin;

set local role postgres;

select '1..47';

with checks(test_number, passed, description) as (
    select 1 as test_number,
        exists (
            select 1
            from supabase_migrations.schema_migrations
            where version = '20260723030000'
        ) as passed,
        'Phase 5A migration is applied remotely'::text as description

    union all

    select 2 as test_number,
        exists (
            select 1
            from supabase_migrations.schema_migrations
            where version = '20260723040000'
        ) as passed,
        'Phase 5B RPC migration is applied remotely'::text as description

    union all

    select 3 as test_number,
        exists (
            select 1
            from supabase_migrations.schema_migrations
            where version = '20260723040001'
        ) as passed,
        'Phase 5B write-restriction migration is applied remotely'::text as description

    union all

    select 4 as test_number,
        exists (
            select 1
            from supabase_migrations.schema_migrations
            where version = '20260723050000'
        ) as passed,
        'Phase 6 migration is applied remotely'::text as description

    union all

    select 5 as test_number,
        exists (
            select 1
            from supabase_migrations.schema_migrations
            where version = '20260723060000'
        ) as passed,
        'Phase 9 migration is applied remotely'::text as description

    union all

    select 6 as test_number,
        to_regprocedure('public.check_user_identity(text)') is null as passed,
        'anonymous identity-enumeration RPC is absent'::text as description

    union all

    select 7 as test_number,
        (
            select count(*) = 0
            from pg_class as relation
            join pg_namespace as namespace
              on namespace.oid = relation.relnamespace
            where namespace.nspname = 'public'
              and relation.relkind = 'r'
              and not relation.relrowsecurity
        ) as passed,
        'all public tables have RLS enabled'::text as description

    union all

    select 8 as test_number,
        (
            select count(*) = 0
            from pg_class as relation
            join pg_namespace as namespace
              on namespace.oid = relation.relnamespace
            where namespace.nspname = 'public'
              and relation.relkind = 'r'
              and not relation.relrowsecurity
              and (
                  has_table_privilege('anon', relation.oid, 'SELECT')
                  or has_table_privilege('anon', relation.oid, 'INSERT')
                  or has_table_privilege('anon', relation.oid, 'UPDATE')
                  or has_table_privilege('anon', relation.oid, 'DELETE')
                  or has_table_privilege('authenticated', relation.oid, 'SELECT')
                  or has_table_privilege('authenticated', relation.oid, 'INSERT')
                  or has_table_privilege('authenticated', relation.oid, 'UPDATE')
                  or has_table_privilege('authenticated', relation.oid, 'DELETE')
              )
        ) as passed,
        'no client-granted public table has RLS disabled'::text as description

    union all

    select 9 as test_number,
        not has_schema_privilege('public', 'public', 'CREATE') as passed,
        'PUBLIC cannot create objects in public'::text as description

    union all

    select 10 as test_number,
        not has_schema_privilege('anon', 'public', 'CREATE') as passed,
        'anon cannot create objects in public'::text as description

    union all

    select 11 as test_number,
        not has_schema_privilege('authenticated', 'public', 'CREATE') as passed,
        'authenticated cannot create objects in public'::text as description

    union all

    select 12 as test_number,
        not has_schema_privilege('anon', 'fursight_private', 'USAGE') as passed,
        'anon cannot use fursight_private'::text as description

    union all

    select 13 as test_number,
        has_schema_privilege('authenticated', 'fursight_private', 'USAGE') as passed,
        'authenticated can use private policy helpers'::text as description

    union all

    select 14 as test_number,
        (
            select count(*) = 0
            from pg_proc as function
            join pg_namespace as namespace
              on namespace.oid = function.pronamespace
            where namespace.nspname in ('public', 'fursight_private')
              and function.prosecdef
              and coalesce(array_to_string(function.proconfig, ','), '')
                    not like '%search_path=%'
        ) as passed,
        'all security-definer functions control search_path'::text as description

    union all

    select 15 as test_number,
        (
            select count(*) = 0
            from pg_proc as function
            join pg_namespace as namespace
              on namespace.oid = function.pronamespace
            where namespace.nspname = 'fursight_private'
              and has_function_privilege('anon', function.oid, 'EXECUTE')
        ) as passed,
        'anon cannot execute private routines'::text as description

    union all

    select 16 as test_number,
        to_regprocedure(
            'fursight_private.canonicalize_user_profile_identity()'
        ) is not null as passed,
        'profile identity trigger function exists'::text as description

    union all

    select 17 as test_number,
        exists (
            select 1
            from pg_trigger
            where tgrelid = 'public.user_profiles'::regclass
              and tgname = 'canonicalize_user_profile_identity'
              and not tgisinternal
        ) as passed,
        'profile identity trigger exists'::text as description

    union all

    select 18 as test_number,
        to_regprocedure('public.upsert_own_user_profile(text,text)')
            is not null as passed,
        'server-owned profile RPC exists'::text as description

    union all

    select 19 as test_number,
        has_function_privilege(
            'authenticated',
            'public.upsert_own_user_profile(text,text)',
            'EXECUTE'
        ) as passed,
        'authenticated can execute the profile RPC'::text as description

    union all

    select 20 as test_number,
        not has_table_privilege(
            'authenticated',
            'public.user_profiles',
            'INSERT'
        ) as passed,
        'authenticated cannot directly insert profiles'::text as description

    union all

    select 21 as test_number,
        not has_table_privilege(
            'authenticated',
            'public.user_profiles',
            'UPDATE'
        ) as passed,
        'authenticated has no broad profile update grant'::text as description

    union all

    select 22 as test_number,
        not has_column_privilege(
            'authenticated',
            'public.user_profiles',
            'email',
            'UPDATE'
        ) as passed,
        'authenticated cannot update profile email'::text as description

    union all

    select 23 as test_number,
        not has_column_privilege(
            'authenticated',
            'public.user_profiles',
            'auth_provider',
            'UPDATE'
        ) as passed,
        'authenticated cannot update profile provider'::text as description

    union all

    select 24 as test_number,
        has_column_privilege(
            'authenticated',
            'public.user_profiles',
            'display_name',
            'UPDATE'
        ) as passed,
        'authenticated can update display name'::text as description

    union all

    select 25 as test_number,
        has_column_privilege(
            'authenticated',
            'public.user_profiles',
            'avatar_url',
            'UPDATE'
        ) as passed,
        'authenticated can update avatar URL'::text as description

    union all

    select 26 as test_number,
        (
            select count(*) = 0
            from auth.users as auth_user
            left join public.user_profiles as profile
              on profile.id = auth_user.id
            where profile.id is null
              and nullif(btrim(auth_user.email), '') is not null
        ) as passed,
        'all Auth users with emails have profiles'::text as description

    union all

    select 27 as test_number,
        (
            select count(*) = 0
            from public.user_profiles as profile
            join auth.users as auth_user
              on auth_user.id = profile.id
            where profile.email is distinct from auth_user.email
        ) as passed,
        'profile emails match Auth emails'::text as description

    union all

    select 28 as test_number,
        (
            select count(*) = 0
            from public.user_profiles as profile
            where profile.auth_provider = 'EMAIL'
              and exists (
                  select 1
                  from auth.identities as identity
                  where identity.user_id = profile.id
                    and identity.provider = 'google'
              )
        ) as passed,
        'Google identities are labeled GOOGLE'::text as description

    union all

    select 29 as test_number,
        to_regprocedure(
            'fursight_private.cleanup_expired_rate_limit_counters()'
        ) is not null as passed,
        'rate-limit cleanup function exists'::text as description

    union all

    select 30 as test_number,
        to_regclass('public.ai_rate_limits_window_start_idx')
            is not null as passed,
        'AI retention index exists'::text as description

    union all

    select 31 as test_number,
        to_regclass('public.vet_search_rate_limits_window_start_idx')
            is not null as passed,
        'vet-search retention index exists'::text as description

    union all

    select 32 as test_number,
        (
            select count(*) = 1
            from cron.job
            where jobname = 'fursight-cleanup-rate-limit-counters'
              and schedule = '17 3 * * *'
              and active
        ) as passed,
        'daily rate-limit cleanup cron is active'::text as description

    union all

    select 33 as test_number,
        (
            select count(*) = 0
            from public.ai_rate_limits
            where window_start <
                date_trunc('hour', now()) - interval '7 days'
        ) as passed,
        'no expired AI rate-limit rows remain'::text as description

    union all

    select 34 as test_number,
        (
            select count(*) = 0
            from public.vet_search_rate_limits
            where window_start <
                date_trunc('hour', now()) - interval '7 days'
        ) as passed,
        'no expired vet-search rate-limit rows remain'::text as description

    union all

    select 35 as test_number,
        exists (
            select 1
            from storage.buckets
            where id = 'medical-records'
              and not public
              and file_size_limit = 10485760
        ) as passed,
        'medical-records bucket is private and limited to 10 MiB'::text as description

    union all

    select 36 as test_number,
        exists (
            select 1
            from pg_constraint
            where conrelid =
                'public.medical_record_attachments'::regclass
              and conname =
                'medical_record_attachments_extension_matches_mime_check'
        ) as passed,
        'medical extension-to-MIME constraint exists'::text as description

    union all

    select 37 as test_number,
        exists (
            select 1
            from pg_constraint
            where conrelid =
                'public.medical_record_attachments'::regclass
              and conname =
                'medical_record_attachments_original_file_name_safe_check'
        ) as passed,
        'medical original-filename constraint exists'::text as description

    union all

    select 38 as test_number,
        coalesce(
            (
                select prosrc like '%public.medical_record_attachments%'
                from pg_proc
                where oid = to_regprocedure(
                    'fursight_private.is_owned_medical_record_path(text)'
                )
            ),
            false
        ) as passed,
        'medical path helper requires attachment metadata'::text as description

    union all

    select 39 as test_number,
        (
            select count(*) = 3
            from pg_policies
            where schemaname = 'storage'
              and tablename = 'objects'
              and policyname in (
                  'medical_record_files_select_own',
                  'medical_record_files_insert_own',
                  'medical_record_files_delete_own'
              )
        ) as passed,
        'exactly three medical Storage policies exist'::text as description

    union all

    select 40 as test_number,
        (
            select count(*) = 0
            from storage.objects as object
            left join public.medical_record_attachments as attachment
              on attachment.storage_path = object.name
            where object.bucket_id = 'medical-records'
              and attachment.id is null
        ) as passed,
        'no medical Storage object lacks attachment metadata'::text as description

    union all

    select 41 as test_number,
        (
            select count(*) = 0
            from public.medical_record_attachments as attachment
            left join storage.objects as object
              on object.bucket_id = 'medical-records'
             and object.name = attachment.storage_path
            where object.id is null
        ) as passed,
        'no persistent attachment metadata lacks a Storage object'::text as description

    union all

    select 42 as test_number,
        (
            select count(*) = 3
               and count(*) filter (
                    where jobname = 'fursight-cleanup-rate-limit-counters'
                      and schedule = '17 3 * * *'
                      and active
                ) = 1
               and count(*) filter (
                    where jobname = 'fursight-dispatch-push-notifications'
                      and schedule = '*/5 * * * *'
                      and active
                ) = 1
               and count(*) filter (
                    where jobname = 'fursight-generate-due-medical-reminders'
                      and schedule = '5 * * * *'
                      and active
                ) = 1
            from cron.job
            where jobname like 'fursight-%'
        ) as passed,
        'the expected FurSight cron jobs are active'::text as description

    union all

    select 43 as test_number,
        (
            select count(*) = 0
            from pg_class as relation
            join pg_namespace as namespace
              on namespace.oid = relation.relnamespace
            where namespace.nspname = 'public'
              and relation.relkind in ('v', 'm')
        ) as passed,
        'no public views bypass table RLS'::text as description

    union all

    select 44 as test_number,
        (
            select count(*) = 0
            from pg_proc as function
            join pg_namespace as namespace
              on namespace.oid = function.pronamespace
            where namespace.nspname = 'public'
              and has_function_privilege('anon', function.oid, 'EXECUTE')
        ) as passed,
        'anon cannot execute public application routines'::text as description

    union all

    select 45 as test_number,
        coalesce(
            (
                select array_agg(function.proname::text order by function.proname)
                from pg_proc as function
                join pg_namespace as namespace
                  on namespace.oid = function.pronamespace
                where namespace.nspname = 'public'
                  and has_function_privilege(
                      'authenticated',
                      function.oid,
                      'EXECUTE'
                  )
            ),
            array[]::text[]
        ) = array[
            'register_push_device',
            'unregister_push_device',
            'upsert_own_user_profile'
        ]::text[] as passed,
        'authenticated can execute only intended public RPCs'::text as description

    union all

    select 46 as test_number,
        (
            select count(*) = 2
            from storage.buckets
            where id in ('avatars', 'pet-images')
              and public
              and file_size_limit = 2097152
        ) as passed,
        'public image buckets retain the expected 2 MiB limits'::text as description

    union all

    select 47 as test_number,
        (
            select count(*) = 0
            from pg_publication_tables
            where pubname = 'supabase_realtime'
              and schemaname = 'public'
        ) as passed,
        'no public table is unexpectedly published to Realtime'::text as description
)
select
    case when coalesce(passed, false) then 'ok ' else 'not ok ' end
    || test_number::text
    || ' - '
    || description
from checks
order by test_number;

rollback;
