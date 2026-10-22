begin;

-- 2026101802 ran both jobs every minute. On the Nano compute tier that cadence
-- saturated Postgres on 2026-10-19 (02:00-09:40 PHT): runs piled up behind
-- statement and job-startup timeouts and starved Auth until a project restart.
-- Due-time checks use `local time >= next_due_time`, so a five-minute cadence
-- delivers timed reminders at most five minutes late and never skips one.
-- The hosted project was set to this schedule manually; this records it.

select cron.schedule(
    'fursight-generate-due-medical-reminders',
    '*/5 * * * *',
    'select public.generate_due_medical_reminders(now());'
);

select cron.schedule(
    'fursight-dispatch-push-notifications',
    '*/5 * * * *',
    'select public.invoke_push_dispatch();'
);

commit;
