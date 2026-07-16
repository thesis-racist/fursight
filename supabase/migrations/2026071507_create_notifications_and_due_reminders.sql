begin;

create extension if not exists pg_cron;

create table public.notification_preferences (
    user_id uuid not null,
    notifications_enabled boolean not null default true,
    reminders_enabled boolean not null default true,
    reminder_days_before smallint[] not null
        default array[7, 1, 0]::smallint[],
    time_zone text not null default 'Asia/Manila',
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    constraint notification_preferences_pkey
        primary key (user_id),
    constraint notification_preferences_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint notification_preferences_days_check
        check (
            cardinality(reminder_days_before) between 1 and 5
            and array_position(reminder_days_before, null) is null
            and reminder_days_before <@ array[
                0, 1, 2, 3, 4, 5, 6, 7, 8, 9,
                10, 11, 12, 13, 14, 15, 16, 17, 18, 19,
                20, 21, 22, 23, 24, 25, 26, 27, 28, 29,
                30
            ]::smallint[]
        ),
    constraint notification_preferences_time_zone_length_check
        check (
            char_length(btrim(time_zone)) between 1 and 100
        )
);

alter table public.notification_preferences
    enable row level security;

revoke all privileges
on table public.notification_preferences
from public, anon, authenticated;

grant select
on table public.notification_preferences
to authenticated;

grant update (
    notifications_enabled,
    reminders_enabled,
    reminder_days_before,
    time_zone
)
on table public.notification_preferences
to authenticated;

grant all privileges
on table public.notification_preferences
to service_role;

create policy notification_preferences_select_own
on public.notification_preferences
for select
to authenticated
using ((select auth.uid()) = user_id);

create policy notification_preferences_update_own
on public.notification_preferences
for update
to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create or replace function
public.validate_notification_preference_time_zone()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.time_zone := btrim(new.time_zone);

    if not exists (
        select 1
        from pg_catalog.pg_timezone_names
        where name = new.time_zone
    ) then
        raise exception 'Invalid notification time zone'
            using errcode = '23514';
    end if;

    return new;
end;
$$;

revoke all privileges
on function public.validate_notification_preference_time_zone()
from public, anon, authenticated, service_role;

create trigger validate_notification_preference_time_zone
before insert or update of time_zone
on public.notification_preferences
for each row
execute function
public.validate_notification_preference_time_zone();

create trigger update_notification_preferences_updated_at
before update on public.notification_preferences
for each row
execute function public.update_updated_at_column();

create or replace function
public.handle_new_notification_preferences()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.notification_preferences (
        user_id
    )
    values (
        new.id
    )
    on conflict (user_id) do nothing;

    return new;
end;
$$;

revoke all privileges
on function public.handle_new_notification_preferences()
from public, anon, authenticated, service_role;

drop trigger if exists
on_auth_user_created_notification_preferences
on auth.users;

create trigger on_auth_user_created_notification_preferences
after insert on auth.users
for each row
execute function
public.handle_new_notification_preferences();

insert into public.notification_preferences (
    user_id
)
select id
from auth.users
on conflict (user_id) do nothing;

create table public.notifications (
    id uuid not null default gen_random_uuid(),
    user_id uuid not null,
    pet_id uuid not null,
    medical_record_id uuid not null,
    notification_type text not null,
    title text not null,
    message text not null,
    due_on date not null,
    lead_days smallint not null,
    read_at timestamp with time zone,
    dismissed_at timestamp with time zone,
    created_at timestamp with time zone not null default now(),
    constraint notifications_pkey
        primary key (id),
    constraint notifications_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint notifications_medical_record_owner_fkey
        foreign key (
            medical_record_id,
            user_id,
            pet_id
        )
        references public.medical_records (
            id,
            user_id,
            pet_id
        )
        on delete cascade,
    constraint notifications_medical_due_key
        unique (
            user_id,
            medical_record_id,
            due_on,
            lead_days,
            notification_type
        ),
    constraint notifications_type_check
        check (
            notification_type = 'MEDICAL_DUE'
        ),
    constraint notifications_title_check
        check (
            char_length(btrim(title)) between 1 and 120
        ),
    constraint notifications_message_check
        check (
            char_length(btrim(message)) between 1 and 500
        ),
    constraint notifications_lead_days_check
        check (
            lead_days between 0 and 30
        )
);

