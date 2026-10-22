begin;

alter table public.medical_records
    add column reproductive_status text,
    add column administering_veterinarian text,
    add column prc_number text,
    add column expires_on date;

alter table public.medical_records
    add constraint medical_records_reproductive_status_check
        check (
            reproductive_status is null
            or reproductive_status in ('SPAYED', 'NEUTERED', 'INTACT')
        ),
    add constraint medical_records_administering_veterinarian_check
        check (
            administering_veterinarian is null
            or char_length(btrim(administering_veterinarian)) between 1 and 200
        ),
    add constraint medical_records_prc_number_check
        check (
            prc_number is null
            or char_length(btrim(prc_number)) between 1 and 40
        ),
    add constraint medical_records_expires_on_check
        check (
            expires_on is null
            or expires_on >= occurred_on
        );

commit;
