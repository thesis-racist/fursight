begin;

create extension if not exists pgtap with schema extensions;

select plan(17);

select ok(
    to_regclass('public.user_profiles') is not null,
    'public.user_profiles exists'
);

select is(
    (
        select count(*)::integer
        from information_schema.columns
        where table_schema = 'public'
          and table_name = 'user_profiles'
    ),
    7,
    'user_profiles has seven expected columns'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.user_profiles'::regclass
          and conname = 'user_profiles_pkey'
          and contype = 'p'
    ),
    'user_profiles primary key exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid = 'public.user_profiles'::regclass
          and conname = 'user_profiles_id_fkey'
          and contype = 'f'
    ),
    'user_profiles auth.users foreign key exists'
);

select ok(
    to_regclass('public.idx_user_profiles_email') is not null,
    'user_profiles email index exists'
);

select is(
    (
        select relrowsecurity
        from pg_class
        where oid = 'public.user_profiles'::regclass
    ),
    true,
    'RLS is enabled on user_profiles'
);

select is(
    (
        select count(*)::integer
        from pg_policies
        where schemaname = 'public'
          and tablename = 'user_profiles'
    ),
    2,
    'user_profiles has select and update client policies after RPC hardening'
);

select ok(
    to_regprocedure('public.handle_google_identity_link()') is not null,
    'Google identity-link trigger function exists'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid = 'auth.identities'::regclass
          and tgname = 'on_google_identity_link'
          and not tgisinternal
    ),
    'Google identity-link trigger exists'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid = 'public.user_profiles'::regclass
          and tgname = 'update_user_profiles_updated_at'
          and not tgisinternal
    ),
    'user_profiles updated_at trigger exists'
);

select ok(
    to_regprocedure('public.rls_auto_enable()') is not null,
    'RLS auto-enable event-trigger function exists'
);

select ok(
    exists (
        select 1
        from pg_event_trigger
        where evtname = 'ensure_rls'
    ),
    'ensure_rls event trigger exists'
);

select ok(
    exists (
        select 1
        from storage.buckets
        where id = 'avatars'
          and public
          and file_size_limit = 2097152
          and allowed_mime_types @> array[
              'image/png',
              'image/jpeg',
              'image/jpg',
              'image/webp'
          ]::text[]
    ),
    'avatars bucket matches hosted configuration'
);

select ok(
    exists (
        select 1
        from storage.buckets
        where id = 'pet-images'
          and public
          and file_size_limit = 2097152
          and allowed_mime_types @> array[
              'image/png',
              'image/jpeg',
              'image/jpg',
              'image/webp'
          ]::text[]
    ),
    'pet-images bucket matches hosted configuration'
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
    'all seven hardened Storage policies exist'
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
    'avatar upload policy enforces owned flat or folder paths'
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
    'pet-image upload policy enforces the user folder'
);

select * from finish();

rollback;
