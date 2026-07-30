begin;

create extension if not exists pgtap
with schema extensions;

select plan(3);

select ok(
    to_regprocedure(
        'public.check_user_identity(text)'
    ) is null,
    'identity-enumeration RPC is removed'
);

select is(
    (
        select count(*)::integer
        from pg_proc as function_record
        join pg_namespace as schema_record
          on schema_record.oid =
             function_record.pronamespace
        where schema_record.nspname = 'public'
          and function_record.prosecdef
          and pg_get_functiondef(
              function_record.oid
          ) ilike '%auth.users%'
          and has_function_privilege(
              'anon',
              function_record.oid,
              'EXECUTE'
          )
    ),
    0,
    'anon cannot execute functions that inspect auth users'
);

select is(
    (
        select count(*)::integer
        from pg_proc as function_record
        join pg_namespace as schema_record
          on schema_record.oid =
             function_record.pronamespace
        where schema_record.nspname = 'public'
          and has_function_privilege(
              'anon',
              function_record.oid,
              'EXECUTE'
          )
          and (
              function_record.proname
                  ilike '%identity%'
              or function_record.proname
                  ilike '%provider%'
          )
    ),
    0,
    'anon has no identity-discovery RPC'
);

select * from finish();

rollback;