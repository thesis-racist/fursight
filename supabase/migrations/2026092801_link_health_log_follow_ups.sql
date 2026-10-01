begin;

alter table public.health_logs
    add column responds_to_log_id uuid;

alter table public.health_logs
    add constraint health_logs_id_pet_user_type_unique
        unique (id, pet_id, user_id, log_type);

alter table public.health_logs
    add constraint health_logs_response_not_self_check
        check (responds_to_log_id is null or responds_to_log_id <> id);

alter table public.health_logs
    add constraint health_logs_response_same_pet_type_fkey
        foreign key (responds_to_log_id, pet_id, user_id, log_type)
        references public.health_logs (id, pet_id, user_id, log_type)
        on delete set null (responds_to_log_id);

create index health_logs_response_idx
    on public.health_logs (responds_to_log_id)
    where responds_to_log_id is not null;

commit;
