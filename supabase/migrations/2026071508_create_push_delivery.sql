begin;

create extension if not exists pg_net;

do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conrelid =
            'public.notifications'::regclass
          and conname =
            'notifications_id_user_id_key'
    ) then
        alter table public.notifications
            add constraint notifications_id_user_id_key
            unique (id, user_id);
    end if;
end
$$;

create table public.push_device_registrations (
    id uuid not null default gen_random_uuid(),
    user_id uuid not null,
    installation_id uuid not null,
    fcm_token text not null,
    platform text not null default 'ANDROID',
    app_version text,
    is_active boolean not null default true,
    last_seen_at timestamp with time zone not null default now(),
    disabled_at timestamp with time zone,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    constraint push_device_registrations_pkey
        primary key (id),
    constraint push_device_registrations_id_user_id_key
        unique (id, user_id),
    constraint push_device_registrations_installation_id_key
        unique (installation_id),
    constraint push_device_registrations_fcm_token_key
        unique (fcm_token),
    constraint push_device_registrations_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint push_device_registrations_platform_check
        check (platform = 'ANDROID'),
    constraint push_device_registrations_token_check
        check (
            char_length(fcm_token) between 32 and 4096
            and fcm_token = btrim(fcm_token)
            and fcm_token !~ '[[:space:]]'
        ),
    constraint push_device_registrations_app_version_check
        check (
            app_version is null
            or (
                char_length(btrim(app_version))
                    between 1 and 50
                and app_version = btrim(app_version)
            )
        ),
    constraint push_device_registrations_active_check
        check (
            (
                is_active
                and disabled_at is null
            )
            or (
                not is_active
                and disabled_at is not null
            )
        )
);

alter table public.push_device_registrations
    enable row level security;

revoke all privileges
on table public.push_device_registrations
from public, anon, authenticated;

grant all privileges
on table public.push_device_registrations
to service_role;

create index push_device_registrations_user_active_idx
on public.push_device_registrations (
    user_id,
    is_active,
    last_seen_at desc
);

create trigger update_push_device_registrations_updated_at
before update on public.push_device_registrations
for each row
execute function public.update_updated_at_column();

