begin;

create extension if not exists pgtap with schema extensions;

select plan(27);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid = 'public.user_profiles'::regclass
    ),
    true,
    'RLS remains enabled on user_profiles'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'user_profiles'
    ),
    3,
    'user_profiles has three client policies'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'user_profiles'
          and policyname = 'user_profiles_select_own'
          and cmd = 'SELECT'
          and 'authenticated' = any(roles)
          and not ('anon' = any(roles))
          and qual like '%auth.uid%'
    ),
    'profile select policy is authenticated and owner-scoped'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'user_profiles'
          and policyname = 'user_profiles_insert_own'
          and cmd = 'INSERT'
          and 'authenticated' = any(roles)
          and with_check like '%auth.uid%'
    ),
    'profile insert policy is authenticated and owner-scoped'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'user_profiles'
          and policyname = 'user_profiles_update_own'
          and cmd = 'UPDATE'
          and 'authenticated' = any(roles)
          and qual like '%auth.uid%'
          and with_check like '%auth.uid%'
    ),
    'profile update policy checks old and new row ownership'
);

select ok(
    not exists (
        select 1
        from pg_policies
        where schemaname = 'public'
          and tablename = 'user_profiles'
          and cmd = 'DELETE'
    ),
    'no authenticated profile-delete policy exists'
);

select is(
    has_table_privilege(
        'anon',
        'public.user_profiles',
        'SELECT'
    ),
    false,
    'anon has no profile select grant'
);

select is(
    has_table_privilege(
        'anon',
        'public.user_profiles',
        'INSERT'
    ),
    false,
    'anon has no profile insert grant'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.user_profiles',
        'SELECT'
    ),
    true,
    'authenticated can select profiles subject to RLS'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.user_profiles',
        'INSERT'
    ),
    true,
    'authenticated can insert profiles subject to RLS'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.user_profiles',
        'UPDATE'
    ),
    true,
    'authenticated can update profiles subject to RLS'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.user_profiles',
        'DELETE'
    ),
    false,
    'authenticated cannot directly delete profiles'
);

select is(
    has_table_privilege(
        'service_role',
        'public.user_profiles',
        'DELETE'
    ),
    true,
    'service_role retains profile deletion access'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'public.handle_google_identity_link()'::regprocedure
    ),
    true,
    'Google identity-link function remains security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'public.handle_google_identity_link()'::regprocedure
    ),
    'Google identity-link function has a controlled search_path'
);

select is(
    has_function_privilege(
        'anon',
        'public.handle_google_identity_link()',
        'EXECUTE'
    ),
    false,
    'anon cannot call the Google identity-link trigger function'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.handle_google_identity_link()',
        'EXECUTE'
    ),
    false,
    'authenticated cannot call the Google identity-link trigger function'
);

select is(
    has_function_privilege(
        'service_role',
        'public.handle_google_identity_link()',
        'EXECUTE'
    ),
    false,
    'service_role cannot directly call the Google identity-link trigger function'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.rls_auto_enable()',
        'EXECUTE'
    ),
    false,
    'authenticated cannot call the RLS event-trigger function'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.update_updated_at_column()',
        'EXECUTE'
    ),
    false,
    'authenticated cannot call the timestamp trigger function'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname in (
              'avatars_public_read',
              'avatars_insert_own',
              'avatars_update_own',
              'avatars_delete_own',
              'pet_images_public_read',
              'pet_images_insert_own',
              'pet_images_delete_own'
          )
    ),
    7,
    'seven stable Storage policies exist'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and (
              policyname like '%x0itpi%'
              or policyname in (
                  'Public can view avatars',
                  'Users can upload own avatar',
                  'Users can update own avatar',
                  'Users can delete own avatar',
                  'Users can upload their own pet images'
              )
          )
    ),
    0,
    'legacy Storage policy names are removed'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname = 'avatars_insert_own'
          and cmd = 'INSERT'
          and 'authenticated' = any(roles)
          and with_check like '%auth.uid%'
          and with_check like '%storage.filename%'
          and with_check like '%storage.foldername%'
    ),
    'avatar insert policy supports owned legacy and folder paths'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname = 'avatars_update_own'
          and cmd = 'UPDATE'
          and qual like '%auth.uid%'
          and with_check like '%auth.uid%'
    ),
    'avatar update policy checks old and new path ownership'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname = 'avatars_delete_own'
          and cmd = 'DELETE'
          and qual like '%auth.uid%'
    ),
    'avatar delete policy enforces path ownership'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname = 'pet_images_insert_own'
          and cmd = 'INSERT'
          and 'authenticated' = any(roles)
          and with_check like '%storage.foldername%'
          and with_check like '%auth.uid%'
    ),
    'pet-image insert policy enforces the user folder'
);

select ok(
    exists (
        select 1
        from pg_policies
        where schemaname = 'storage'
          and tablename = 'objects'
          and policyname = 'pet_images_delete_own'
          and cmd = 'DELETE'
          and 'authenticated' = any(roles)
          and qual like '%storage.foldername%'
          and qual like '%auth.uid%'
    ),
    'pet-image delete policy enforces the user folder'
);

select * from finish();

rollback;
