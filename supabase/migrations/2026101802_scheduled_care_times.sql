begin;

alter table public.medical_records
    add column if not exists next_due_time time without time zone;

create or replace function public.cleanup_notifications_for_medical_due_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if new.next_due_on is distinct from old.next_due_on
       or new.next_due_time is distinct from old.next_due_time then
        delete from public.notifications
        where medical_record_id = new.id;
    end if;

    return new;
end;
$$;

revoke all privileges
on function public.cleanup_notifications_for_medical_due_change()
from public, anon, authenticated, service_role;

drop trigger if exists cleanup_notifications_for_medical_due_change
on public.medical_records;

create trigger cleanup_notifications_for_medical_due_change
after update of next_due_on, next_due_time
on public.medical_records
for each row
execute function public.cleanup_notifications_for_medical_due_change();

create or replace function public.generate_due_medical_reminders(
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
        raise exception 'Run timestamp is required' using errcode = '22023';
    end if;

    insert into public.notifications (
        user_id, pet_id, medical_record_id, notification_type,
        title, message, due_on, lead_days
    )
    select record.user_id, record.pet_id, record.id, 'MEDICAL_DUE',
        copy.title,
        left(copy.message || case when record.next_due_time is not null then
            ' Scheduled for ' || to_char(record.next_due_time, 'FMHH12:MI AM') || '.'
            else '' end, 500),
        record.next_due_on, reminder.lead_days
    from public.medical_records as record
    join public.notification_preferences as preference
      on preference.user_id = record.user_id
    join public.pets as pet
      on pet.id = record.pet_id and pet.user_id = record.user_id
    cross join lateral (
        select distinct value::smallint as lead_days,
            (p_run_at at time zone preference.time_zone)::date as run_date
        from unnest(preference.reminder_days_before) as reminder_day(value)
        union
        select 0::smallint,
            (p_run_at at time zone preference.time_zone)::date
        where record.next_due_time is not null
    ) as reminder
    cross join lateral public.friendly_care_reminder_copy(
        pet.name,
        record.title,
        record.next_due_on,
        reminder.run_date,
        mod(
            get_byte(decode(replace(record.id::text, '-', ''), 'hex'), 0)
                + extract(doy from record.next_due_on)::integer + reminder.lead_days,
            3
        )
    ) as copy
    where preference.notifications_enabled and preference.reminders_enabled
      and record.next_due_on is not null
      and record.next_due_on = reminder.run_date + reminder.lead_days::integer
    on conflict on constraint notifications_medical_due_key do nothing;

    get diagnostics v_inserted = row_count;
    return v_inserted;
end;
$$;

revoke all privileges
on function public.generate_due_medical_reminders(timestamp with time zone)
from public, anon, authenticated;

grant execute
on function public.generate_due_medical_reminders(timestamp with time zone)
to service_role;

select cron.schedule(
    'fursight-generate-due-medical-reminders',
    '* * * * *',
    'select public.generate_due_medical_reminders(now());'
);

create or replace function public.push_notification_time_is_eligible(
    p_notification_id uuid,
    p_now timestamp with time zone
)
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select case
        when notification.notification_type = 'MEDICAL_DUE'
         and notification.lead_days = 0
         and notification.due_on = (p_now at time zone preference.time_zone)::date
         and medical_record.next_due_time is not null
        then (p_now at time zone preference.time_zone)::time >= medical_record.next_due_time
        else (p_now at time zone preference.time_zone)::time >= time '09:00'
         and (p_now at time zone preference.time_zone)::time < time '19:00'
    end
    from public.notifications as notification
    join public.notification_preferences as preference
      on preference.user_id = notification.user_id
    left join public.medical_records as medical_record
      on medical_record.id = notification.medical_record_id
     and medical_record.user_id = notification.user_id
    where notification.id = p_notification_id;
$$;

revoke all privileges
on function public.push_notification_time_is_eligible(uuid, timestamp with time zone)
from public, anon, authenticated;

grant execute
on function public.push_notification_time_is_eligible(uuid, timestamp with time zone)
to service_role;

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
        raise exception 'Preparation timestamp is required' using errcode = '22023';
    end if;

    delete from public.push_daily_care_slots
    where reminder_date < (p_now at time zone 'UTC')::date - 90;

    update public.push_notification_deliveries as delivery
    set status = 'CANCELLED', last_error_code = 'NO_LONGER_ELIGIBLE',
        claimed_at = null, next_attempt_at = p_now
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
            and preference.notifications_enabled
            and registration.is_active
            and registration.last_seen_at >= p_now - interval '45 days'
            and (
                notification.notification_type = 'PASSWORD_CHANGED'
                or (preference.reminders_enabled
                    and (
                        (notification.notification_type = 'MEDICAL_DUE'
                            and notification.due_on - notification.lead_days::integer
                                = (p_now at time zone preference.time_zone)::date)
                        or (notification.notification_type = 'DAILY_LOG'
                            and notification.due_on = (p_now at time zone preference.time_zone)::date
                            and cardinality(public.daily_quick_logs_missing(
                                notification.user_id, notification.pet_id, notification.due_on
                            )) > 0)
                    )
                    and delivery.care_reminder_date =
                        (p_now at time zone preference.time_zone)::date)
            )
      );

    with eligible as (
        select notification.id as notification_id, notification.user_id,
            notification.notification_type, registration.id as device_registration_id,
            (p_now at time zone preference.time_zone)::date as local_date,
            row_number() over (
                partition by registration.id,
                    (notification.notification_type = 'PASSWORD_CHANGED')
                order by (notification.notification_type = 'MEDICAL_DUE') desc,
                    (notification.notification_type = 'MEDICAL_DUE'
                        and notification.lead_days = 0
                        and medical_record.next_due_time is not null) desc,
                    medical_record.next_due_time asc nulls last,
                    notification.due_on asc nulls last,
                    notification.created_at desc,
                    notification.id
            ) as care_rank
        from public.notifications as notification
        join public.notification_preferences as preference
          on preference.user_id = notification.user_id
        join public.push_device_registrations as registration
          on registration.user_id = notification.user_id
        left join public.medical_records as medical_record
          on medical_record.id = notification.medical_record_id
         and medical_record.user_id = notification.user_id
        where notification.read_at is null
          and notification.dismissed_at is null
          and notification.created_at >= p_now - interval '24 hours'
          and preference.notifications_enabled
          and registration.is_active
          and registration.last_seen_at >= p_now - interval '45 days'
          and (
              notification.notification_type = 'PASSWORD_CHANGED'
              or (preference.reminders_enabled
                  and (
                      (notification.notification_type = 'MEDICAL_DUE'
                          and notification.due_on - notification.lead_days::integer
                              = (p_now at time zone preference.time_zone)::date)
                      or (notification.notification_type = 'DAILY_LOG'
                          and notification.due_on = (p_now at time zone preference.time_zone)::date
                          and cardinality(public.daily_quick_logs_missing(
                              notification.user_id, notification.pet_id, notification.due_on
                          )) > 0
                          and (p_now at time zone preference.time_zone)::time >=
                              case notification.lead_days when 0 then preference.daily_log_morning_time
                                  else preference.daily_log_evening_time end)
                  )
                  and public.push_notification_time_is_eligible(notification.id, p_now)
                  and (
                      (notification.notification_type = 'MEDICAL_DUE'
                          and notification.lead_days = 0
                          and notification.due_on = (p_now at time zone preference.time_zone)::date
                          and medical_record.next_due_time is not null)
                      or not exists (
                          select 1
                          from public.notifications as scheduled_notification
                          join public.medical_records as scheduled_record
                            on scheduled_record.id = scheduled_notification.medical_record_id
                           and scheduled_record.user_id = scheduled_notification.user_id
                          where scheduled_notification.user_id = notification.user_id
                            and scheduled_notification.notification_type = 'MEDICAL_DUE'
                            and scheduled_notification.lead_days = 0
                            and scheduled_notification.due_on =
                                (p_now at time zone preference.time_zone)::date
                            and scheduled_record.next_due_time is not null
                            and scheduled_record.next_due_time >
                                (p_now at time zone preference.time_zone)::time
                            and scheduled_notification.read_at is null
                            and scheduled_notification.dismissed_at is null
                      )
                  ))
          )
          and not exists (
              select 1
              from public.push_notification_deliveries as existing
              where existing.notification_id = notification.id
                and existing.device_registration_id = registration.id
          )
    ), reserved as (
        insert into public.push_daily_care_slots (
            device_registration_id, user_id, reminder_date
        )
        select device_registration_id, user_id, local_date
        from eligible
        where notification_type in ('MEDICAL_DUE', 'DAILY_LOG')
          and care_rank = 1
        on conflict do nothing
        returning device_registration_id, reminder_date
    )
    insert into public.push_notification_deliveries (
        notification_id, user_id, device_registration_id, next_attempt_at, care_reminder_date
    )
    select candidate.notification_id, candidate.user_id,
        candidate.device_registration_id, p_now,
        case when candidate.notification_type in ('MEDICAL_DUE', 'DAILY_LOG')
            then candidate.local_date end
    from eligible as candidate
    where candidate.notification_type = 'PASSWORD_CHANGED'
       or (candidate.care_rank = 1 and exists (
           select 1
           from reserved
           where reserved.device_registration_id = candidate.device_registration_id
             and reserved.reminder_date = candidate.local_date
       ))
    on conflict on constraint push_notification_deliveries_notification_device_key do nothing;

    get diagnostics v_inserted = row_count;
    return v_inserted;
