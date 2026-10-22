begin;

alter table public.pets
    add column reproductive_status text;

alter table public.pets
    add constraint pets_reproductive_status_check
        check (
            reproductive_status is null
            or reproductive_status in ('SPAYED', 'NEUTERED', 'INTACT')
        );

commit;