create or replace function public.register_push_device(
    p_installation_id uuid,
    p_fcm_token text,
    p_app_version text default null
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user_id uuid;
    v_registration_id uuid;
    v_existing_user_id uuid;
    v_token text;
    v_app_version text;
begin
    v_user_id := auth.uid();

    if v_user_id is null then
        raise exception 'Authentication is required'
            using errcode = '42501';
    end if;

    if p_installation_id is null then
        raise exception 'Installation identifier is required'
            using errcode = '22023';
    end if;

    v_token := btrim(coalesce(p_fcm_token, ''));

    if char_length(v_token) not between 32 and 4096
       or v_token ~ '[[:space:]]'
    then
        raise exception 'Invalid FCM registration token'
            using errcode = '22023';
    end if;

    if p_app_version is null then
        v_app_version := null;
    else
        v_app_version := btrim(p_app_version);

        if char_length(v_app_version)
            not between 1 and 50
        then
            raise exception 'Invalid application version'
                using errcode = '22023';
        end if;
    end if;

    select
        id,
        user_id
    into
        v_registration_id,
        v_existing_user_id
    from public.push_device_registrations
    where installation_id = p_installation_id
    for update;

    if found
       and v_existing_user_id <> v_user_id
    then
        delete from public.push_device_registrations
        where id = v_registration_id;

        v_registration_id := null;
    end if;

    if exists (
        select 1
        from public.push_device_registrations
        where fcm_token = v_token
          and (
              v_registration_id is null
              or id <> v_registration_id
          )
    ) then
        raise exception
            'FCM token belongs to another installation'
            using errcode = '23505';
    end if;

    if v_registration_id is null then
        insert into public.push_device_registrations (
            user_id,
            installation_id,
            fcm_token,
            app_version
        )
        values (
            v_user_id,
            p_installation_id,
            v_token,
            v_app_version
        )
        returning id
        into v_registration_id;
    else
        update public.push_device_registrations
        set
            fcm_token = v_token,
            app_version = v_app_version,
            is_active = true,
            last_seen_at = now(),
            disabled_at = null
        where id = v_registration_id;
    end if;

    return v_registration_id;
end;
$$;

revoke all privileges
on function public.register_push_device(
    uuid,
    text,
    text
)
from public, anon, authenticated;

grant execute
on function public.register_push_device(
    uuid,
    text,
    text
)
to authenticated, service_role;

create or replace function public.unregister_push_device(
    p_installation_id uuid
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_user_id uuid;
    v_deleted integer;
begin
    v_user_id := auth.uid();

    if v_user_id is null then
        raise exception 'Authentication is required'
            using errcode = '42501';
    end if;

    if p_installation_id is null then
        raise exception 'Installation identifier is required'
            using errcode = '22023';
    end if;

    delete from public.push_device_registrations
    where user_id = v_user_id
      and installation_id = p_installation_id;

    get diagnostics v_deleted = row_count;
    return v_deleted = 1;
end;
$$;

revoke all privileges
on function public.unregister_push_device(uuid)
from public, anon, authenticated;

grant execute
on function public.unregister_push_device(uuid)
to authenticated, service_role;

create table public.push_notification_deliveries (
    id uuid not null default gen_random_uuid(),
    notification_id uuid not null,
    user_id uuid not null,
    device_registration_id uuid not null,
    status text not null default 'PENDING',
    attempt_count smallint not null default 0,
    next_attempt_at timestamp with time zone not null default now(),
    claimed_at timestamp with time zone,
    sent_at timestamp with time zone,
    provider_message_id text,
    last_error_code text,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    constraint push_notification_deliveries_pkey
        primary key (id),
    constraint push_notification_deliveries_notification_device_key
        unique (
            notification_id,
            device_registration_id
        ),
    constraint push_notification_deliveries_notification_owner_fkey
        foreign key (
            notification_id,
            user_id
        )
        references public.notifications (
            id,
            user_id
        )
        on delete cascade,
    constraint push_notification_deliveries_device_owner_fkey
        foreign key (
            device_registration_id,
            user_id
        )
        references public.push_device_registrations (
            id,
            user_id
        )
        on delete cascade,
    constraint push_notification_deliveries_status_check
        check (
            status in (
                'PENDING',
                'SENDING',
                'RETRY',
                'SENT',
                'FAILED',
                'CANCELLED'
            )
        ),
    constraint push_notification_deliveries_attempt_count_check
        check (
            attempt_count between 0 and 5
        ),
    constraint push_notification_deliveries_provider_message_check
        check (
            provider_message_id is null
            or char_length(provider_message_id)
                between 1 and 500
        ),
    constraint push_notification_deliveries_error_code_check
        check (
            last_error_code is null
            or char_length(last_error_code)
                between 1 and 100
        ),
    constraint push_notification_deliveries_state_check
        check (
            (
                status = 'SENT'
                and sent_at is not null
                and provider_message_id is not null
            )
            or (
                status <> 'SENT'
                and sent_at is null
            )
        )
);

alter table public.push_notification_deliveries
    enable row level security;

revoke all privileges
on table public.push_notification_deliveries
from public, anon, authenticated;

grant all privileges
on table public.push_notification_deliveries
to service_role;

create index push_notification_deliveries_claim_idx
on public.push_notification_deliveries (
    status,
    next_attempt_at,
    created_at
)
where status in ('PENDING', 'RETRY');

create index push_notification_deliveries_user_created_idx
on public.push_notification_deliveries (
    user_id,
    created_at desc
);

create index push_notification_deliveries_notification_idx
on public.push_notification_deliveries (
    notification_id,
    status
);

create trigger update_push_notification_deliveries_updated_at
before update on public.push_notification_deliveries
for each row
execute function public.update_updated_at_column();

create or replace function public.prepare_push_deliveries(
    p_now timestamp with time zone default now()
)
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_inserted integer;
begin
    if p_now is null then
        raise exception 'Preparation timestamp is required'
            using errcode = '22023';
    end if;

    update public.push_notification_deliveries as delivery
    set
        status = 'CANCELLED',
        last_error_code = 'NO_LONGER_ELIGIBLE',
        claimed_at = null,
        next_attempt_at = p_now
    where delivery.status in ('PENDING', 'RETRY')
      and not exists (
          select 1
          from public.notifications as notification
          join public.notification_preferences as preference
            on preference.user_id = notification.user_id
          join public.push_device_registrations as registration
            on registration.id =
                delivery.device_registration_id
           and registration.user_id =
                delivery.user_id
          where notification.id =
                    delivery.notification_id
            and notification.user_id =
                    delivery.user_id
            and notification.read_at is null
            and notification.dismissed_at is null
            and notification.created_at >=
                p_now - interval '24 hours'
            and preference.notifications_enabled
            and preference.reminders_enabled
            and registration.is_active
            and registration.last_seen_at >=
                p_now - interval '45 days'
      );

    insert into public.push_notification_deliveries (
        notification_id,
        user_id,
        device_registration_id,
        next_attempt_at
    )
    select
        notification.id,
        notification.user_id,
        registration.id,
        p_now
    from public.notifications as notification
    join public.notification_preferences as preference
      on preference.user_id = notification.user_id
    join public.push_device_registrations as registration
      on registration.user_id = notification.user_id
    where notification.read_at is null
      and notification.dismissed_at is null
      and notification.created_at >=
          p_now - interval '24 hours'
      and preference.notifications_enabled
      and preference.reminders_enabled
      and registration.is_active
      and registration.last_seen_at >=
          p_now - interval '45 days'
    on conflict on constraint
        push_notification_deliveries_notification_device_key
    do nothing;

    get diagnostics v_inserted = row_count;
    return v_inserted;
end;
$$;

revoke all privileges
on function public.prepare_push_deliveries(
    timestamp with time zone
)
from public, anon, authenticated;

grant execute
on function public.prepare_push_deliveries(
    timestamp with time zone
)
to service_role;

create or replace function public.claim_push_deliveries(
    p_limit integer default 20,
    p_now timestamp with time zone default now()
)
returns table (
    delivery_id uuid,
    registration_id uuid,
    fcm_token text,
    notification_id uuid,
    notification_type text,
    title text,
    message text,
    due_on date,
    delivery_attempt smallint
)
language plpgsql
security definer
set search_path = ''
as $$
begin
    if p_limit is null
       or p_limit not between 1 and 100
       or p_now is null
    then
        raise exception 'Invalid push claim request'
            using errcode = '22023';
    end if;

    perform public.prepare_push_deliveries(p_now);

    update public.push_notification_deliveries
    set
        status = case
            when attempt_count >= 5
                then 'FAILED'
            else 'RETRY'
        end,
        last_error_code = 'CLAIM_TIMEOUT',
        claimed_at = null,
        next_attempt_at = p_now
    where status = 'SENDING'
      and claimed_at <
          p_now - interval '10 minutes';

    return query
    with candidate as (
        select delivery.id
        from public.push_notification_deliveries
            as delivery
        where delivery.status in (
                'PENDING',
                'RETRY'
            )
          and delivery.next_attempt_at <= p_now
          and delivery.attempt_count < 5
        order by
            delivery.next_attempt_at,
            delivery.created_at,
            delivery.id
        limit p_limit
        for update skip locked
    ),
    claimed as (
        update public.push_notification_deliveries
            as delivery
        set
            status = 'SENDING',
            attempt_count =
                delivery.attempt_count + 1,
            claimed_at = p_now,
            last_error_code = null
        from candidate
        where delivery.id = candidate.id
        returning
            delivery.id,
            delivery.device_registration_id,
            delivery.notification_id,
            delivery.attempt_count
    )
    select
        claimed.id,
        registration.id,
        registration.fcm_token,
        notification.id,
        notification.notification_type,
        notification.title,
        notification.message,
        notification.due_on,
        claimed.attempt_count
    from claimed
    join public.push_device_registrations
        as registration
      on registration.id =
            claimed.device_registration_id
    join public.notifications as notification
      on notification.id =
            claimed.notification_id;
end;
$$;

revoke all privileges
on function public.claim_push_deliveries(
    integer,
    timestamp with time zone
)
from public, anon, authenticated;

grant execute
on function public.claim_push_deliveries(
    integer,
    timestamp with time zone
)
to service_role;

create or replace function public.complete_push_delivery(
    p_delivery_id uuid,
    p_succeeded boolean,
    p_provider_message_id text default null,
    p_error_code text default null,
    p_retryable boolean default false,
    p_disable_device boolean default false,
    p_retry_after_seconds integer default null,
    p_completed_at timestamp with time zone default now()
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_attempt_count smallint;
    v_registration_id uuid;
    v_provider_message_id text;
    v_error_code text;
    v_retry_seconds integer;
begin
    if p_delivery_id is null
       or p_succeeded is null
       or p_completed_at is null
       or (
           p_retry_after_seconds is not null
           and p_retry_after_seconds
                not between 1 and 3600
       )
    then
        raise exception 'Invalid push completion request'
            using errcode = '22023';
    end if;

    select
        attempt_count,
        device_registration_id
    into
        v_attempt_count,
        v_registration_id
    from public.push_notification_deliveries
    where id = p_delivery_id
      and status = 'SENDING'
    for update;

    if not found then
        return false;
    end if;

    if p_succeeded then
        v_provider_message_id :=
            btrim(
                coalesce(
                    p_provider_message_id,
                    ''
                )
            );

        if char_length(v_provider_message_id)
            not between 1 and 500
        then
            raise exception
                'Provider message identifier is required'
                using errcode = '22023';
        end if;

        update public.push_notification_deliveries
        set
            status = 'SENT',
            sent_at = p_completed_at,
            provider_message_id =
                v_provider_message_id,
            last_error_code = null,
            claimed_at = null,
            next_attempt_at = p_completed_at
        where id = p_delivery_id;

        return true;
    end if;

    v_error_code :=
        left(
            btrim(
                coalesce(
                    p_error_code,
                    ''
                )
            ),
            100
        );

    if v_error_code = '' then
        raise exception 'Push error code is required'
            using errcode = '22023';
    end if;

    if p_disable_device then
        update public.push_device_registrations
        set
            is_active = false,
            disabled_at = p_completed_at
        where id = v_registration_id;
    end if;

    if p_retryable
       and not p_disable_device
       and v_attempt_count < 5
    then
        v_retry_seconds := coalesce(
            p_retry_after_seconds,
            case v_attempt_count
                when 1 then 60
                when 2 then 120
                when 3 then 300
                when 4 then 900
                else 3600
            end
        );

        update public.push_notification_deliveries
        set
            status = 'RETRY',
            last_error_code = v_error_code,
            claimed_at = null,
            next_attempt_at =
                p_completed_at
                + make_interval(
                    secs => v_retry_seconds
                )
        where id = p_delivery_id;
    else
        update public.push_notification_deliveries
        set
            status = 'FAILED',
            last_error_code = v_error_code,
            claimed_at = null,
            next_attempt_at = p_completed_at
        where id = p_delivery_id;
    end if;

    return true;
end;
$$;

revoke all privileges
on function public.complete_push_delivery(
    uuid,
    boolean,
    text,
    text,
    boolean,
    boolean,
    integer,
    timestamp with time zone
)
from public, anon, authenticated;

grant execute
on function public.complete_push_delivery(
    uuid,
    boolean,
    text,
    text,
    boolean,
    boolean,
    integer,
    timestamp with time zone
)
to service_role;

create or replace function public.invoke_push_dispatch()
returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_project_url text;
    v_dispatch_secret text;
begin
    if to_regclass(
        'vault.decrypted_secrets'
    ) is null then
        return null;
    end if;

    execute
        'select decrypted_secret
         from vault.decrypted_secrets
         where name = $1
         order by updated_at desc
         limit 1'
    into v_project_url
    using 'fursight_project_url';

    execute
        'select decrypted_secret
         from vault.decrypted_secrets
         where name = $1
         order by updated_at desc
         limit 1'
    into v_dispatch_secret
    using 'fursight_push_dispatch_secret';

    if nullif(btrim(v_project_url), '') is null
       or nullif(btrim(v_dispatch_secret), '') is null
    then
        return null;
    end if;

    return net.http_post(
        url =>
            rtrim(v_project_url, '/')
            || '/functions/v1/'
            || 'dispatch-push-notifications',
        headers => jsonb_build_object(
            'Content-Type',
            'application/json',
            'x-fursight-dispatch-secret',
            v_dispatch_secret
        ),
        body => jsonb_build_object(
            'requestedAt',
            now()
        )
    );
end;
$$;

revoke all privileges
on function public.invoke_push_dispatch()
from public, anon, authenticated;

grant execute
on function public.invoke_push_dispatch()
to service_role;

select cron.schedule(
    'fursight-dispatch-push-notifications',
    '*/5 * * * *',
    'select public.invoke_push_dispatch();'
);

comment on table public.push_device_registrations is
    'Confidential FCM registration tokens managed through authenticated RPCs.';

comment on table public.push_notification_deliveries is
    'Server-controlled, deduplicated FCM delivery state for durable notifications.';

comment on function public.register_push_device(
    uuid,
    text,
    text
) is
    'Registers or refreshes the authenticated user Android installation.';

comment on function public.claim_push_deliveries(
    integer,
    timestamp with time zone
) is
    'Atomically claims eligible push deliveries for the trusted dispatcher.';

commit;
