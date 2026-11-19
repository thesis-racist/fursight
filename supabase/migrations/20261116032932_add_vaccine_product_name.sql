alter table public.medical_records
    add column product_name text,
    add constraint medical_records_product_name_check
        check (product_name is null or char_length(btrim(product_name)) between 1 and 200);

comment on column public.medical_records.product_name is
    'Owner-transcribed brand or product name from the veterinary record; not a prescribing recommendation.';
