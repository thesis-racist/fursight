begin;

-- Narrow actionable push leads to due-today and overdue only.
-- Dashboard keeps the full view; FCM stays call-to-action.
alter table public.notification_preferences
    alter column reminder_days_before
    set default array[1, 0]::smallint[];

update public.notification_preferences
set reminder_days_before = array[1, 0]::smallint[]
where reminder_days_before = array[7, 1, 0]::smallint[];

commit;
