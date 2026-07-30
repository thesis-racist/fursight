begin;

create or replace function public.upsert_own_user_profile(
    p_display_name text default null,
    p_avatar_url text default null
)
returns public.user_profiles
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user_id uuid := auth.uid();
    v_email text;
    v_provider character varying(50);
    v_profile public.user_profiles%rowtype;
begin
    if v_user_id is null then
        raise exception
            'Authentication is required'
            using errcode = '42501';
    end if;

    select auth_user.email
    into v_email
    from auth.users as auth_user
    where auth_user.id = v_user_id;

    if nullif(btrim(v_email), '') is null then
        raise exception
            'Authenticated user email is unavailable'
            using errcode = '23514';
    end if;

    select case
        when exists (
            select 1
            from auth.identities as identity
            where identity.user_id = v_user_id
              and identity.provider = 'google'
        ) then 'GOOGLE'
        else 'EMAIL'
    end::character varying(50)
    into v_provider;

    insert into public.user_profiles (
        id,
        display_name,
        avatar_url,
        email,
        auth_provider
    )
    values (
        v_user_id,
        p_display_name,
        p_avatar_url,
        v_email,
        v_provider
    )
    on conflict (id)
    do update set
        display_name = excluded.display_name,
        avatar_url = excluded.avatar_url,
        email = v_email,
        auth_provider = v_provider
    returning *
    into v_profile;

    return v_profile;
end;
$$;

revoke all privileges
on function public.upsert_own_user_profile(text, text)
from public, anon, authenticated, service_role;

grant execute
on function public.upsert_own_user_profile(text, text)
to authenticated;

update public.user_profiles as profile
set
    email = auth_user.email,
    auth_provider = case
        when exists (
            select 1
            from auth.identities as identity
            where identity.user_id = profile.id
              and identity.provider = 'google'
        ) then 'GOOGLE'
        else 'EMAIL'
    end
from auth.users as auth_user
where auth_user.id = profile.id
  and nullif(btrim(auth_user.email), '') is not null
  and (
      profile.email is distinct from auth_user.email
      or profile.auth_provider is distinct from case
          when exists (
              select 1
              from auth.identities as identity
              where identity.user_id = profile.id
                and identity.provider = 'google'
          ) then 'GOOGLE'
          else 'EMAIL'
      end
  );

insert into public.user_profiles (
    id,
    display_name,
    avatar_url,
    email,
    auth_provider
)
select
    auth_user.id,
    case
        when exists (
            select 1
            from auth.identities as identity
            where identity.user_id = auth_user.id
              and identity.provider = 'google'
        ) then coalesce(
            nullif(btrim(auth_user.raw_user_meta_data ->> 'full_name'), ''),
            nullif(btrim(auth_user.raw_user_meta_data ->> 'name'), ''),
            nullif(btrim(auth_user.raw_user_meta_data ->> 'user_name'), '')
        )
        else null
    end,
    case
        when exists (
            select 1
            from auth.identities as identity
            where identity.user_id = auth_user.id
              and identity.provider = 'google'
        ) then coalesce(
            nullif(btrim(auth_user.raw_user_meta_data ->> 'avatar_url'), ''),
            nullif(btrim(auth_user.raw_user_meta_data ->> 'picture'), '')
        )
        else null
    end,
    auth_user.email,
    case
        when exists (
            select 1
            from auth.identities as identity
            where identity.user_id = auth_user.id
              and identity.provider = 'google'
        ) then 'GOOGLE'
        else 'EMAIL'
    end
from auth.users as auth_user
where nullif(btrim(auth_user.email), '') is not null
on conflict (id) do nothing;

comment on function public.upsert_own_user_profile(text, text)
is
    'Creates or refreshes the authenticated user profile while deriving identity fields from Supabase Auth.';

notify pgrst, 'reload schema';

commit;
