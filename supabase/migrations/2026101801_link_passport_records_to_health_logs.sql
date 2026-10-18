begin;

alter table public.health_logs
    add column medical_record_id uuid;

alter table public.health_logs
    add constraint health_logs_medical_record_owner_fkey
        foreign key (medical_record_id, user_id, pet_id)
        references public.medical_records (id, user_id, pet_id)
        on delete cascade;

create unique index health_logs_medical_record_id_uidx
on public.health_logs (medical_record_id)
where medical_record_id is not null;

with ranked_logs as (
    select
        id,
        user_id,
        pet_id,
        logged_on,
        log_type,
        note,
        row_number() over (
            partition by user_id, pet_id, logged_on, log_type, note
            order by created_at, id
        ) as occurrence
    from public.health_logs
    where medical_record_id is null
      and log_type in ('VACCINE', 'DEWORM')
),
ranked_records as (
    select
        id,
        user_id,
        pet_id,
        occurred_on,
        record_type,
        title,
        row_number() over (
            partition by user_id, pet_id, occurred_on, record_type, title
            order by created_at, id
        ) as occurrence
    from public.medical_records
    where record_type in ('VACCINATION', 'DEWORMING')
),
matches as (
    select logs.id as log_id, records.id as record_id
    from ranked_logs as logs
    join ranked_records as records
      on records.user_id = logs.user_id
     and records.pet_id = logs.pet_id
     and records.occurred_on = logs.logged_on
     and records.occurrence = logs.occurrence
     and (
        (records.record_type = 'VACCINATION'
            and logs.log_type = 'VACCINE'
            and logs.note = records.title || ' given')
        or
        (records.record_type = 'DEWORMING'
            and logs.log_type = 'DEWORM'
            and logs.note = case
                when records.title = 'Deworming' then 'Deworming recorded'
                else 'Deworming recorded: ' || records.title
            end)
     )
)
update public.health_logs as logs
set medical_record_id = matches.record_id
from matches
where logs.id = matches.log_id;

commit;
