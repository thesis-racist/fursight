begin;

create table public.chat_conversations (
    id uuid not null default gen_random_uuid(),
    user_id uuid not null,
    title text not null,
    created_at timestamp with time zone not null default now(),
    updated_at timestamp with time zone not null default now(),
    last_message_at timestamp with time zone not null default now(),
    constraint chat_conversations_pkey
        primary key (id),
    constraint chat_conversations_id_user_id_key
        unique (id, user_id),
    constraint chat_conversations_user_id_fkey
        foreign key (user_id)
        references auth.users(id)
        on delete cascade,
    constraint chat_conversations_title_check
        check (
            char_length(btrim(title))
            between 1 and 120
        )
);

alter table public.chat_conversations
    enable row level security;

revoke all privileges
on table public.chat_conversations
from public, anon, authenticated;

grant select, delete
on table public.chat_conversations
to authenticated;

grant update (title)
on table public.chat_conversations
to authenticated;

grant all privileges
on table public.chat_conversations
to service_role;

create policy chat_conversations_select_own
on public.chat_conversations
for select
to authenticated
using ((select auth.uid()) = user_id);

create policy chat_conversations_update_own
on public.chat_conversations
for update
to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

create policy chat_conversations_delete_own
on public.chat_conversations
for delete
to authenticated
using ((select auth.uid()) = user_id);

create index chat_conversations_user_last_message_idx
on public.chat_conversations (
    user_id,
    last_message_at desc,
    created_at desc
);

create trigger update_chat_conversations_updated_at
before update on public.chat_conversations
for each row
execute function public.update_updated_at_column();

create table public.chat_messages (
    id uuid not null default gen_random_uuid(),
    conversation_id uuid not null,
    user_id uuid not null,
    exchange_id uuid not null,
    role text not null,
    content text not null,
    context_pet_ids uuid[] not null default '{}'::uuid[],
    provider_model text,
    created_at timestamp with time zone not null default now(),
    constraint chat_messages_pkey
        primary key (id),
    constraint chat_messages_exchange_role_key
        unique (user_id, exchange_id, role),
    constraint chat_messages_conversation_owner_fkey
        foreign key (conversation_id, user_id)
        references public.chat_conversations(id, user_id)
        on delete cascade,
    constraint chat_messages_role_check
        check (
            role in (
                'USER',
                'ASSISTANT'
            )
        ),
    constraint chat_messages_content_check
        check (
            (
                role = 'USER'
                and char_length(btrim(content))
                    between 1 and 1000
            )
            or
            (
                role = 'ASSISTANT'
                and char_length(btrim(content))
                    between 1 and 8000
            )
        ),
    constraint chat_messages_context_pet_ids_check
        check (
            cardinality(context_pet_ids) <= 20
            and array_position(
                context_pet_ids,
                null
            ) is null
        ),
    constraint chat_messages_provider_model_check
        check (
            (
                role = 'USER'
                and provider_model is null
            )
            or
            (
                role = 'ASSISTANT'
                and char_length(
                    btrim(provider_model)
                ) between 1 and 200
            )
        )
);

alter table public.chat_messages
    enable row level security;

revoke all privileges
on table public.chat_messages
from public, anon, authenticated;

grant select
on table public.chat_messages
to authenticated;

grant all privileges
on table public.chat_messages
to service_role;

create policy chat_messages_select_own
on public.chat_messages
for select
to authenticated
using ((select auth.uid()) = user_id);

create index chat_messages_conversation_created_idx
on public.chat_messages (
    conversation_id,
    created_at,
    id
);

create index chat_messages_user_created_idx
on public.chat_messages (
    user_id,
    created_at desc
);

