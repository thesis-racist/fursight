-- Phase 10A: read-only hosted Supabase security inventory.
-- Run in the linked project's Supabase SQL Editor.
-- The result contains object names, policies, grants, and aggregate counts only.

with public_tables as (
    select
        relation.oid,
        namespace.nspname as schema_name,
        relation.relname as table_name,
        relation.relrowsecurity as rls_enabled,
        relation.relforcerowsecurity as force_rls,
        has_table_privilege(
            'anon', relation.oid, 'SELECT'
        ) as anon_select,
        has_table_privilege(
            'anon', relation.oid, 'INSERT'
        ) as anon_insert,
        has_table_privilege(
            'anon', relation.oid, 'UPDATE'
        ) as anon_update,
        has_table_privilege(
            'anon', relation.oid, 'DELETE'
        ) as anon_delete,
        has_table_privilege(
            'authenticated', relation.oid, 'SELECT'
        ) as authenticated_select,
        has_table_privilege(
            'authenticated', relation.oid, 'INSERT'
        ) as authenticated_insert,
        has_table_privilege(
            'authenticated', relation.oid, 'UPDATE'
        ) as authenticated_update,
        has_table_privilege(
            'authenticated', relation.oid, 'DELETE'
        ) as authenticated_delete,
        (
            select count(*)
            from pg_policy as policy
            where policy.polrelid = relation.oid
        ) as policy_count
    from pg_class as relation
    join pg_namespace as namespace
      on namespace.oid = relation.relnamespace
    where namespace.nspname = 'public'
      and relation.relkind = 'r'
),
routines as (
    select
        namespace.nspname as schema_name,
        function.proname,
        pg_get_function_identity_arguments(
            function.oid
        ) as identity_arguments,
        pg_get_userbyid(function.proowner) as owner,
        function.prosecdef as security_definer,
        coalesce(
            array_to_string(function.proconfig, ','),
            ''
        ) as configuration,
        has_function_privilege(
            'anon', function.oid, 'EXECUTE'
        ) as anon_execute,
        has_function_privilege(
            'authenticated', function.oid, 'EXECUTE'
        ) as authenticated_execute,
        has_function_privilege(
            'service_role', function.oid, 'EXECUTE'
        ) as service_role_execute
    from pg_proc as function
    join pg_namespace as namespace
      on namespace.oid = function.pronamespace
    where namespace.nspname in (
        'public',
        'fursight_private'
    )
),
policies as (
    select
        schemaname,
        tablename,
        policyname,
        cmd,
        roles,
        qual,
        with_check
    from pg_policies
    where schemaname in ('public', 'storage')
),
migrations as (
    select version, name
    from supabase_migrations.schema_migrations
    order by version
),
cron_jobs as (
    select jobname, schedule, active, command
    from cron.job
    where jobname like 'fursight-%'
    order by jobname
),
buckets as (
    select id, public, file_size_limit, allowed_mime_types
    from storage.buckets
    order by id
)
select jsonb_pretty(
    jsonb_build_object(
        'generated_at', now(),
        'migrations', (
            select coalesce(
                jsonb_agg(to_jsonb(migrations)),
                '[]'::jsonb
            )
            from migrations
        ),
        'tables', (
            select coalesce(
                jsonb_agg(
                    to_jsonb(public_tables)
                    order by table_name
                ),
                '[]'::jsonb
            )
            from public_tables
        ),
        'tables_with_rls_disabled', (
            select coalesce(
                jsonb_agg(table_name order by table_name),
                '[]'::jsonb
            )
            from public_tables
            where not rls_enabled
        ),
        'policies', (
            select coalesce(
                jsonb_agg(
                    to_jsonb(policies)
                    order by schemaname, tablename, policyname
                ),
                '[]'::jsonb
            )
            from policies
        ),
        'routines', (
            select coalesce(
                jsonb_agg(
                    to_jsonb(routines)
                    order by schema_name,
                        proname,
                        identity_arguments
                ),
                '[]'::jsonb
            )
            from routines
        ),
        'security_definers_without_search_path', (
            select coalesce(
                jsonb_agg(
                    jsonb_build_object(
                        'schema', schema_name,
                        'name', proname,
                        'arguments', identity_arguments
                    )
                ),
                '[]'::jsonb
            )
            from routines
            where security_definer
              and configuration not like '%search_path=%'
        ),
        'buckets', (
            select coalesce(
                jsonb_agg(to_jsonb(buckets)),
                '[]'::jsonb
            )
            from buckets
        ),
        'cron_jobs', (
            select coalesce(
                jsonb_agg(to_jsonb(cron_jobs)),
                '[]'::jsonb
            )
            from cron_jobs
        ),
        'schema_privileges', jsonb_build_object(
            'public_create_public',
                has_schema_privilege(
                    'public', 'public', 'CREATE'
                ),
            'anon_create_public',
                has_schema_privilege(
                    'anon', 'public', 'CREATE'
                ),
            'authenticated_create_public',
                has_schema_privilege(
                    'authenticated', 'public', 'CREATE'
                ),
            'anon_use_private',
                has_schema_privilege(
                    'anon', 'fursight_private', 'USAGE'
                ),
            'authenticated_use_private',
                has_schema_privilege(
                    'authenticated',
                    'fursight_private',
                    'USAGE'
                )
        ),
        'profile_integrity', jsonb_build_object(
            'auth_users', (
                select count(*) from auth.users
            ),
            'profiles', (
                select count(*) from public.user_profiles
            ),
            'users_without_profiles', (
                select count(*)
                from auth.users as auth_user
                left join public.user_profiles as profile
                  on profile.id = auth_user.id
                where profile.id is null
                  and nullif(
                      btrim(auth_user.email),
                      ''
                  ) is not null
            ),
            'email_mismatches', (
                select count(*)
                from public.user_profiles as profile
                join auth.users as auth_user
                  on auth_user.id = profile.id
                where profile.email is distinct from
                    auth_user.email
            ),
            'google_profiles_marked_email', (
                select count(*)
                from public.user_profiles as profile
                where profile.auth_provider = 'EMAIL'
                  and exists (
                      select 1
                      from auth.identities as identity
                      where identity.user_id = profile.id
                        and identity.provider = 'google'
                  )
            )
        ),
        'medical_storage_integrity', jsonb_build_object(
            'objects_without_metadata', (
                select count(*)
                from storage.objects as object
                left join public.medical_record_attachments
                    as attachment
                  on attachment.storage_path = object.name
                where object.bucket_id = 'medical-records'
                  and attachment.id is null
            ),
            'metadata_without_objects', (
                select count(*)
                from public.medical_record_attachments
                    as attachment
                left join storage.objects as object
                  on object.bucket_id = 'medical-records'
                 and object.name = attachment.storage_path
                where object.id is null
            )
        ),
        'expired_rate_limit_rows', jsonb_build_object(
            'ai', (
                select count(*)
                from public.ai_rate_limits
                where window_start <
                    date_trunc('hour', now()) -
                    interval '7 days'
            ),
            'vet', (
                select count(*)
                from public.vet_search_rate_limits
                where window_start <
                    date_trunc('hour', now()) -
                    interval '7 days'
            )
        )
    )
) as phase10a_hosted_security_inventory;
