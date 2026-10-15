begin;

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
        raise exception 'Sign in to update scheduled care'
            using errcode = '28000';
    end if;

    if p_record_id is null or p_expected_due_on is null or p_logged_on is null then
        raise exception 'Scheduled care and dates are required'
            using errcode = '22023';
    end if;

    if p_outcome is null or char_length(btrim(p_outcome)) not between 1 and 1200 then
        raise exception 'An outcome of 1 to 1200 characters is required'
            using errcode = '22023';
    end if;

    if p_action = 'COMPLETED' then
        if p_next_due_on is not null then
            raise exception 'Completed care cannot have a new due date'
                using errcode = '22023';
        end if;
    elsif p_action = 'RESCHEDULED' then
        if p_next_due_on is null or p_next_due_on < p_logged_on then
            raise exception 'Choose a new care date from today onward'
                using errcode = '22023';
        end if;
    else
        raise exception 'Unsupported care update'
            using errcode = '22023';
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
        raise exception 'This scheduled care item is no longer available'
            using errcode = 'P0002';
    end if;

    if v_record.next_due_on <> p_expected_due_on then
        raise exception 'The scheduled date changed. Refresh and try again'
            using errcode = '40001';
    end if;

    v_note := 'Care follow-up: ' || v_record.title
        || E'\nScheduled: ' || v_record.next_due_on::text
        || E'\n' || case p_action
            when 'COMPLETED' then 'Completed on ' || p_logged_on::text
            else 'Not done; rescheduled to ' || p_next_due_on::text
        end
        || E'\nOutcome: ' || btrim(p_outcome);

    if char_length(v_note) > 2000 then
        raise exception 'Care update is too long'
            using errcode = '22023';
    end if;

    insert into public.health_logs (
        user_id, pet_id, logged_on, log_type, note
    ) values (
        v_record.user_id, v_record.pet_id, p_logged_on, 'NOTES', v_note
    ) returning id into v_log_id;

    update public.medical_records
    set next_due_on = case
        when p_action = 'COMPLETED' then null
        else p_next_due_on
    end
    where id = v_record.id
      and user_id = v_record.user_id;

    return v_log_id;
end;
$$;

revoke all privileges
on function public.record_scheduled_care_outcome(uuid, text, text, date, date, date)
from public, anon;

grant execute
on function public.record_scheduled_care_outcome(uuid, text, text, date, date, date)
to authenticated;

commit;
