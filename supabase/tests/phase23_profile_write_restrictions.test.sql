begin;

create extension if not exists pgtap
with schema extensions;

select plan(26);

delete from public.user_profiles
where id in (
    '93333333-3333-4333-8333-333333333333',
    '94444444-4444-4444-8444-444444444444'
);

delete from auth.identities
where user_id in (
    '93333333-3333-4333-8333-333333333333',
    '94444444-4444-4444-8444-444444444444'
)
   or provider_id = 'phase23-google-provider-id';

delete from auth.users
where id in (
    '93333333-3333-4333-8333-333333333333',
    '94444444-4444-4444-8444-444444444444'
)
   or email in (
       'phase23-profile-email@example.test',
       'phase23-profile-google@example.test'
   );

insert into auth.users (
    id,
    email
)
values
    (
        '93333333-3333-4333-8333-333333333333',
        'phase23-profile-email@example.test'
    ),
    (
        '94444444-4444-4444-8444-444444444444',
        'phase23-profile-google@example.test'
    );

insert into auth.identities (
    user_id,
    provider_id,
    provider,
    identity_data
)
values (
    '94444444-4444-4444-8444-444444444444',
    'phase23-google-provider-id',
    'google',
    '{"sub":"phase23-google-provider-id","email":"phase23-profile-google@example.test","email_verified":true}'::jsonb
);

select ok(
    to_regprocedure(
        'public.upsert_own_user_profile(text,text)'
    ) is not null,
    'profile upsert RPC exists'
);

select is(
    (
        select prosecdef
        from pg_proc
        where oid =
            'public.upsert_own_user_profile(text,text)'
            ::regprocedure
    ),
    true,
    'profile upsert RPC is security definer'
);

select ok(
    (
        select coalesce(
            array_to_string(proconfig, ','),
            ''
        ) like '%search_path=%'
        from pg_proc
        where oid =
            'public.upsert_own_user_profile(text,text)'
            ::regprocedure
    ),
    'profile upsert RPC controls search_path'
);

select is(
    has_function_privilege(
        'anon',
        'public.upsert_own_user_profile(text,text)',
        'EXECUTE'
    ),
    false,
    'anon cannot execute the profile upsert RPC'
);

select is(
    has_function_privilege(
        'authenticated',
        'public.upsert_own_user_profile(text,text)',
        'EXECUTE'
    ),
    true,
    'authenticated can execute the profile upsert RPC'
);

select is(
    has_function_privilege(
        'service_role',
        'public.upsert_own_user_profile(text,text)',
        'EXECUTE'
    ),
    false,
    'service role has no direct profile RPC grant'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.user_profiles',
        'INSERT'
    ),
    false,
    'authenticated cannot directly insert profiles'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.user_profiles',
        'UPDATE'
    ),
    false,
    'authenticated has no table-wide profile update grant'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.user_profiles',
        'display_name',
        'UPDATE'
    ),
    true,
    'authenticated can update display names'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.user_profiles',
        'avatar_url',
        'UPDATE'
    ),
    true,
    'authenticated can update avatar URLs'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.user_profiles',
        'id',
        'UPDATE'
    ),
    false,
    'authenticated cannot update profile IDs'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.user_profiles',
        'email',
        'UPDATE'
    ),
    false,
    'authenticated cannot update profile emails'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.user_profiles',
        'auth_provider',
        'UPDATE'
    ),
    false,
    'authenticated cannot update provider labels'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.user_profiles',
        'created_at',
        'UPDATE'
    ),
    false,
    'authenticated cannot update profile creation timestamps'
);

select is(
    has_column_privilege(
        'authenticated',
        'public.user_profiles',
        'updated_at',
        'UPDATE'
    ),
    false,
    'authenticated cannot update profile update timestamps'
);

set local role authenticated;
set local request.jwt.claim.sub =
    '93333333-3333-4333-8333-333333333333';

select lives_ok(
    $$
        select public.upsert_own_user_profile(
            'Email Profile',
            'https://example.test/email-avatar.jpg'
        )
    $$,
    'email user can create an owned profile through the RPC'
);

select results_eq(
    $$
        select auth_provider
        from public.user_profiles
        where id =
            '93333333-3333-4333-8333-333333333333'
    $$,
    array['EMAIL'::character varying],
    'email identity is stored as EMAIL'
);

select results_eq(
    $$
        select email
        from public.user_profiles
        where id =
            '93333333-3333-4333-8333-333333333333'
    $$,
    array[
        'phase23-profile-email@example.test'::character varying
    ],
    'profile RPC stores the authoritative Auth email'
);

select results_eq(
    $$
        select display_name
        from public.user_profiles
        where id =
            '93333333-3333-4333-8333-333333333333'
    $$,
    array['Email Profile'::character varying],
    'profile RPC stores the requested display name'
);

select lives_ok(
    $$
        update public.user_profiles
        set display_name = 'Direct Editable Name'
        where id =
            '93333333-3333-4333-8333-333333333333'
    $$,
    'authenticated can directly update an editable profile field'
);

select throws_ok(
    $$
        update public.user_profiles
        set email = 'forged@example.test'
        where id =
            '93333333-3333-4333-8333-333333333333'
    $$,
    '42501',
    null,
    'authenticated cannot directly update profile email'
);

select throws_ok(
    $$
        update public.user_profiles
        set auth_provider = 'GOOGLE'
        where id =
            '93333333-3333-4333-8333-333333333333'
    $$,
    '42501',
    null,
    'authenticated cannot directly update provider labels'
);

select throws_ok(
    $$
        insert into public.user_profiles (
            id,
            display_name,
            email,
            auth_provider
        )
        values (
            '93333333-3333-4333-8333-333333333333',
            'Direct Insert',
            'phase23-profile-email@example.test',
            'EMAIL'
        )
    $$,
    '42501',
    null,
    'authenticated cannot directly insert a profile'
);

set local request.jwt.claim.sub =
    '94444444-4444-4444-8444-444444444444';

select lives_ok(
    $$
        select public.upsert_own_user_profile(
            'Google Profile',
            null
        )
    $$,
    'Google user can create an owned profile through the RPC'
);

select results_eq(
    $$
        select auth_provider
        from public.user_profiles
        where id =
            '94444444-4444-4444-8444-444444444444'
    $$,
    array['GOOGLE'::character varying],
    'Google identity is stored as GOOGLE'
);

select lives_ok(
    $$
        select public.upsert_own_user_profile(
            'Google Profile Updated',
            'https://example.test/google-avatar.jpg'
        )
    $$,
    'profile RPC can refresh an existing owned profile'
);

reset role;

select * from finish();

rollback;
