begin;

alter table public.notifications
    alter column pet_id drop not null,
    alter column medical_record_id drop not null,
    alter column due_on drop not null,
    alter column lead_days drop not null;

alter table public.notifications
    drop constraint notifications_type_check;

alter table public.notifications
    add constraint notifications_type_check
    check (notification_type in ('MEDICAL_DUE', 'DAILY_LOG', 'PASSWORD_CHANGED'));

alter table public.notifications
    add constraint notifications_required_fields_check
    check (
        (notification_type = 'MEDICAL_DUE' and pet_id is not null
            and medical_record_id is not null and due_on is not null
            and lead_days is not null)
        or (notification_type = 'DAILY_LOG' and pet_id is not null
            and medical_record_id is null and due_on is not null
            and lead_days is not null and lead_days in (0, 1))
        or (notification_type = 'PASSWORD_CHANGED' and pet_id is null
            and medical_record_id is null and due_on is null
            and lead_days is null)
    );

create or replace function public.notify_password_changed()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.notifications (
        user_id,
        notification_type,
        title,
        message
    ) values (
        new.id,
        'PASSWORD_CHANGED',
        'Password changed',
        'Your FurSight account password was changed. If this was not you, reset your password.'
    );
    return new;
end;
$$;

revoke all privileges on function public.notify_password_changed()
from public, anon, authenticated;

create trigger on_auth_password_changed_notification
after update of encrypted_password on auth.users
for each row
when (old.encrypted_password is distinct from new.encrypted_password)
execute function public.notify_password_changed();

create or replace function public.cleanup_notifications_for_preference_change()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    if not new.notifications_enabled
       or not new.reminders_enabled
       or new.time_zone is distinct from old.time_zone
    then
        delete from public.notifications
        where user_id = new.user_id
          and notification_type in ('MEDICAL_DUE', 'DAILY_LOG');
    elsif new.reminder_days_before is distinct from old.reminder_days_before
    then
        delete from public.notifications
        where user_id = new.user_id
          and notification_type = 'MEDICAL_DUE'
          and not (lead_days = any(new.reminder_days_before));
    end if;
    return new;
end;
$$;

commit;