alter table public.notifications
    enable row level security;

revoke all privileges
on table public.notifications
from public, anon, authenticated;

grant select
on table public.notifications
to authenticated;

grant update (
    read_at,
    dismissed_at
)
on table public.notifications
to authenticated;

grant all privileges
on table public.notifications
to service_role;

create policy notifications_select_own
on public.notifications
for select
to authenticated
using ((select auth.uid()) = user_id);

create policy notifications_update_own
on public.notifications
for update
to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create index notifications_user_active_created_idx
on public.notifications (
    user_id,
    created_at desc
)
where dismissed_at is null;

create index notifications_user_due_idx
on public.notifications (
    user_id,
    due_on,
    lead_days
);

create index notifications_medical_record_idx
on public.notifications (
    medical_record_id,
    created_at desc
);

create or replace function
public.cleanup_notifications_for_preference_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if not new.notifications_enabled
       or not new.reminders_enabled
       or new.time_zone is distinct from old.time_zone
    then
        delete from public.notifications
        where user_id = new.user_id;
    elsif new.reminder_days_before is distinct from
        old.reminder_days_before
    then
        delete from public.notifications
        where user_id = new.user_id
          and not (
              lead_days = any(new.reminder_days_before)
          );
    end if;

    return new;
end;
$$;

revoke all privileges
on function public.cleanup_notifications_for_preference_change()
from public, anon, authenticated, service_role;

create trigger cleanup_notifications_for_preference_change
after update of
    notifications_enabled,
    reminders_enabled,
    reminder_days_before,
    time_zone
on public.notification_preferences
for each row
execute function
public.cleanup_notifications_for_preference_change();

create or replace function
public.cleanup_notifications_for_medical_due_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if new.next_due_on is distinct from old.next_due_on then
        delete from public.notifications
        where medical_record_id = new.id;
    end if;

    return new;
end;
$$;

revoke all privileges
on function public.cleanup_notifications_for_medical_due_change()
from public, anon, authenticated, service_role;

create trigger cleanup_notifications_for_medical_due_change
after update of next_due_on
on public.medical_records
for each row
execute function
public.cleanup_notifications_for_medical_due_change();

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
        case record.record_type
            when 'VACCINATION' then 'Vaccination reminder'
            when 'DEWORMING' then 'Deworming reminder'
            when 'VET_VISIT' then 'Veterinary visit reminder'
            when 'PRESCRIPTION' then 'Prescription reminder'
            when 'LAB_RESULT' then 'Lab follow-up reminder'
            else 'Medical reminder due'
        end,
        'A pet medical reminder is due on '
            || to_char(record.next_due_on, 'YYYY-MM-DD')
            || '.',
        record.next_due_on,
        reminder.lead_days
    from public.medical_records as record
    join public.notification_preferences as preference
      on preference.user_id = record.user_id
    cross join lateral (
        select distinct value::smallint as lead_days
        from unnest(
            preference.reminder_days_before
        ) as reminder_day(value)
    ) as reminder
    where preference.notifications_enabled
      and preference.reminders_enabled
      and record.next_due_on is not null
      and record.next_due_on =
          (
              p_run_at at time zone
                  preference.time_zone
          )::date
          + reminder.lead_days::integer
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

select cron.schedule(
    'fursight-generate-due-medical-reminders',
    '5 * * * *',
    'select public.generate_due_medical_reminders(now());'
);

comment on table public.notification_preferences is
    'Authenticated user-owned in-app notification and due-reminder preferences.';

comment on table public.notifications is
    'Durable user-owned in-app notifications generated from medical due dates.';

comment on function public.generate_due_medical_reminders(
    timestamp with time zone
) is
    'Creates deduplicated medical due reminders using each user time zone and lead-day preferences.';

commit;
