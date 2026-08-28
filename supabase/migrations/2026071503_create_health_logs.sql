begin;

do $$
begin
    if not exists (
        select 1
        from pg_constraint
        where conrelid = 'public.pets'::regclass
          and conname = 'pets_id_user_id_key'
    ) then
        alter table public.pets
            add constraint pets_id_user_id_key
            unique (id, user_id);
    end if;
end
$$;

revoke all privileges
on table public.pets
from public, anon, authenticated;

grant select, insert, update, delete
on table public.pets
to authenticated;

grant all privileges
on table public.pets
to service_role;

drop policy if exists "Users can only view their own pets"
on public.pets;

drop policy if exists "Users can only insert their own pets"
on public.pets;

drop policy if exists "Users can only update their own pets"
on public.pets;

drop policy if exists "Users can only delete their own pets"
on public.pets;

drop policy if exists pets_select_own
on public.pets;

drop policy if exists pets_insert_own
on public.pets;

drop policy if exists pets_update_own
on public.pets;

drop policy if exists pets_delete_own
on public.pets;

create policy pets_select_own
on public.pets
for select
to authenticated
using ((select auth.uid()) = user_id);

create policy pets_insert_own
on public.pets
for insert
to authenticated
with check ((select auth.uid()) = user_id);

create policy pets_update_own
on public.pets
for update
to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create policy pets_delete_own
on public.pets
for delete
to authenticated
using ((select auth.uid()) = user_id);

create table public.health_logs (
    id uuid not null default gen_random_uuid(),
    user_id uuid not null,
    pet_id uuid not null,
    logged_on date not null,
    log_type text not null,
    category_code text,
    numeric_value numeric(10, 2),
    unit text,
    note text not null default '',
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    constraint health_logs_pkey
        primary key (id),
    constraint health_logs_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint health_logs_pet_owner_fkey
        foreign key (pet_id, user_id)
        references public.pets(id, user_id)
        on delete cascade,
    constraint health_logs_log_type_check
        check (
            log_type in (
                'APPETITE',
                'STOOL',
                'ENERGY',
                'WEIGHT',
                'VACCINE',
                'DEWORM',
                'NOTES'
            )
        ),
    constraint health_logs_note_length_check
        check (char_length(note) <= 2000),
    constraint health_logs_value_shape_check
        check (
            (
                (
                    log_type = 'APPETITE'
                    and category_code in (
                        'VERY_POOR',
                        'LOW',
                        'NORMAL',
                        'GOOD',
                        'VERY_GOOD'
                    )
                    and numeric_value between 1 and 5
                    and unit is null
                )
                or
                (
                    log_type = 'ENERGY'
                    and category_code in (
                        'JOY',
                        'FEAR',
                        'ANGER',
                        'ANXIETY',
                        'LOVE'
                    )
                    and numeric_value is null
                    and unit is null
                )
                or
                (
                    log_type = 'STOOL'
                    and category_code in (
                        'NORMAL',
                        'SOFT',
                        'LOOSE',
                        'DIARRHEA',
                        'HARD',
                        'BLOOD_PRESENT',
                        'MUCUS_PRESENT'
                    )
                    and numeric_value is null
                    and unit is null
                )
                or
                (
                    log_type = 'WEIGHT'
                    and category_code is null
                    and numeric_value > 0
                    and unit = 'kg'
                )
                or
                (
                    log_type in (
                        'VACCINE',
                        'DEWORM',
                        'NOTES'
                    )
                    and category_code is null
                    and numeric_value is null
                    and unit is null
                )
            ) is true
        )
);

alter table public.health_logs
    enable row level security;

revoke all privileges
on table public.health_logs
from public, anon, authenticated;

grant select, insert, update, delete
on table public.health_logs
to authenticated;

grant all privileges
on table public.health_logs
to service_role;

create policy health_logs_select_own
on public.health_logs
for select
to authenticated
using ((select auth.uid()) = user_id);

create policy health_logs_insert_own
on public.health_logs
for insert
to authenticated
with check ((select auth.uid()) = user_id);

create policy health_logs_update_own
on public.health_logs
for update
to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create policy health_logs_delete_own
on public.health_logs
for delete
to authenticated
using ((select auth.uid()) = user_id);

create index health_logs_user_logged_on_created_at_idx
on public.health_logs (
    user_id,
    logged_on desc,
    created_at desc
);

create index health_logs_pet_logged_on_created_at_idx
on public.health_logs (
    pet_id,
    logged_on desc,
    created_at desc
);

create index health_logs_pet_type_logged_on_idx
on public.health_logs (
    pet_id,
    log_type,
    logged_on desc
);

create trigger update_health_logs_updated_at
before update on public.health_logs
for each row
execute function public.update_updated_at_column();

commit;
