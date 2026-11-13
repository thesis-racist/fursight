-- Why a FurSight AI reply was not helpful (owner decision, 2026-11-13).
--
-- Add-only: one optional reason code on a thumbs-down. No free text is stored, so feedback
-- still never duplicates message content, notes or pet data. Existing rows keep a null reason.

alter table public.chat_message_feedback
    add column reason text;

alter table public.chat_message_feedback
    add constraint chat_message_feedback_reason_check
    check (reason is null or reason in ('INACCURATE', 'NOT_ABOUT_MY_PET', 'TOO_LONG', 'NOT_HELPFUL'));

-- A reason only explains a thumbs-down; a thumbs-up never carries one.
alter table public.chat_message_feedback
    add constraint chat_message_feedback_reason_negative_check
    check (reason is null or rating = 'NEGATIVE');

-- Owners may set the reason on their own rows; the existing update policy already limits
-- updates to the caller's rows.
grant update (reason)
on table public.chat_message_feedback
to authenticated;
