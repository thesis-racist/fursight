-- Completes the Care Passport: health history (illness, checkup, medication, lab result,
-- surgery) on medical_records, and ongoing special conditions in a new pet_conditions table.
--
-- Additive only: one new allowed record type, two nullable columns, one new table.
begin;

-- Past checkups get their own type. VET_VISIT rows are scheduled appointments created by
-- the Calendar; keeping them apart stops a removed calendar date from deleting a checkup.
alter table public.medical_records
    drop constraint medical_records_type_check;

alter table public.medical_records
    add constraint medical_records_type_check
        check (
            record_type in (
                'VACCINATION',
                'DEWORMING',
                'VET_VISIT',
                'CHECKUP',
                'DIAGNOSIS',
                'PRESCRIPTION',
                'LAB_RESULT',
                'SURGERY',
                'OTHER'
            )
        );

-- An illness (or a medication course) is ongoing until it is marked resolved.
alter table public.medical_records
    add column status text,
    add column resolved_on date;

alter table public.medical_records
    add constraint medical_records_status_check
        check (status is null or status in ('ONGOING', 'RESOLVED')),
    add constraint medical_records_resolved_on_check
        check (
            resolved_on is null
            or (status = 'RESOLVED' and resolved_on >= occurred_on)
        );

-- Special conditions: ongoing facts about a pet rather than dated events.
create table public.pet_conditions (
    id uuid not null default gen_random_uuid(),
    user_id uuid not null default auth.uid(),
    pet_id uuid not null,
    category text not null,
    name text not null,
    severity text,
    since_on date,
    status text not null default 'ACTIVE',
    avoid text not null default '',
    notes text not null default '',
    -- The owner approved sharing conditions with FurSight AI by default (2026-11-12); each
    -- condition can be switched off. Illness history is never shared.
    share_with_ai boolean not null default true,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    constraint pet_conditions_pkey
        primary key (id),
    constraint pet_conditions_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint pet_conditions_pet_owner_fkey
        foreign key (pet_id, user_id)
        references public.pets(id, user_id)
        on delete cascade,
    constraint pet_conditions_category_check
        check (category in ('ALLERGY', 'CHRONIC', 'DIET', 'MOBILITY', 'BEHAVIOUR', 'OTHER')),
    constraint pet_conditions_name_check
        check (char_length(btrim(name)) between 1 and 120),
    constraint pet_conditions_severity_check
        check (severity is null or severity in ('MILD', 'MODERATE', 'SEVERE')),
    constraint pet_conditions_status_check
        check (status in ('ACTIVE', 'RESOLVED')),
    constraint pet_conditions_avoid_check
        check (char_length(avoid) <= 500),
    constraint pet_conditions_notes_check
        check (char_length(notes) <= 2000)
);

alter table public.pet_conditions
    enable row level security;

revoke all privileges
on table public.pet_conditions
from public, anon, authenticated;

grant select, insert, update, delete
on table public.pet_conditions
to authenticated;

grant all privileges
on table public.pet_conditions
to service_role;

create policy pet_conditions_select_own
on public.pet_conditions
for select
to authenticated
using ((select auth.uid()) = user_id);

create policy pet_conditions_insert_own
on public.pet_conditions
for insert
to authenticated
with check ((select auth.uid()) = user_id);

create policy pet_conditions_update_own
on public.pet_conditions
for update
to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create policy pet_conditions_delete_own
on public.pet_conditions
for delete
to authenticated
using ((select auth.uid()) = user_id);

create index pet_conditions_pet_idx
on public.pet_conditions (pet_id, status);

create trigger update_pet_conditions_updated_at
before update on public.pet_conditions
for each row
execute function public.update_updated_at_column();

commit;
