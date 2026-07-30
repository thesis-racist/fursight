begin;

create extension if not exists pgtap
with schema extensions;

select plan(15);

insert into auth.users (
    id,
    email
)
values
    (
        '91111111-1111-4111-8111-111111111111',
        'phase23-profile-a@example.test'
    ),
    (
        '92222222-2222-4222-8222-222222222222',
        'phase23-profile-b@example.test'
    );

select ok(
    to_regprocedure(
        'fursight_private.canonicalize_user_profile_identity()'
    ) is not null,
    'profile identity canonicalization function exists'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'fursight_private.canonicalize_user_profile_identity()'
            ::regprocedure
    ),
    true,
    'profile identity canonicalization is security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'fursight_private.canonicalize_user_profile_identity()'
            ::regprocedure
    ),
    'profile identity canonicalization controls search_path'
);

select is(
    has_function_privilege(
        'anon',
        'fursight_private.canonicalize_user_profile_identity()',
        'EXECUTE'
    ),
    false,
    'anon cannot call profile identity canonicalization'
);

select is(
    has_function_privilege(
        'authenticated',
        'fursight_private.canonicalize_user_profile_identity()',
        'EXECUTE'
    ),
    false,
    'authenticated cannot call profile identity canonicalization directly'
);

select is(
    has_function_privilege(
        'service_role',
        'fursight_private.canonicalize_user_profile_identity()',
        'EXECUTE'
    ),
    false,
    'service_role cannot call profile identity canonicalization directly'
);

select ok(
    exists (
        select 1
        from pg_trigger
        where tgrelid =
            'public.user_profiles'::regclass
          and tgname =
            'canonicalize_user_profile_identity'
          and not tgisinternal
    ),
    'profile identity canonicalization trigger exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.user_profiles'::regclass
          and conname =
            'user_profiles_display_name_nonblank_check'
    ),
    'display-name constraint exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.user_profiles'::regclass
          and conname =
            'user_profiles_avatar_url_length_check'
    ),
    'avatar URL constraint exists'
);

select ok(
    exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.user_profiles'::regclass
          and conname =
            'user_profiles_auth_provider_check'
    ),
    'auth-provider constraint exists'
);

-- Execute direct writes as the database owner. Phase 5B intentionally
-- removes authenticated INSERT and protected-column UPDATE privileges;
-- those restrictions are tested separately in
-- phase23_profile_write_restrictions.test.sql.
set local request.jwt.claim.sub =
    '91111111-1111-4111-8111-111111111111';

insert into public.user_profiles (
    id,
    display_name,
    avatar_url,
    email,
    auth_provider
)
values (
    '91111111-1111-4111-8111-111111111111',
    'Profile User',
    'https://example.test/avatar.jpg',
    'forged@example.test',
    'EMAIL'
);

select results_eq(
    $$
        select email
        from public.user_profiles
        where id =
            '91111111-1111-4111-8111-111111111111'
    $$,
    array[
        'phase23-profile-a@example.test'::character varying
    ],
    'profile inserts use the authoritative Auth email'
);

update public.user_profiles
set email = 'changed@example.test'
where id =
    '91111111-1111-4111-8111-111111111111';

select results_eq(
    $$
        select email
        from public.user_profiles
        where id =
            '91111111-1111-4111-8111-111111111111'
    $$,
    array[
        'phase23-profile-a@example.test'::character varying
    ],
    'profile updates preserve the authoritative Auth email'
);

select throws_ok(
    $$
        update public.user_profiles
        set auth_provider = 'SAML'
        where id =
            '91111111-1111-4111-8111-111111111111'
    $$,
    '23514',
    null,
    'invalid auth providers are rejected'
);

select throws_ok(
    $$
        update public.user_profiles
        set display_name = '   '
        where id =
            '91111111-1111-4111-8111-111111111111'
    $$,
    '23514',
    null,
    'blank display names are rejected'
);

select throws_ok(
    $$
        update public.user_profiles
        set avatar_url =
            'https://example.test/' ||
            repeat('a', 2048)
        where id =
            '91111111-1111-4111-8111-111111111111'
    $$,
    '23514',
    null,
    'avatar URLs longer than 2048 characters are rejected'
);

select * from finish();

rollback;
