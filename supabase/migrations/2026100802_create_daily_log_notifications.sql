begin;

-- ============================================================================
-- 2026100802_create_daily_log_notifications.sql
-- ─────────────────────────────────────────────────────────────────────────────
-- DAILY_LOG quick-log reminders (morning 08:00 / evening 20:00).
--
-- Extends the existing in-app push pipeline -- health_logs -> generate ->
-- prepare -> claim -> dispatch -> client -- with a per-pet, per-day
-- notification type. No new Edge Function is required.
--
-- Contract:
--   - one notifications row per pet per local day, per slot
--     (lead_days 0 = morning, 1 = evening)
--   - generated when the pet is missing at least one of APPETITE / STOOL /
--     ENERGY on its local day
--   - copy only the pet name and the missing types; never copy log content,
--     notes, or categories (privacy copy rule)
--   - fixed slots are honoured by prepare_push_deliveries through
--     next_push_attempt(...) (08:00 morning / 20:00 evening)
--   - recurring scheduling rides the same 5-minute cron bucket as the
--     MEDICAL_DUE reminders
--
-- Scoping: every new function is SECURITY DEFINER with set search_path = '',
-- matching the pipeline. Existing notification_preferences/medical_records
-- triggers keep their existing scoping.

-- 1. notifications schema -------------------------------------------------------------
--    - medical_record_id becomes nullable (DAILY_LOG rows carry no record)
--    - notification_type accepts DAILY_LOG alongside MEDICAL_DUE
--    - new unique key dedupes (user, pet, type, due_on, lead_days) so two
--      slots of the same pet on the same day never duplicate
alter table public.notifications
    alter column medical_record_id drop not null;

alter table public.notifications
    drop constraint notifications_type_check;

alter table public.notifications
    add constraint notifications_type_check
    check (notification_type in ('MEDICAL_DUE', 'DAILY_LOG'));

alter table public.notifications
    add constraint notifications_daily_log_key
    unique (user_id, pet_id, notification_type, due_on, lead_days);

create or replace function public.daily_log_copy(
    p_pet_name text,
    p_pet_id uuid,
    p_user_id uuid,
    p_reference_date date,
    p_lead_days smallint
)
returns table (title text, message text)
language sql
set search_path = ''
as $$
    select
        case p_lead_days
            when 0 then 'Morning daily log reminder'
            when 1 then 'Evening daily log reminder'
            else 'Daily log reminder'
        end,
        coalesce(
            p_pet_name || ': ' ||
            coalesce(
                (
                    select string_agg(required_type, ' and ' order by required_type)
                    from (
                        values ('appetite'), ('stool'), ('energy')
                    ) required(required_type)
                    where not exists (
                        select 1
                        from public.health_logs as hl
                        where hl.user_id = p_user_id
                          and hl.pet_id = p_pet_id
                          and hl.logged_on = p_reference_date
                          and upper(hl.log_type) = upper(required.required_type)
                    )
                ),
                'none'
            ) || ' are not logged today.',
            'No quick logs are due.'
        )
$$;

revoke all privileges
on function public.daily_log_copy(text, uuid, uuid, date, smallint)
from public, anon, authenticated;

grant execute
	on function public.daily_log_copy(text, uuid, uuid, date, smallint)
	to service_role;


