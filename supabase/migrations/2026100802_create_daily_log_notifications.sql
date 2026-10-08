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
--   - slots are persisted in notification_preferences
--     (daily_log_morning_time / daily_log_evening_time) and honoured by
--     prepare_push_deliveries through next_push_attempt(...) p_slot_time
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

-- 2. preference columns (user-owned; update granted to authenticated) -----------------
alter table public.notification_preferences
    add column daily_log_morning_time time not null default '08:00';

alter table public.notification_preferences
    add column daily_log_evening_time time not null default '20:00';

grant update (daily_log_morning_time, daily_log_evening_time)
on table public.notification_preferences
to authenticated;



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
                    select string_agg(missing_type, ' and ' order by missing_type)
                    from (
                        select distinct
                            case hl.log_type
                                when 'APPETITE' then 'appetite'
                                when 'STOOL' then 'stool'
                                when 'ENERGY' then 'energy'
                            end as missing_type
                        from public.health_logs as hl
                        where user_id = p_user_id
                          and pet_id = p_pet_id
                          and logged_on = p_reference_date
                          and log_type in ('APPETITE', 'STOOL', 'ENERGY')
                    ) s
                    where missing_type is not null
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
--   0 = morning slot (daily_log_morning_time)
--   1 = evening slot (daily_log_evening_time)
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
        mt.lead_days
    from public.pets as pet
    join public.notification_preferences as preference
      on preference.user_id = pet.user_id
    cross join lateral (
        select
            lead_days,
            coalesce(
                string_agg(missing_type, ' and ' order by missing_type),
                null
            ) as missing_types
        from (
            select distinct
                case hl.log_type
                    when 'APPETITE' then 'appetite'
                    when 'STOOL' then 'stool'
                    when 'ENERGY' then 'energy'
                    end as missing_type
            from public.health_logs hl
            where hl.user_id = pet.user_id
              and hl.pet_id = pet.id
              and hl.logged_on = (p_run_at at time zone preference.time_zone)::date
              and hl.log_type in ('APPETITE', 'STOOL', 'ENERGY')
        ) t
        where missing_type is not null
    ) as mt
    cross join lateral (
        select t.title, t.message
        from daily_log_copy(
            pet.name,
            pet.id,
            preference.user_id,
            (p_run_at at time zone preference.time_zone)::date,
            mt.lead_days::smallint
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

-- 5. cron: same :05 bucket as the medical reminders ------------------------------------
select cron.schedule(
    'fursight-generate-due-daily-log-reminders',
    '5 * * * *',
    $$
        perform public.generate_due_medical_reminders(now());
        perform public.generate_daily_log_reminders(now());
    $$
);

comment on table public.notification_preferences is
    'Authenticated user-owned in-app notification and due-reminder preferences.';

comment on table public.notifications is
    'Durable user-owned in-app notifications generated from medical due dates and daily quick logs.';

comment on function public.daily_log_copy(text, uuid, uuid, date, smallint) is
    'Daily-log copy: pet name + missing quick-log types. Send-time copy (claim path).';

comment on function public.generate_daily_log_reminders(timestamp with time zone) is
    'Creates deduplicated DAILY_LOG reminders for pets missing quick logs, per local day and slot.';

commit;


