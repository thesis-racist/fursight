begin;

-- Personalize reminder copy to match dashboard style:
-- pet name in the title, "due today"/friendly dates in the body.
-- Security rules unchanged: no notes, providers, filenames, or paths.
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
        left(
            case
                when reminder.run_date = record.next_due_on
                    then pet.name || ' has care due today'
                when record.next_due_on < reminder.run_date
                    then pet.name || '''s care is overdue'
                else pet.name || ' care coming up'
            end,
            120
        ),
        left(
            case
                when reminder.run_date = record.next_due_on
                    then record.title || ' is due today.'
                when record.next_due_on < reminder.run_date
                    then record.title || ' was due on '
                        || to_char(record.next_due_on, 'Mon FMDD') || '.'
                else record.title || ' is due on '
                    || to_char(record.next_due_on, 'Mon FMDD') || '.'
            end,
            500
        ),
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

commit;