-- 4. generator --------------------------------------------------------------------------
-- Creates one notification per pet per slot for every pet missing at least one of
-- appetite, stool or energy on its LOCAL day (computed per user time zone).
-- lead_days encodes the slot, not a lead period:
--   0 = morning slot (08:00)
--   1 = evening slot (20:00)
create or replace function public.generate_daily_log_reminders(
    p_run_at timestamp with time zone default now()
)
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_inserted integer;
begin
    if p_run_at is null then
        raise exception 'Run timestamp is required'
            using errcode = '22023';
    end if;

    insert into public.notifications (
        user_id, pet_id, medical_record_id, notification_type, title, message, due_on, lead_days
    )
    select
        preference.user_id,
        pet.id,
        null,
        'DAILY_LOG',
        copy.title,
        copy.message,
        (p_run_at at time zone preference.time_zone)::date,
        slot.lead_days
    from public.pets as pet
    join public.notification_preferences as preference
      on preference.user_id = pet.user_id
    cross join lateral (
        values (0::smallint), (1::smallint)
    ) as slot(lead_days)
    cross join lateral (
        select t.title, t.message
        from public.daily_log_copy(
            pet.name,
            pet.id,
            preference.user_id,
            (p_run_at at time zone preference.time_zone)::date,
            slot.lead_days
        ) as t
    ) as copy
    where preference.notifications_enabled
      and preference.reminders_enabled
      and not exists (
          select 1
          from public.health_logs hl
          where hl.user_id = pet.user_id
            and hl.pet_id = pet.id
            and hl.logged_on = (p_run_at at time zone preference.time_zone)::date
            and hl.log_type in ('APPETITE', 'STOOL', 'ENERGY')
          group by hl.user_id, hl.pet_id, hl.logged_on
          having count(distinct hl.log_type) = 3
      )
      and exists (
          select 1
          from (
              values ('APPETITE'), ('STOOL'), ('ENERGY')
          ) as required(log_type)
          where not exists (
              select 1
              from public.health_logs hl
              where hl.user_id = pet.user_id
                and hl.pet_id = pet.id
                and hl.logged_on = (p_run_at at time zone preference.time_zone)::date
                and hl.log_type = required.log_type
          )
      )
    on conflict on constraint
        notifications_daily_log_key
    do nothing;

    get diagnostics v_inserted = row_count;
    return v_inserted;
end;
$$;

revoke all privileges
on function public.generate_daily_log_reminders(timestamp with time zone)
from public, anon, authenticated;

grant execute
on function public.generate_daily_log_reminders(timestamp with time zone)
to service_role;

-- 5. daily-log-aware delivery pipeline --------------------------------------------------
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
    set status = 'CANCELLED',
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
            on registration.id = delivery.device_registration_id
           and registration.user_id = delivery.user_id
          where notification.id = delivery.notification_id
            and notification.user_id = delivery.user_id
            and notification.read_at is null
            and notification.dismissed_at is null
            and notification.created_at >= p_now - interval '24 hours'
            and notification.due_on <=
                (p_now at time zone preference.time_zone)::date
            and preference.notifications_enabled
            and preference.reminders_enabled
            and registration.is_active
            and registration.last_seen_at >= p_now - interval '45 days'
            and not (
                notification.notification_type = 'DAILY_LOG'
                and exists (
                    select 1
                    from public.health_logs as complete_log
                    where complete_log.user_id = notification.user_id
                      and complete_log.pet_id = notification.pet_id
                      and complete_log.logged_on = notification.due_on
                      and complete_log.log_type in (
                          'APPETITE', 'STOOL', 'ENERGY'
                      )
                    group by complete_log.user_id,
                        complete_log.pet_id,
                        complete_log.logged_on
                    having count(distinct complete_log.log_type) = 3
                )
            )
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
        public.next_push_attempt(
            p_now,
            preference.time_zone,
            case
                when notification.notification_type = 'DAILY_LOG'
                     and notification.lead_days = 0 then time '08:00'
                when notification.notification_type = 'DAILY_LOG'
                     and notification.lead_days = 1 then time '20:00'
                else preference.delivery_time
            end,
            notification.due_on
        )
    from public.notifications as notification
    join public.notification_preferences as preference
      on preference.user_id = notification.user_id
    join public.push_device_registrations as registration
      on registration.user_id = notification.user_id
    where notification.read_at is null
      and notification.dismissed_at is null
      and notification.created_at >= p_now - interval '24 hours'
      and notification.due_on <=
          (p_now at time zone preference.time_zone)::date
      and preference.notifications_enabled
      and preference.reminders_enabled
      and registration.is_active
      and registration.last_seen_at >= p_now - interval '45 days'
      and not (
          notification.notification_type = 'DAILY_LOG'
          and exists (
              select 1
              from public.health_logs as complete_log
              where complete_log.user_id = notification.user_id
                and complete_log.pet_id = notification.pet_id
                and complete_log.logged_on = notification.due_on
                and complete_log.log_type in (
                    'APPETITE', 'STOOL', 'ENERGY'
                )
              group by complete_log.user_id,
                  complete_log.pet_id,
                  complete_log.logged_on
              having count(distinct complete_log.log_type) = 3
          )
      )
    on conflict on constraint
        push_notification_deliveries_notification_device_key
    do nothing;

    get diagnostics v_inserted = row_count;
    return v_inserted;