end;
$$;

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
        raise exception 'Invalid push claim request' using errcode = '22023';
    end if;

    update public.push_notification_deliveries
    set status = case when attempt_count >= 5 then 'FAILED' else 'RETRY' end,
        last_error_code = 'CLAIM_TIMEOUT', claimed_at = null, next_attempt_at = p_now
    where status = 'SENDING' and claimed_at < p_now - interval '10 minutes';

    perform public.prepare_push_deliveries(p_now);

    return query
    with candidate as (
        select delivery.id
        from public.push_notification_deliveries as delivery
        join public.notifications as notification
          on notification.id = delivery.notification_id
        join public.notification_preferences as preference
          on preference.user_id = delivery.user_id
        where delivery.status in ('PENDING', 'RETRY')
          and delivery.next_attempt_at <= p_now
          and delivery.attempt_count < 5
          and (
              notification.notification_type = 'PASSWORD_CHANGED'
              or (delivery.care_reminder_date =
                      (p_now at time zone preference.time_zone)::date
                  and public.push_notification_time_is_eligible(notification.id, p_now))
          )
        order by (notification.notification_type = 'PASSWORD_CHANGED') desc,
            delivery.next_attempt_at, delivery.created_at, delivery.id
        limit p_limit
        for update of delivery skip locked
    ), claimed as (
        update public.push_notification_deliveries as delivery
        set status = 'SENDING', attempt_count = delivery.attempt_count + 1,
            claimed_at = p_now, last_error_code = null
        from candidate
        where delivery.id = candidate.id
        returning delivery.id, delivery.device_registration_id,
            delivery.notification_id, delivery.attempt_count
    )
    select claimed.id, registration.id, registration.fcm_token, notification.id,
        notification.notification_type, notification.title, notification.message,
        notification.due_on, claimed.attempt_count
    from claimed
    join public.push_device_registrations as registration
      on registration.id = claimed.device_registration_id
    join public.notifications as notification
      on notification.id = claimed.notification_id;
