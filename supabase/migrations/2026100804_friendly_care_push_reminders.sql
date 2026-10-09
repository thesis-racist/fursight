begin;

alter table public.notifications drop constraint notifications_daily_log_key;
create unique index notifications_daily_log_key
on public.notifications (user_id, pet_id, notification_type, due_on, lead_days)
where notification_type = 'DAILY_LOG';

create or replace function public.friendly_care_reminder_copy(
    p_pet_name text,
    p_care_title text,
    p_due_on date,
    p_run_date date,
    p_variant integer
)
returns table (title text, message text)
language sql
stable
set search_path = ''
as $$
    select
        left(
            case when p_due_on = p_run_date then
                case mod(coalesce(p_variant, 0), 3)
                    when 0 then p_pet_name || '''s care day is here 🐾'
                    when 1 then 'A little care for ' || p_pet_name || ' today 💚'
                    else 'Ready for ' || p_pet_name || '''s care day? 🐾'
                end
            else
                case mod(coalesce(p_variant, 0), 3)
                    when 0 then 'A little heads-up for ' || p_pet_name || ' 🐾'
                    when 1 then p_pet_name || '''s care day is coming up 💚'
                    else 'Let’s plan ahead for ' || p_pet_name || ' 🐾'
                end
            end,
            120
        ),
        left(
            p_care_title || ' is due '
            || case
                when p_due_on = p_run_date then 'today'
                when p_due_on = p_run_date + 1 then 'tomorrow'
                else 'on ' || to_char(p_due_on, 'Mon FMDD')
            end
            || '. '
            || case mod(coalesce(p_variant, 0), 3)
                when 0 then 'Open FurSight to check the details.'
                when 1 then 'A little planning goes a long way. Check the details in FurSight.'
                else 'Take a quick look in FurSight when you have a moment.'
            end,
            500
        );
$$;

revoke all privileges on function public.friendly_care_reminder_copy(text, text, date, date, integer)
from public, anon, authenticated;
grant execute on function public.friendly_care_reminder_copy(text, text, date, date, integer)
to service_role;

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
        copy.title, copy.message, record.next_due_on, reminder.lead_days
    from public.medical_records as record
    join public.notification_preferences as preference on preference.user_id = record.user_id
    join public.pets as pet on pet.id = record.pet_id and pet.user_id = record.user_id
    cross join lateral (
        select distinct value::smallint as lead_days,
            (p_run_at at time zone preference.time_zone)::date as run_date
        from unnest(preference.reminder_days_before) as reminder_day(value)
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

create or replace function public.daily_quick_logs_missing(
    p_user_id uuid, p_pet_id uuid, p_date date
)
returns text[]
language sql
stable
set search_path = ''
as $$
    select array(
        select kind from unnest(array['APPETITE', 'STOOL', 'ENERGY']) as expected(kind)
        where not exists (
            select 1 from public.health_logs as log
            where log.user_id = p_user_id and log.pet_id = p_pet_id
                and log.logged_on = p_date and log.log_type = expected.kind
        )
        order by kind
    );
$$;

revoke all privileges on function public.daily_quick_logs_missing(uuid, uuid, date)
from public, anon, authenticated;
grant execute on function public.daily_quick_logs_missing(uuid, uuid, date) to service_role;

create or replace function public.daily_log_copy(
    p_pet_name text, p_pet_id uuid, p_user_id uuid, p_reference_date date, p_lead_days smallint
)
returns table (title text, message text)
language sql
stable
set search_path = ''
as $$
    select left(
        case mod(extract(doy from p_reference_date)::integer + p_lead_days, 3)
            when 0 then 'How is ' || p_pet_name || ' doing today? 🐾'
            when 1 then 'A little check-in for ' || p_pet_name || ' 💚'
            else p_pet_name || '''s daily check-in 🐾'
        end, 120
    ), left(
        'When you have a moment, log ' || p_pet_name || '''s '
        || lower(array_to_string(public.daily_quick_logs_missing(p_user_id, p_pet_id, p_reference_date), ', '))
        || ' in FurSight. Small updates help you keep track.', 500
    );
$$;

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
        raise exception 'Run timestamp is required' using errcode = '22023';
    end if;

    insert into public.notifications (
        user_id, pet_id, medical_record_id, notification_type, title, message, due_on, lead_days
    )
    select pet.user_id, pet.id, null, 'DAILY_LOG', copy.title, copy.message,
        (p_run_at at time zone preference.time_zone)::date, slot.lead_days
    from public.pets as pet
    join public.notification_preferences as preference on preference.user_id = pet.user_id
    cross join lateral (
        values (0::smallint, preference.daily_log_morning_time),
            (1::smallint, preference.daily_log_evening_time)
    ) as slot(lead_days, scheduled_time)
    cross join lateral public.daily_log_copy(
        pet.name, pet.id, pet.user_id, (p_run_at at time zone preference.time_zone)::date, slot.lead_days
    ) as copy
    where preference.notifications_enabled and preference.reminders_enabled
        and (p_run_at at time zone preference.time_zone)::time >= slot.scheduled_time
        and cardinality(public.daily_quick_logs_missing(
            pet.user_id, pet.id, (p_run_at at time zone preference.time_zone)::date
        )) > 0
    on conflict (user_id, pet_id, notification_type, due_on, lead_days)
        where notification_type = 'DAILY_LOG' do nothing;

    get diagnostics v_inserted = row_count;
    return v_inserted;
end;
$$;

select cron.schedule(
    'fursight-generate-due-daily-log-reminders', '10 * * * *',
    'select public.generate_daily_log_reminders(now());'
);

alter table public.push_notification_deliveries add column care_reminder_date date;

create table public.push_daily_care_slots (
    device_registration_id uuid not null,
    user_id uuid not null,
    reminder_date date not null,
    created_at timestamp with time zone not null default now(),
    primary key (device_registration_id, reminder_date),
    foreign key (device_registration_id, user_id)
        references public.push_device_registrations (id, user_id) on delete cascade
);

alter table public.push_daily_care_slots enable row level security;
revoke all privileges on table public.push_daily_care_slots from public, anon, authenticated;
grant all privileges on table public.push_daily_care_slots to service_role;

insert into public.push_daily_care_slots (device_registration_id, user_id, reminder_date)
select distinct delivery.device_registration_id, delivery.user_id,
    (delivery.sent_at at time zone preference.time_zone)::date
from public.push_notification_deliveries as delivery
join public.notifications as notification on notification.id = delivery.notification_id
join public.notification_preferences as preference on preference.user_id = delivery.user_id
where delivery.status = 'SENT' and notification.notification_type in ('MEDICAL_DUE', 'DAILY_LOG')
on conflict do nothing;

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
          join public.notification_preferences as preference on preference.user_id = notification.user_id
          join public.push_device_registrations as registration
            on registration.id = delivery.device_registration_id and registration.user_id = delivery.user_id
          where notification.id = delivery.notification_id and notification.user_id = delivery.user_id
            and notification.read_at is null and notification.dismissed_at is null
            and notification.created_at >= p_now - interval '24 hours'
            and preference.notifications_enabled and registration.is_active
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
                    and delivery.care_reminder_date = (p_now at time zone preference.time_zone)::date)
            )
      );

    with eligible as (
        select notification.id as notification_id, notification.user_id,
            notification.notification_type, registration.id as device_registration_id,
            (p_now at time zone preference.time_zone)::date as local_date,
            row_number() over (
                partition by registration.id, (notification.notification_type = 'PASSWORD_CHANGED')
                order by (notification.notification_type = 'MEDICAL_DUE') desc,
                    notification.due_on asc nulls last, notification.created_at desc, notification.id
            ) as care_rank
        from public.notifications as notification
        join public.notification_preferences as preference on preference.user_id = notification.user_id
        join public.push_device_registrations as registration on registration.user_id = notification.user_id
        where notification.read_at is null and notification.dismissed_at is null
          and notification.created_at >= p_now - interval '24 hours'
          and preference.notifications_enabled and registration.is_active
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
                  and (p_now at time zone preference.time_zone)::time >= time '09:00'
                  and (p_now at time zone preference.time_zone)::time < time '19:00')
          )
          and not exists (
              select 1 from public.push_notification_deliveries as existing
              where existing.notification_id = notification.id
                and existing.device_registration_id = registration.id
          )
    ), reserved as (
        insert into public.push_daily_care_slots (device_registration_id, user_id, reminder_date)
        select device_registration_id, user_id, local_date from eligible
        where notification_type in ('MEDICAL_DUE', 'DAILY_LOG') and care_rank = 1
        on conflict do nothing
        returning device_registration_id, reminder_date
    )
    insert into public.push_notification_deliveries (
        notification_id, user_id, device_registration_id, next_attempt_at, care_reminder_date
    )
    select candidate.notification_id, candidate.user_id, candidate.device_registration_id, p_now,
        case when candidate.notification_type in ('MEDICAL_DUE', 'DAILY_LOG') then candidate.local_date end
    from eligible as candidate
    where candidate.notification_type = 'PASSWORD_CHANGED'
       or (candidate.care_rank = 1 and exists (
           select 1 from reserved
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
    delivery_id uuid, registration_id uuid, fcm_token text, notification_id uuid,
    notification_type text, title text, message text, due_on date, delivery_attempt smallint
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
        join public.notifications as notification on notification.id = delivery.notification_id
        join public.notification_preferences as preference on preference.user_id = delivery.user_id
        where delivery.status in ('PENDING', 'RETRY')
          and delivery.next_attempt_at <= p_now and delivery.attempt_count < 5
          and (
              notification.notification_type = 'PASSWORD_CHANGED'
              or (delivery.care_reminder_date = (p_now at time zone preference.time_zone)::date
                  and (p_now at time zone preference.time_zone)::time >= time '09:00'
                  and (p_now at time zone preference.time_zone)::time < time '19:00')
          )
        order by (notification.notification_type = 'PASSWORD_CHANGED') desc,
            delivery.next_attempt_at, delivery.created_at, delivery.id
        limit p_limit
        for update of delivery skip locked
    ), claimed as (
        update public.push_notification_deliveries as delivery
        set status = 'SENDING', attempt_count = delivery.attempt_count + 1,
            claimed_at = p_now, last_error_code = null
        from candidate where delivery.id = candidate.id
        returning delivery.id, delivery.device_registration_id, delivery.notification_id, delivery.attempt_count
    )
    select claimed.id, registration.id, registration.fcm_token, notification.id,
        notification.notification_type, notification.title, notification.message,
        notification.due_on, claimed.attempt_count
    from claimed
    join public.push_device_registrations as registration on registration.id = claimed.device_registration_id
    join public.notifications as notification on notification.id = claimed.notification_id;
end;
$$;

revoke all privileges on function public.prepare_push_deliveries(timestamp with time zone)
from public, anon, authenticated;
grant execute on function public.prepare_push_deliveries(timestamp with time zone) to service_role;
revoke all privileges on function public.claim_push_deliveries(integer, timestamp with time zone)
from public, anon, authenticated;
grant execute on function public.claim_push_deliveries(integer, timestamp with time zone) to service_role;

commit;
