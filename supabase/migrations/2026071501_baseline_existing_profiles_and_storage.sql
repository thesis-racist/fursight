begin;

create table if not exists public.user_profiles (
    id uuid not null,
    display_name character varying(255),
    avatar_url text,
    email character varying(255) not null,
    auth_provider character varying(50) not null default 'EMAIL',
    created_at timestamp with time zone default now(),
    updated_at timestamp with time zone default now(),
    constraint user_profiles_pkey primary key (id),
    constraint user_profiles_id_fkey
        foreign key (id)
        references auth.users(id)
        on delete cascade
);

do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conrelid = 'public.user_profiles'::regclass
          and conname = 'user_profiles_pkey'
    ) then
        alter table public.user_profiles
            add constraint user_profiles_pkey primary key (id);
    end if;

    if not exists (
        select 1
        from pg_constraint
        where conrelid = 'public.user_profiles'::regclass
          and conname = 'user_profiles_id_fkey'
    ) then
        alter table public.user_profiles
            add constraint user_profiles_id_fkey
            foreign key (id)
            references auth.users(id)
            on delete cascade;
    end if;
end
$$;

create index if not exists idx_user_profiles_email
    on public.user_profiles using btree (email);

comment on table public.user_profiles is
    'Stores extended user profile information';

comment on column public.user_profiles.id is
    'References auth.users.id (UUID from Supabase Auth)';

comment on column public.user_profiles.display_name is
    'User display name shown in the app';

comment on column public.user_profiles.avatar_url is
    'URL to the user avatar image in Supabase Storage';

comment on column public.user_profiles.email is
    'User email address (denormalized for quick access)';

comment on column public.user_profiles.auth_provider is
    'Authentication provider: EMAIL or GOOGLE';

create or replace function public.update_updated_at_column()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

drop trigger if exists update_user_profiles_updated_at
    on public.user_profiles;

create trigger update_user_profiles_updated_at
before update on public.user_profiles
for each row
execute function public.update_updated_at_column();

create or replace function public.handle_google_identity_link()
returns trigger
language plpgsql
security definer
as $$
begin
    if new.provider = 'google' then
        update auth.users
        set email_confirmed_at = now()
        where id = new.user_id
          and email_confirmed_at is null;
    end if;

    return new;
end;
$$;

drop trigger if exists on_google_identity_link
    on auth.identities;

create trigger on_google_identity_link
after insert on auth.identities
for each row
execute function public.handle_google_identity_link();

create or replace function public.rls_auto_enable()
returns event_trigger
language plpgsql
security definer
set search_path = pg_catalog
as $$
declare
    cmd record;
begin
    for cmd in
        select *
        from pg_event_trigger_ddl_commands()
        where command_tag in (
            'CREATE TABLE',
            'CREATE TABLE AS',
            'SELECT INTO'
        )
          and object_type in (
              'table',
              'partitioned table'
          )
    loop
        if cmd.schema_name is not null
           and cmd.schema_name in ('public')
           and cmd.schema_name not in (
               'pg_catalog',
               'information_schema'
           )
           and cmd.schema_name not like 'pg_toast%'
           and cmd.schema_name not like 'pg_temp%'
        then
            begin
                execute format(
                    'alter table if exists %s enable row level security',
                    cmd.object_identity
                );
                raise log
                    'rls_auto_enable: enabled RLS on %',
                    cmd.object_identity;
            exception
                when others then
                    raise log
                        'rls_auto_enable: failed to enable RLS on %',
                        cmd.object_identity;
            end;
        else
            raise log
                'rls_auto_enable: skip % (either system schema or not in enforced list: %.)',
                cmd.object_identity,
                cmd.schema_name;
        end if;
    end loop;
end;
$$;

do $$
begin
    if not exists (
        select 1
        from pg_event_trigger
        where evtname = 'ensure_rls'
    ) then
        execute
            'create event trigger ensure_rls ' ||
            'on ddl_command_end ' ||
            'execute function public.rls_auto_enable()';
    end if;
end
$$;

alter table public.user_profiles
    enable row level security;

drop policy if exists "Users can view own profile"
    on public.user_profiles;

create policy "Users can view own profile"
on public.user_profiles
for select
using (auth.uid() = id);

drop policy if exists "Users can insert own profile"
    on public.user_profiles;

create policy "Users can insert own profile"
on public.user_profiles
for insert
with check (auth.uid() = id);

drop policy if exists "Users can update own profile"
    on public.user_profiles;

create policy "Users can update own profile"
on public.user_profiles
for update
using (auth.uid() = id);

drop policy if exists "Users can delete own profile"
    on public.user_profiles;

create policy "Users can delete own profile"
on public.user_profiles
for delete
using (auth.uid() = id);

grant all on table public.user_profiles
    to anon, authenticated, service_role;

grant all on function public.handle_google_identity_link()
    to anon, authenticated, service_role;

grant all on function public.rls_auto_enable()
    to anon, authenticated, service_role;

grant all on function public.update_updated_at_column()
    to anon, authenticated, service_role;

drop policy if exists "Public can view avatars"
    on storage.objects;

create policy "Public can view avatars"
on storage.objects
for select
to anon, authenticated
using (bucket_id = 'avatars');

drop policy if exists "Users can upload own avatar"
    on storage.objects;

create policy "Users can upload own avatar"
on storage.objects
for insert
to authenticated
with check (bucket_id = 'avatars');

drop policy if exists "Users can update own avatar"
    on storage.objects;

create policy "Users can update own avatar"
on storage.objects
for update
using (
    bucket_id = 'avatars'
    and auth.uid()::text = (storage.foldername(name))[1]
);

drop policy if exists "Users can delete own avatar"
    on storage.objects;

create policy "Users can delete own avatar"
on storage.objects
for delete
using (
    bucket_id = 'avatars'
    and auth.uid()::text = (storage.foldername(name))[1]
);

drop policy if exists "Users can view pet images x0itpi_0"
    on storage.objects;

create policy "Users can view pet images x0itpi_0"
on storage.objects
for select
to anon, authenticated
using (bucket_id = 'pet-images');

drop policy if exists "Users can upload their own pet images"
    on storage.objects;

create policy "Users can upload their own pet images"
on storage.objects
for insert
to authenticated
with check (
    bucket_id = 'pet-images'
    and (storage.foldername(name))[1] = auth.uid()::text
);

drop policy if exists "Users can delete their own pet images x0itpi_0"
    on storage.objects;

create policy "Users can delete their own pet images x0itpi_0"
on storage.objects
for delete
to authenticated
using (
    bucket_id = 'pet-images'
    and (storage.foldername(name))[1] = auth.uid()::text
);

commit;
