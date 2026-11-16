-- Knowledge base for FurSight AI (owner decision, 2026-11-15, after the panel's revision list).
--
-- Passages from the Merck/Merial Manual for Pet Health (Home Edition) are stored here. For
-- every question, pet-care-chat looks up the closest passages, gives them to the model as
-- reference notes, and saves the passage it relied on as the reply's source line.
--
-- Add-only. Passages are reference text, never user data: no table here holds anything about
-- an owner or a pet. Clients cannot read the passages; only the Edge Functions (service_role)
-- can, so the book's text never leaves the server except as a short source line.

begin;

create extension if not exists vector with schema extensions;

create table public.knowledge_passages (
    id uuid not null default gen_random_uuid(),
    source_title text not null,
    chapter text,
    section text not null,
    page_start integer,
    page_end integer,
    species text not null default 'BOTH',
    content text not null,
    -- Same text is stored once, so importing the book again does not duplicate passages.
    content_hash text generated always as (md5(content)) stored,
    -- gte-small embedding of "section. content"; null until the importer has embedded it.
    embedding extensions.vector(384),
    search_text tsvector generated always as (
        setweight(to_tsvector('english'::regconfig, coalesce(section, '')), 'A')
        || setweight(to_tsvector('english'::regconfig, content), 'B')
    ) stored,
    created_at timestamp with time zone not null default now(),
    constraint knowledge_passages_pkey
        primary key (id),
    constraint knowledge_passages_content_hash_key
        unique (content_hash),
    constraint knowledge_passages_source_title_check
        check (char_length(btrim(source_title)) between 1 and 200),
    constraint knowledge_passages_chapter_check
        check (chapter is null or char_length(btrim(chapter)) between 1 and 200),
    constraint knowledge_passages_section_check
        check (char_length(btrim(section)) between 1 and 200),
    constraint knowledge_passages_content_check
        check (char_length(btrim(content)) between 40 and 4000),
    constraint knowledge_passages_species_check
        check (species in ('DOG', 'CAT', 'BOTH')),
    constraint knowledge_passages_pages_check
        check (
            (page_start is null and page_end is null)
            or (
                page_start >= 1
                and (page_end is null or page_end >= page_start)
            )
        )
);

alter table public.knowledge_passages
    enable row level security;

-- No policies on purpose: with RLS on and no policy, client roles can read nothing.
revoke all privileges
on table public.knowledge_passages
from public, anon, authenticated;

grant all privileges
on table public.knowledge_passages
to service_role;

create index knowledge_passages_search_text_idx
on public.knowledge_passages
using gin (search_text);

-- No vector index: one book is a few thousand passages at most, and an exact scan of that
-- size is fast and always returns the true nearest passages.

comment on table public.knowledge_passages is
    'Reference passages for FurSight AI retrieval. Server-only; holds no user or pet data.';

-- The closest passages for one question.
--   Meaning search: when an embedding is supplied, passages are ranked by cosine similarity.
--   Keyword backup: when the embedding is null (the embedding call failed), passages are
--   ranked by full-text match against p_keyword_query (words joined with OR).
-- score is 0..1 in both modes; matched_by says which mode answered.
create function public.match_knowledge_passages(
    p_query_embedding extensions.vector(384),
    p_keyword_query text,
    p_species text,
    p_match_count integer,
    p_min_similarity real
)
returns table (
    passage_id uuid,
    source_title text,
    chapter text,
    section text,
    page_start integer,
    page_end integer,
    content text,
    score real,
    matched_by text
)
language plpgsql
stable
security invoker
set search_path = ''
as $$
declare
    v_limit integer := least(greatest(coalesce(p_match_count, 3), 1), 5);
    v_species text := upper(nullif(btrim(coalesce(p_species, '')), ''));
    v_query tsquery;
begin
    if p_query_embedding is not null then
        return query
        select
            kp.id,
            kp.source_title,
            kp.chapter,
            kp.section,
            kp.page_start,
            kp.page_end,
            kp.content,
            (1 - (kp.embedding operator(extensions.<=>) p_query_embedding))::real,
            'MEANING'::text
        from public.knowledge_passages as kp
        where kp.embedding is not null
          and (v_species is null or kp.species in ('BOTH', v_species))
          and (1 - (kp.embedding operator(extensions.<=>) p_query_embedding))
              >= coalesce(p_min_similarity, 0)
        order by kp.embedding operator(extensions.<=>) p_query_embedding
        limit v_limit;
        return;
    end if;

    v_query := pg_catalog.websearch_to_tsquery(
        'english'::regconfig,
        coalesce(p_keyword_query, '')
    );

    if pg_catalog.numnode(v_query) = 0 then
        return;
    end if;

    return query
    select
        kp.id,
        kp.source_title,
        kp.chapter,
        kp.section,
        kp.page_start,
        kp.page_end,
        kp.content,
        -- Flag 32 scales the rank into 0..1.
        pg_catalog.ts_rank_cd(kp.search_text, v_query, 32)::real,
        'KEYWORD'::text
    from public.knowledge_passages as kp
    where kp.search_text @@ v_query
      and (v_species is null or kp.species in ('BOTH', v_species))
    order by pg_catalog.ts_rank_cd(kp.search_text, v_query, 32) desc
    limit v_limit;
end;
$$;

revoke all privileges
on function public.match_knowledge_passages(
    extensions.vector,
    text,
    text,
    integer,
    real
)
from public, anon, authenticated;

grant execute
on function public.match_knowledge_passages(
    extensions.vector,
    text,
    text,
    integer,
    real
)
to service_role;

comment on function public.match_knowledge_passages(
    extensions.vector,
    text,
    text,
    integer,
    real
) is
    'Server-only passage lookup for FurSight AI: meaning search, with keyword search as backup.';

-- The source line shown under a reply, saved with the reply so a reopened conversation still
-- shows it. Text only (book, section, page); it never holds the passage itself.
alter table public.chat_messages
    add column source_citation text;

alter table public.chat_messages
    add constraint chat_messages_source_citation_check
    check (
        source_citation is null
        or (
            role = 'ASSISTANT'
            and char_length(btrim(source_citation)) between 1 and 300
        )
    );

-- persist_chat_exchange plus the source line, in one transaction. The original function is
-- left untouched, so replies without a source keep using it.
create function public.persist_chat_exchange_with_source(
    p_user_id uuid,
    p_conversation_id uuid,
    p_exchange_id uuid,
    p_context_pet_ids uuid[],
    p_user_message text,
    p_assistant_message text,
    p_provider_model text,
    p_source_citation text
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_conversation_id uuid;
    v_source_citation text := nullif(btrim(coalesce(p_source_citation, '')), '');
begin
    if char_length(v_source_citation) > 300 then
        raise exception
            'Invalid source citation'
            using errcode = '22023';
    end if;

    v_conversation_id := public.persist_chat_exchange(
        p_user_id,
        p_conversation_id,
        p_exchange_id,
        p_context_pet_ids,
        p_user_message,
        p_assistant_message,
        p_provider_model
    );

    -- Only fills an empty source, so replaying the same exchange never rewrites a saved reply.
    if v_source_citation is not null then
        update public.chat_messages
        set source_citation = v_source_citation
        where user_id = p_user_id
          and exchange_id = p_exchange_id
          and role = 'ASSISTANT'
          and source_citation is null;
    end if;

    return v_conversation_id;
end;
$$;

revoke all privileges
on function public.persist_chat_exchange_with_source(
    uuid,
    uuid,
    uuid,
    uuid[],
    text,
    text,
    text,
    text
)
from public, anon, authenticated;

grant execute
on function public.persist_chat_exchange_with_source(
    uuid,
    uuid,
    uuid,
    uuid[],
    text,
    text,
    text,
    text
)
to service_role;

comment on function public.persist_chat_exchange_with_source(
    uuid,
    uuid,
    uuid,
    uuid[],
    text,
    text,
    text,
    text
) is
    'Persists one user/assistant exchange and the reply''s knowledge-base source line.';

commit;
