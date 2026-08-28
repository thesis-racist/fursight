begin;

create index if not exists ai_rate_limits_window_start_idx
on public.ai_rate_limits (window_start);

create index if not exists vet_search_rate_limits_window_start_idx
on public.vet_search_rate_limits (window_start);

create or replace function fursight_private.cleanup_expired_rate_limit_counters()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_cutoff timestamp with time zone :=
        date_trunc('hour', now()) - interval '7 days';
    v_ai_deleted bigint;
    v_vet_deleted bigint;
begin
    delete from public.ai_rate_limits
    where window_start < v_cutoff;

    get diagnostics v_ai_deleted = row_count;

    delete from public.vet_search_rate_limits
    where window_start < v_cutoff;

    get diagnostics v_vet_deleted = row_count;

    return jsonb_build_object(
        'cutoff', v_cutoff,
        'ai_deleted', v_ai_deleted,
        'vet_deleted', v_vet_deleted
    );
end;
$$;

revoke all privileges
on function fursight_private.cleanup_expired_rate_limit_counters()
from public, anon, authenticated, service_role;

select cron.schedule(
    'fursight-cleanup-rate-limit-counters',
    '17 3 * * *',
    'select fursight_private.cleanup_expired_rate_limit_counters();'
);

comment on function fursight_private.cleanup_expired_rate_limit_counters() is
    'Deletes AI and veterinary-search hourly quota counters older than seven days.';

commit;
