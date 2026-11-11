-- Thumbs up / down on FurSight AI replies.
--
-- One rating per assistant message, owned by the user who received it. Rows hold only
-- the rating: no message text, notes or pet data, so feedback never duplicates content.
-- Deleting a message, conversation or account cascades to its feedback.

create table public.chat_message_feedback (
    message_id uuid not null,
    user_id uuid not null default auth.uid(),
    rating text not null,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    constraint chat_message_feedback_pkey
        primary key (message_id),
    constraint chat_message_feedback_message_fkey
        foreign key (message_id)
        references public.chat_messages(id)
        on delete cascade,
    constraint chat_message_feedback_user_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint chat_message_feedback_rating_check
        check (rating in ('POSITIVE', 'NEGATIVE'))
);

alter table public.chat_message_feedback
    enable row level security;

revoke all privileges
on table public.chat_message_feedback
from public, anon, authenticated;

grant select, insert, delete
on table public.chat_message_feedback
to authenticated;

grant update (rating)
on table public.chat_message_feedback
to authenticated;

grant all privileges
on table public.chat_message_feedback
to service_role;

create policy chat_message_feedback_select_own
on public.chat_message_feedback
for select
to authenticated
using ((select auth.uid()) = user_id);

-- A rating may only be placed on an assistant message the caller owns.
create policy chat_message_feedback_insert_own
on public.chat_message_feedback
for insert
to authenticated
with check (
    (select auth.uid()) = user_id
    and exists (
        select 1
        from public.chat_messages message
        where message.id = message_id
          and message.user_id = (select auth.uid())
          and message.role = 'ASSISTANT'
    )
);

create policy chat_message_feedback_update_own
on public.chat_message_feedback
for update
to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create policy chat_message_feedback_delete_own
on public.chat_message_feedback
for delete
to authenticated
using ((select auth.uid()) = user_id);

create index chat_message_feedback_user_idx
on public.chat_message_feedback (user_id);

create trigger update_chat_message_feedback_updated_at
before update on public.chat_message_feedback
for each row
execute function public.update_updated_at_column();
