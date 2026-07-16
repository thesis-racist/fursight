begin;

create table public.vet_search_rate_limits (
    user_id uuid not null,
    window_start timestamp with time zone not null,
    request_count integer not null,
    constraint vet_search_rate_limits_pkey
        primary key (user_id, window_start),
    constraint vet_search_rate_limits_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint vet_search_rate_limits_request_count_check
        check (request_count > 0)
);

alter table public.vet_search_rate_limits
    enable row level security;

revoke all privileges
on table public.vet_search_rate_limits
from public, anon, authenticated;

grant all privileges
on table public.vet_search_rate_limits
to service_role;

create or replace function public.consume_vet_search_quota(
    p_user_id uuid,
    p_limit integer
)
returns boolean
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_window_start timestamp with time zone :=
        date_trunc('hour', now());
    v_allowed boolean;
begin
    if p_user_id is null
       or p_limit is null
       or p_limit < 1
    then
        return false;
    end if;

    insert into public.vet_search_rate_limits (
        user_id,
        window_start,
        request_count
    )
    values (
        p_user_id,
        v_window_start,
        1
    )
    on conflict (user_id, window_start)
    do update
    set request_count =
        public.vet_search_rate_limits.request_count + 1
    where
        public.vet_search_rate_limits.request_count
        < p_limit
    returning true
    into v_allowed;

    return coalesce(v_allowed, false);
end;
$$;

revoke all privileges
on function public.consume_vet_search_quota(
    uuid,
    integer
)
from public, anon, authenticated, service_role;

grant execute
on function public.consume_vet_search_quota(
    uuid,
    integer
)
to service_role;

comment on table public.vet_search_rate_limits is
    'Hourly authenticated-user quota counters for veterinary clinic searches.';

comment on function public.consume_vet_search_quota(
    uuid,
    integer
) is
    'Atomically consumes one veterinary clinic search for the current UTC hour.';

commit;
