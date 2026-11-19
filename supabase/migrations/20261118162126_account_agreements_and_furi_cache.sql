create table public.account_agreements (
    user_id uuid primary key references auth.users (id) on delete cascade,
    terms_version integer not null check (terms_version > 0),
    terms_accepted_at timestamptz not null,
    furi_consent_version integer check (furi_consent_version > 0),
    automatic_furi boolean not null default false,
    check (not automatic_furi or furi_consent_version is not null)
);

alter table public.account_agreements enable row level security;
revoke all on public.account_agreements from public, anon, authenticated;
grant select, insert, update on public.account_agreements to authenticated;

create policy read_own_agreement on public.account_agreements
    for select to authenticated using ((select auth.uid()) = user_id);
create policy insert_own_agreement on public.account_agreements
    for insert to authenticated with check ((select auth.uid()) = user_id);
create policy update_own_agreement on public.account_agreements
    for update to authenticated using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

create or replace function public.save_account_agreement(
    p_terms_version integer default null,
    p_furi_consent_version integer default null,
    p_automatic_furi boolean default null
)
returns jsonb
language plpgsql
security invoker
set search_path = ''
as $$
declare
    owner_id uuid := auth.uid();
    saved public.account_agreements;
begin
    if owner_id is null then
        raise exception 'Authentication required' using errcode = '42501';
    end if;
    if p_terms_version = 1 and p_furi_consent_version is null and p_automatic_furi is null then
        insert into public.account_agreements (user_id, terms_version, terms_accepted_at)
        values (owner_id, p_terms_version, now())
        on conflict (user_id) do update
            set terms_version = excluded.terms_version, terms_accepted_at = excluded.terms_accepted_at
        returning * into saved;
    elsif p_terms_version is null and p_furi_consent_version = 1 and p_automatic_furi is not null then
        update public.account_agreements
        set furi_consent_version = p_furi_consent_version, automatic_furi = p_automatic_furi
        where user_id = owner_id and terms_version = 1
        returning * into saved;
        if not found then
            raise exception 'Accept the current terms first' using errcode = '42501';
        end if;
    else
        raise exception 'Invalid agreement choice' using errcode = '22023';
    end if;
    return jsonb_build_object(
        'terms_version', saved.terms_version,
        'furi_consent_version', saved.furi_consent_version,
        'automatic_furi', saved.automatic_furi
    );
end;
$$;

revoke all on function public.save_account_agreement(integer, integer, boolean) from public, anon, authenticated;
grant execute on function public.save_account_agreement(integer, integer, boolean) to authenticated;

create table public.furi_assessment_cache (
    pet_id uuid primary key,
    user_id uuid not null,
    snapshot_key text not null check (length(snapshot_key) = 64),
    assessment jsonb not null,
    assessed_at timestamptz not null default now(),
    foreign key (pet_id, user_id) references public.pets (id, user_id) on delete cascade
);

alter table public.furi_assessment_cache enable row level security;
revoke all on public.furi_assessment_cache from public, anon, authenticated;
grant select, insert, update on public.furi_assessment_cache to service_role;
