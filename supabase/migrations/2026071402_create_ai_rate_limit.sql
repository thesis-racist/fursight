-- Server-side hourly AI quota used only by the authenticated Edge Function.

create table if not exists public.ai_rate_limits (
    user_id uuid not null references auth.users(id) on delete cascade,
    window_start timestamptz not null,
    request_count integer not null check (request_count > 0),
    primary key (user_id, window_start)
);

alter table public.ai_rate_limits enable row level security;

revoke all on table public.ai_rate_limits from public, anon, authenticated;

create or replace function public.consume_ai_quota(
    p_user_id uuid,
    p_limit integer
)
returns boolean
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
declare
    v_window_start timestamptz := date_trunc('hour', now());
    v_allowed boolean;
begin
    if p_user_id is null or p_limit is null or p_limit < 1 then
        return false;
    end if;

    insert into public.ai_rate_limits (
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
        public.ai_rate_limits.request_count + 1
    where public.ai_rate_limits.request_count < p_limit
    returning true into v_allowed;

    return coalesce(v_allowed, false);
end;
$$;

revoke all on function public.consume_ai_quota(uuid, integer)
    from public, anon, authenticated;

grant execute on function public.consume_ai_quota(uuid, integer)
    to service_role;

comment on table public.ai_rate_limits is
    'Hourly authenticated-user quota counters for AI Edge Function requests.';

comment on function public.consume_ai_quota(uuid, integer) is
    'Atomically consumes one AI request for the current UTC hour.';
