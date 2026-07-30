begin;

do $$
begin
    if exists (
        select 1
        from public.user_profiles
        where display_name is not null
          and char_length(btrim(display_name)) = 0
    ) then
        raise exception
            'Cannot protect profile identities while blank display names exist'
            using errcode = '23514';
    end if;

    if exists (
        select 1
        from public.user_profiles
        where avatar_url is not null
          and char_length(avatar_url) > 2048
    ) then
        raise exception
            'Cannot protect profile identities while oversized avatar URLs exist'
            using errcode = '23514';
    end if;

    if exists (
        select 1
        from public.user_profiles
        where auth_provider not in (
            'EMAIL',
            'GOOGLE'
        )
    ) then
        raise exception
            'Cannot protect profile identities while invalid auth providers exist'
            using errcode = '23514';
    end if;

    if exists (
        select 1
        from public.user_profiles as profile
        join auth.users as auth_user
          on auth_user.id = profile.id
        where nullif(
            btrim(auth_user.email),
            ''
        ) is null
    ) then
        raise exception
            'Cannot protect profile identities while an Auth email is unavailable'
            using errcode = '23514';
    end if;
end;
$$;

create or replace function
fursight_private.canonicalize_user_profile_identity()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_email text;
begin
    select auth_user.email
    into v_email
    from auth.users as auth_user
    where auth_user.id = new.id;

    if nullif(btrim(v_email), '') is null then
        raise exception
            'Authenticated user email is unavailable'
            using errcode = '23514';
    end if;

    new.email := v_email;

    return new;
end;
$$;

revoke all privileges
on function
fursight_private.canonicalize_user_profile_identity()
from public, anon, authenticated, service_role;

drop trigger if exists
canonicalize_user_profile_identity
on public.user_profiles;

create trigger
canonicalize_user_profile_identity
before insert or update
on public.user_profiles
for each row
execute function
fursight_private.canonicalize_user_profile_identity();

update public.user_profiles as profile
set email = auth_user.email
from auth.users as auth_user
where auth_user.id = profile.id
  and profile.email is distinct from auth_user.email;

alter table public.user_profiles
drop constraint if exists
user_profiles_display_name_nonblank_check;

alter table public.user_profiles
add constraint
user_profiles_display_name_nonblank_check
check (
    display_name is null
    or char_length(btrim(display_name)) > 0
);

alter table public.user_profiles
drop constraint if exists
user_profiles_avatar_url_length_check;

alter table public.user_profiles
add constraint
user_profiles_avatar_url_length_check
check (
    avatar_url is null
    or char_length(avatar_url) <= 2048
);

alter table public.user_profiles
drop constraint if exists
user_profiles_auth_provider_check;

alter table public.user_profiles
add constraint
user_profiles_auth_provider_check
check (
    auth_provider in (
        'EMAIL',
        'GOOGLE'
    )
);

comment on function
fursight_private.canonicalize_user_profile_identity()
is
    'Copies the authoritative Supabase Auth email into user_profiles before inserts and updates.';

comment on constraint
user_profiles_display_name_nonblank_check
on public.user_profiles
is
    'Rejects display names containing only whitespace.';

comment on constraint
user_profiles_avatar_url_length_check
on public.user_profiles
is
    'Limits persisted avatar URLs to 2048 characters.';

comment on constraint
user_profiles_auth_provider_check
on public.user_profiles
is
    'Restricts the denormalized provider label to EMAIL or GOOGLE. This field is not an authorization source.';

commit;
