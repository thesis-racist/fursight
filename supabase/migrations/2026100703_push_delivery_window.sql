begin;

-- Push delivery windows: no more arbitrary-hour pushes.
--   - due today: ASAP while awake, else first legal moment (07:00 local)
--   - future: next delivery_time window, clamped out of quiet hours
-- Quiet floor 22:00-07:00 is intentionally hardcoded (MVP scope).
-- Design note: the 08:00 default and quiet floor are engineering design
-- decisions, not figures from a cited study.

alter table public.notification_preferences
    add column delivery_time time not null default '08:00';

grant update (delivery_time)
on table public.notification_preferences
to authenticated;

create or replace function public.next_push_attempt(
    p_now timestamp with time zone,
    p_time_zone text,
    p_delivery_time time,
    p_due_on date
)
returns timestamp with time zone
language plpgsql
set search_path = ''
as $$
declare
    v_local timestamp;
    v_local_date date;
    v_candidate timestamp;
begin
    v_local := p_now at time zone p_time_zone;
    v_local_date := v_local::date;

    if p_due_on = v_local_date then
        if v_local::time >= time '07:00' and v_local::time < time '22:00' then
            return p_now;
        end if;
        -- Edge: a due-today row discovered at 23:00 defers to 07:00 of the
        -- FOLLOWING calendar day; due-day wording is therefore evaluated at
        -- send time in claim_push_deliveries, never frozen at discovery.
        if v_local::time >= time '22:00' then
            return ((v_local_date + 1) + time '07:00') at time zone p_time_zone;
        end if;
        return (v_local_date + time '07:00') at time zone p_time_zone;
    end if;

    if v_local::time <= p_delivery_time then
        v_candidate := v_local_date + p_delivery_time;
    else
        v_candidate := (v_local_date + 1) + p_delivery_time;
    end if;

    if v_candidate::time >= time '22:00' then
        v_candidate := (v_candidate::date + 1) + time '07:00';
    elsif v_candidate::time < time '07:00' then
        v_candidate := v_candidate::date + time '07:00';
    end if;

    return v_candidate at time zone p_time_zone;
end;
$$;

revoke all privileges
on function public.next_push_attempt(
    timestamp with time zone, text, time, date
)
from public, anon, authenticated;

grant execute
on function public.next_push_attempt(
    timestamp with time zone, text, time, date
)
to service_role;

