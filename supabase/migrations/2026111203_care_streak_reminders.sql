-- Care streak reminders.
--
-- The daily check-in reminders (DAILY_LOG, morning and evening slot) now mention the owner's
-- care streak when it is at stake: the owner has a streak through yesterday and this pet has
-- fewer than 2 of its 3 daily checks today. Same rule as the Android streak: a day counts when
-- every pet has at least 2 of its 3 daily checks (appetite, stool, energy).
--
-- Only the reminder copy changes. Creation, deduplication, quiet hours and the
-- one-care-push-per-phone-per-day limit are untouched, so no extra pushes are sent.
begin;

create or replace function public.care_streak_days(p_user_id uuid, p_through date)
returns integer
language plpgsql
stable
set search_path = ''
as $$
declare
    v_day date := p_through;
    v_streak integer := 0;
    v_pet_count integer;
begin
    select count(*) into v_pet_count from public.pets where user_id = p_user_id;
    if v_pet_count = 0 or p_through is null then
        return 0;
    end if;

    -- Capped at 60 days, like the app, so the scan stays cheap.
    while v_streak < 60 loop
        exit when exists (
            select 1
            from public.pets as pet
            where pet.user_id = p_user_id
              and (
                  select count(distinct log.log_type)
                  from public.health_logs as log
                  where log.user_id = p_user_id
                    and log.pet_id = pet.id
                    and log.logged_on = v_day
                    and log.log_type in ('APPETITE', 'STOOL', 'ENERGY')
              ) < 2
        );
        v_streak := v_streak + 1;
        v_day := v_day - 1;
    end loop;

    return v_streak;
end;
$$;

revoke all privileges on function public.care_streak_days(uuid, date)
from public, anon, authenticated;
grant execute on function public.care_streak_days(uuid, date) to service_role;

create or replace function public.daily_log_copy(
    p_pet_name text, p_pet_id uuid, p_user_id uuid, p_reference_date date, p_lead_days smallint
)
returns table (title text, message text)
language sql
stable
set search_path = ''
as $$
    with state as (
        select
            public.daily_quick_logs_missing(p_user_id, p_pet_id, p_reference_date) as missing,
            public.care_streak_days(p_user_id, p_reference_date - 1) as streak
    ), copy as (
        select
            missing,
            streak,
            -- The streak is at stake only while this pet still has fewer than 2 checks today.
            streak >= 1 and cardinality(missing) >= 2 as streak_at_stake
        from state
    )
    select
        left(
            case
                when streak_at_stake and p_lead_days = 0
                    then 'Keep your ' || streak || '-day care streak going 🔥'
                when streak_at_stake
                    then 'Don''t forget your care streak 🔥'
                else case mod(extract(doy from p_reference_date)::integer + p_lead_days, 3)
                    when 0 then 'How is ' || p_pet_name || ' doing today? 🐾'
                    when 1 then 'A little check-in for ' || p_pet_name || ' 💚'
                    else p_pet_name || '''s daily check-in 🐾'
                end
            end, 120
        ),
        left(
            case
                when streak_at_stake
                    then 'You''re on a ' || streak || '-day care streak. Log ' || p_pet_name || '''s '
                        || lower(case cardinality(missing)
                            when 3 then missing[1] || ', ' || missing[2] || ' and ' || missing[3]
                            else array_to_string(missing, ' and ')
                        end)
                        || ' today to keep it going.'
                else 'When you have a moment, log ' || p_pet_name || '''s '
                    || lower(array_to_string(missing, ', '))
                    || ' in FurSight. Small updates help you keep track.'
            end, 500
        )
    from copy;
$$;

revoke all privileges on function public.daily_log_copy(text, uuid, uuid, date, smallint)
from public, anon, authenticated;
grant execute on function public.daily_log_copy(text, uuid, uuid, date, smallint) to service_role;

comment on function public.care_streak_days(uuid, date) is
    'Consecutive days ending on p_through on which every pet of the user had at least 2 of 3 daily checks.';

commit;