end;
$$;

revoke all privileges
on function public.prepare_push_deliveries(timestamp with time zone)
from public, anon, authenticated;

grant execute
on function public.prepare_push_deliveries(timestamp with time zone)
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
    if p_limit is null or p_limit not between 1 and 100 or p_now is null then
        raise exception 'Invalid push claim request'
            using errcode = '22023';
    end if;

    perform public.prepare_push_deliveries(p_now);

    update public.push_notification_deliveries
    set status = case when attempt_count >= 5 then 'FAILED' else 'RETRY' end,
        last_error_code = 'CLAIM_TIMEOUT',
        claimed_at = null,
        next_attempt_at = p_now
    where status = 'SENDING'
      and claimed_at < p_now - interval '10 minutes';

    return query
    with candidate as (
        select delivery.id
        from public.push_notification_deliveries as delivery
        where delivery.status in ('PENDING', 'RETRY')
          and delivery.next_attempt_at <= p_now
          and delivery.attempt_count < 5
        order by delivery.next_attempt_at, delivery.created_at, delivery.id
        limit p_limit
        for update skip locked
    ), claimed as (
        update public.push_notification_deliveries as delivery
        set status = 'SENDING',
            attempt_count = delivery.attempt_count + 1,
            claimed_at = p_now,
            last_error_code = null
        from candidate
        where delivery.id = candidate.id
        returning delivery.id,
            delivery.device_registration_id,
            delivery.notification_id,
            delivery.attempt_count
    )
    select claimed.id,
        registration.id,
        registration.fcm_token,
        notification.id,
        notification.notification_type,
        copy.title,
        copy.message,
        notification.due_on,
        claimed.attempt_count
    from claimed
    join public.push_device_registrations as registration
      on registration.id = claimed.device_registration_id
    join public.notifications as notification
      on notification.id = claimed.notification_id
    join public.pets as pet
      on pet.id = notification.pet_id
     and pet.user_id = notification.user_id
    left join public.medical_records as record
      on record.id = notification.medical_record_id
     and record.user_id = notification.user_id
    join public.notification_preferences as preference
      on preference.user_id = notification.user_id
    cross join lateral (
        select daily_copy.title, daily_copy.message
        from public.daily_log_copy(
            pet.name,
            pet.id,
            notification.user_id,
            notification.due_on,
            notification.lead_days
        ) as daily_copy
        where notification.notification_type = 'DAILY_LOG'

        union all

        select medical_copy.title, medical_copy.message
        from public.medical_reminder_copy(
            pet.name,
            record.title,
            notification.due_on,
            (p_now at time zone preference.time_zone)::date
        ) as medical_copy
        where notification.notification_type = 'MEDICAL_DUE'
          and record.id is not null
    ) as copy;
end;
$$;

revoke all privileges
on function public.claim_push_deliveries(integer, timestamp with time zone)
from public, anon, authenticated;

grant execute
on function public.claim_push_deliveries(integer, timestamp with time zone)
to service_role;

-- 5. cron: same :05 bucket as the medical reminders ------------------------------------
select cron.schedule(
    'fursight-generate-due-daily-log-reminders',
    '5 * * * *',
    'select public.generate_daily_log_reminders(now());'
);

comment on table public.notification_preferences is
    'Authenticated user-owned in-app notification and due-reminder preferences.';

comment on table public.notifications is
    'Durable user-owned in-app notifications generated from medical due dates and daily quick logs.';

comment on function public.daily_log_copy(text, uuid, uuid, date, smallint) is
    'Daily-log copy: pet name + missing quick-log types.';

comment on function public.generate_daily_log_reminders(timestamp with time zone) is
    'Creates deduplicated DAILY_LOG reminders for pets missing quick logs, per local day and slot.';

commit;