-- Single source of truth for reminder phrasing, used at generation AND at
-- send time so quiet-hour deferrals past midnight cannot ship stale copy.
create or replace function public.medical_reminder_copy(
    p_pet_name text,
    p_record_title text,
    p_due_on date,
    p_reference_date date
)
returns table (title text, message text)
language sql
immutable
set search_path = ''
as $$
    select
        left(
            case
                when p_reference_date = p_due_on
                    then p_pet_name || ' has care due today'
                when p_due_on < p_reference_date
                    then p_pet_name || '''s care is overdue'
                else p_pet_name || ' care coming up'
            end,
            120
        ),
        left(
            case
                when p_reference_date = p_due_on
                    then p_record_title || ' is due today.'
                when p_due_on < p_reference_date
                    then p_record_title || ' was due on '
                        || to_char(p_due_on, 'Mon FMDD') || '.'
                else p_record_title || ' is due on '
                    || to_char(p_due_on, 'Mon FMDD') || '.'
            end,
            500
        );
$$;

revoke all privileges
on function public.medical_reminder_copy(text, text, date, date)
from public, anon, authenticated;

grant execute
on function public.medical_reminder_copy(text, text, date, date)
to service_role;

create or replace function
public.generate_due_medical_reminders(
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

    -- Supersede: on the due day, advance-notice rows (lead > 0) are replaced
    -- by the lead-0 row, so one record can never produce two pushes for the
    -- same due date. Delivery rows follow via FK on delete cascade.
    delete from public.notifications as stale
    using public.notification_preferences as preference
    where stale.user_id = preference.user_id
      and stale.notification_type = 'MEDICAL_DUE'
      and stale.lead_days > 0
      and stale.due_on =
          (p_run_at at time zone preference.time_zone)::date;

    insert into public.notifications (
        user_id,
        pet_id,
        medical_record_id,
        notification_type,
        title,
        message,
        due_on,
        lead_days
    )
    select
        record.user_id,
        record.pet_id,
        record.id,
        'MEDICAL_DUE',
        copy.title,
        copy.message,
        record.next_due_on,
        reminder.lead_days
    from public.medical_records as record
    join public.notification_preferences as preference
      on preference.user_id = record.user_id
    join public.pets as pet
      on pet.id = record.pet_id
     and pet.user_id = record.user_id
    cross join lateral (
        select distinct
            value::smallint as lead_days,
            (
                p_run_at at time zone
                    preference.time_zone
            )::date as run_date
        from unnest(
            preference.reminder_days_before
        ) as reminder_day(value)
    ) as reminder
    cross join lateral public.medical_reminder_copy(
        pet.name,
        record.title,
        record.next_due_on,
        reminder.run_date
    ) as copy
    where preference.notifications_enabled
      and preference.reminders_enabled
      and record.next_due_on is not null
      and record.next_due_on =
          reminder.run_date + reminder.lead_days::integer
    on conflict on constraint
        notifications_medical_due_key
    do nothing;

    get diagnostics v_inserted = row_count;
    return v_inserted;
end;
$$;

revoke all privileges
on function public.generate_due_medical_reminders(
    timestamp with time zone
)
from public, anon, authenticated;

grant execute
on function public.generate_due_medical_reminders(
    timestamp with time zone
)
to service_role;

create or replace function
public.prepare_push_deliveries(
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
            and notification.due_on <=
                (p_now at time zone
                    preference.time_zone)::date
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
        public.next_push_attempt(
            p_now,
            preference.time_zone,
            preference.delivery_time,
            notification.due_on
        )
    from public.notifications as notification
    join public.notification_preferences as preference
      on preference.user_id = notification.user_id
    join public.push_device_registrations as registration
      on registration.user_id = notification.user_id
    where notification.read_at is null
      and notification.dismissed_at is null
      and notification.created_at >=
          p_now - interval '24 hours'
      -- No pre-due sends: future-dated rows (lead > 0) wait for their due
      -- day, so nothing is dispatched only to be dropped by the client's
      -- dueOn <= today guard. Schedule decided once at first insert.
      and notification.due_on <=
          (p_now at time zone
              preference.time_zone)::date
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
                'PENDING', 'RETRY'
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
        -- Wording is computed at SEND time, not discovery time: a due-today
        -- row deferred by quiet hours can be delivered after midnight and
        -- must not still claim "due today" then. The stored title/message on
        -- the notification row keeps discovery-time copy for in-app use.
        copy.title,
        copy.message,
        notification.due_on,
        claimed.attempt_count
    from claimed
    join public.push_device_registrations
        as registration
      on registration.id =
            claimed.device_registration_id
    join public.notifications as notification
      on notification.id =
            claimed.notification_id
    join public.pets as pet
      on pet.id = notification.pet_id
     and pet.user_id = notification.user_id
    join public.medical_records as record
      on record.id =
            notification.medical_record_id
     and record.user_id = notification.user_id
    join public.notification_preferences
        as preference
      on preference.user_id =
            notification.user_id
    cross join lateral public.medical_reminder_copy(
        pet.name,
        record.title,
        notification.due_on,
        (p_now at time zone
            preference.time_zone)::date
    ) as copy;
end;
$$;

revoke all privileges
on function public.claim_push_deliveries(
    integer, timestamp with time zone
)
from public, anon, authenticated;

grant execute
on function public.claim_push_deliveries(
    integer, timestamp with time zone
)
to service_role;

commit;