end;
$$;

revoke all privileges
on function public.prepare_push_deliveries(timestamp with time zone)
from public, anon, authenticated;

grant execute
on function public.prepare_push_deliveries(timestamp with time zone)
to service_role;

revoke all privileges
on function public.claim_push_deliveries(integer, timestamp with time zone)
from public, anon, authenticated;

grant execute
on function public.claim_push_deliveries(integer, timestamp with time zone)
to service_role;

select cron.schedule(
    'fursight-dispatch-push-notifications',
    '* * * * *',
    'select public.invoke_push_dispatch();'
);

create or replace function public.record_scheduled_care_outcome(
    p_record_id uuid,
    p_action text,
    p_outcome text,
    p_expected_due_on date,
    p_logged_on date,
    p_next_due_on date default null
)
returns uuid
language plpgsql
security invoker
set search_path = ''
as $$
declare
    v_record public.medical_records%rowtype;
    v_note text;
    v_log_id uuid;
begin
    if (select auth.uid()) is null then
        raise exception 'Sign in to update scheduled care' using errcode = '28000';
    end if;

    if p_record_id is null or p_expected_due_on is null or p_logged_on is null then
        raise exception 'Scheduled care and dates are required' using errcode = '22023';
    end if;

    if p_outcome is null or char_length(btrim(p_outcome)) not between 1 and 1200 then
        raise exception 'An outcome of 1 to 1200 characters is required' using errcode = '22023';
    end if;

    if p_action = 'COMPLETED' then
        if p_next_due_on is not null then
            raise exception 'Completed care cannot have a new due date' using errcode = '22023';
        end if;
    elsif p_action = 'RESCHEDULED' then
        if p_next_due_on is null or p_next_due_on < p_logged_on then
            raise exception 'Choose a new care date from today onward' using errcode = '22023';
        end if;
    else
        raise exception 'Unsupported care update' using errcode = '22023';
    end if;

    select record.*
    into v_record
    from public.medical_records as record
    where record.id = p_record_id
      and record.user_id = (select auth.uid())
      and record.record_type in ('OTHER', 'VET_VISIT')
      and record.next_due_on is not null
    for update;

    if not found then
        raise exception 'This scheduled care item is no longer available' using errcode = 'P0002';
    end if;

    if v_record.next_due_on <> p_expected_due_on then
        raise exception 'The scheduled date changed. Refresh and try again' using errcode = '40001';
    end if;

    v_note := 'Care follow-up: ' || v_record.title
        || E'\nScheduled: ' || v_record.next_due_on::text
        || coalesce(' at ' || to_char(v_record.next_due_time, 'FMHH12:MI AM'), '')
        || E'\n' || case p_action
            when 'COMPLETED' then 'Completed on ' || p_logged_on::text
            else 'Not done; rescheduled to ' || p_next_due_on::text
                || coalesce(' at ' || to_char(v_record.next_due_time, 'FMHH12:MI AM'), '')
        end
        || E'\nOutcome: ' || btrim(p_outcome);

    if char_length(v_note) > 2000 then
        raise exception 'Care update is too long' using errcode = '22023';
    end if;

    insert into public.health_logs (user_id, pet_id, logged_on, log_type, note)
    values (v_record.user_id, v_record.pet_id, p_logged_on, 'NOTES', v_note)
    returning id into v_log_id;

    update public.medical_records
    set next_due_on = case when p_action = 'COMPLETED' then null else p_next_due_on end
    where id = v_record.id and user_id = v_record.user_id;

    return v_log_id;
end;
$$;

revoke all privileges
on function public.record_scheduled_care_outcome(uuid, text, text, date, date, date)
from public, anon;

grant execute
on function public.record_scheduled_care_outcome(uuid, text, text, date, date, date)
to authenticated;

comment on column public.medical_records.next_due_time is
    'Optional local wall-clock time for a scheduled care reminder; push delivery follows the owner time zone.';

commit;