create or replace function public.persist_chat_exchange(
    p_user_id uuid,
    p_conversation_id uuid,
    p_exchange_id uuid,
    p_context_pet_ids uuid[],
    p_user_message text,
    p_assistant_message text,
    p_provider_model text
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_conversation_id uuid;
    v_existing_user_message text;
    v_context_pet_ids uuid[];
    v_last_message_at timestamp with time zone;
    v_user_created_at timestamp with time zone;
    v_assistant_created_at timestamp with time zone;
    v_title text;
begin
    if p_user_id is null
       or p_exchange_id is null
    then
        raise exception
            'User and exchange identifiers are required'
            using errcode = '22023';
    end if;

    p_user_message := btrim(
        coalesce(p_user_message, '')
    );

    p_assistant_message := btrim(
        coalesce(p_assistant_message, '')
    );

    p_provider_model := btrim(
        coalesce(p_provider_model, '')
    );

    if char_length(p_user_message)
        not between 1 and 1000
    then
        raise exception
            'Invalid user message'
            using errcode = '22023';
    end if;

    if char_length(p_assistant_message)
        not between 1 and 8000
    then
        raise exception
            'Invalid assistant message'
            using errcode = '22023';
    end if;

    if char_length(p_provider_model)
        not between 1 and 200
    then
        raise exception
            'Invalid provider model'
            using errcode = '22023';
    end if;

    if array_position(
        coalesce(
            p_context_pet_ids,
            '{}'::uuid[]
        ),
        null
    ) is not null
    then
        raise exception
            'Pet context cannot contain null identifiers'
            using errcode = '22023';
    end if;

    select coalesce(
        array_agg(
            pet_id
            order by pet_id
        ),
        '{}'::uuid[]
    )
    into v_context_pet_ids
    from (
        select distinct pet_id
        from unnest(
            coalesce(
                p_context_pet_ids,
                '{}'::uuid[]
            )
        ) as normalized(pet_id)
    ) normalized_pet_ids;

    if cardinality(v_context_pet_ids) > 20 then
        raise exception
            'Too many pets in chat context'
            using errcode = '22023';
    end if;

    if exists (
        select 1
        from unnest(v_context_pet_ids)
            as requested(requested_pet_id)
        where not exists (
            select 1
            from public.pets
            where id = requested.requested_pet_id
              and user_id = p_user_id
        )
    ) then
        raise exception
            'Pet context is not owned by the user'
            using errcode = '42501';
    end if;

    select
        conversation_id,
        content
    into
        v_conversation_id,
        v_existing_user_message
    from public.chat_messages
    where user_id = p_user_id
      and exchange_id = p_exchange_id
      and role = 'USER';

    if found then
        if v_existing_user_message <>
            p_user_message
        then
            raise exception
                'Exchange identifier was already used'
                using errcode = '22023';
        end if;

        return v_conversation_id;
    end if;

    if p_conversation_id is null then
        v_title := left(
            regexp_replace(
                p_user_message,
                '[[:space:]]+',
                ' ',
                'g'
            ),
            120
        );

        insert into public.chat_conversations (
            user_id,
            title
        )
        values (
            p_user_id,
            v_title
        )
        returning
            id,
            last_message_at
        into
            v_conversation_id,
            v_last_message_at;
    else
        select
            id,
            last_message_at
        into
            v_conversation_id,
            v_last_message_at
        from public.chat_conversations
        where id = p_conversation_id
          and user_id = p_user_id
        for update;

        if not found then
            raise exception
                'Conversation is not owned by the user'
                using errcode = '42501';
        end if;
    end if;

    v_user_created_at := greatest(
        clock_timestamp(),
        v_last_message_at
            + interval '1 microsecond'
    );

    v_assistant_created_at :=
        v_user_created_at
        + interval '1 microsecond';

    insert into public.chat_messages (
        conversation_id,
        user_id,
        exchange_id,
        role,
        content,
        context_pet_ids,
        provider_model,
        created_at
    )
    values
        (
            v_conversation_id,
            p_user_id,
            p_exchange_id,
            'USER',
            p_user_message,
            v_context_pet_ids,
            null,
            v_user_created_at
        ),
        (
            v_conversation_id,
            p_user_id,
            p_exchange_id,
            'ASSISTANT',
            p_assistant_message,
            v_context_pet_ids,
            p_provider_model,
            v_assistant_created_at
        );

    update public.chat_conversations
    set last_message_at =
        v_assistant_created_at
    where id = v_conversation_id;

    return v_conversation_id;
end;
$$;

revoke all privileges
on function public.persist_chat_exchange(
    uuid,
    uuid,
    uuid,
    uuid[],
    text,
    text,
    text
)
from public, anon, authenticated;

grant execute
on function public.persist_chat_exchange(
    uuid,
    uuid,
    uuid,
    uuid[],
    text,
    text,
    text
)
to service_role;

comment on table public.chat_conversations is
    'Authenticated user-owned durable AI chat conversations.';

comment on table public.chat_messages is
    'Immutable user and assistant messages persisted by the AI Edge Function.';

comment on function public.persist_chat_exchange(
    uuid,
    uuid,
    uuid,
    uuid[],
    text,
    text,
    text
) is
    'Atomically persists one user/assistant exchange for the authenticated AI Edge Function.';

commit;
