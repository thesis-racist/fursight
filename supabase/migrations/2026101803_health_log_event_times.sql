begin;

alter table public.health_logs
    add column if not exists logged_at_time time without time zone;

alter table public.health_logs
    drop constraint if exists health_logs_logged_at_time_type_check;

alter table public.health_logs
    add constraint health_logs_logged_at_time_type_check
    check (logged_at_time is null or log_type = 'NOTES');

comment on column public.health_logs.logged_at_time is
    'User-selected local time for notes added from the calendar.';

commit;
