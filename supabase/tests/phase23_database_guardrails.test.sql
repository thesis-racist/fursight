begin;

create extension if not exists pgtap
with schema extensions;

select plan(10);

select is(
    has_schema_privilege(
        'public',
        'public',
        'CREATE'
    ),
    false,
    'PUBLIC cannot create objects in public'
);

select is(
    has_schema_privilege(
        'anon',
        'public',
        'CREATE'
    ),
    false,
    'anon cannot create objects in public'
);

select is(
    has_schema_privilege(
        'authenticated',
        'public',
        'CREATE'
    ),
    false,
    'authenticated cannot create objects in public'
);

select is(
    has_schema_privilege(
        'anon',
        'fursight_private',
        'USAGE'
    ),
    false,
    'anon cannot use the private schema'
);

select is(
    has_schema_privilege(
        'authenticated',
        'fursight_private',
        'USAGE'
    ),
    true,
    'authenticated can use private policy helpers'
);

select is(
    (
        select count(*)::integer
        from pg_proc p
        join pg_namespace n
          on n.oid = p.pronamespace
        where n.nspname in (
            'public',
            'fursight_private'
        )
          and p.prosecdef
          and coalesce(
              array_to_string(
                  p.proconfig,
                  ','
              ),
              ''
          ) not like '%search_path=%'
    ),
    0,
    'all security-definer functions control search_path'
);

set local role postgres;

create table public.phase23_table_probe (
    id bigint
);

reset role;

select is(
    has_table_privilege(
        'anon',
        'public.phase23_table_probe',
        'SELECT'
    ),
    false,
    'new tables are not readable by anon'
);

select is(
    has_table_privilege(
        'authenticated',
        'public.phase23_table_probe',
        'SELECT'
    ),
    false,
    'new tables are not automatically exposed to authenticated'
);

select ok(
    exists (
        select 1
        from pg_default_acl as defaults
        where defaults.defaclrole = 'postgres'::regrole
          and defaults.defaclnamespace = 'public'::regnamespace
          and defaults.defaclobjtype = 'f'
          and not exists (
              select 1
              from aclexplode(
                  coalesce(
                      defaults.defaclacl,
                      acldefault('f', defaults.defaclrole)
                  )
              ) as privilege
              left join pg_roles as grantee
                on grantee.oid = privilege.grantee
              where privilege.privilege_type = 'EXECUTE'
                and (
                    privilege.grantee = 0
                    or grantee.rolname = 'anon'
                )
          )
    ),
    'postgres function defaults do not grant execute to PUBLIC or anon'
);

select ok(
    exists (
        select 1
        from pg_default_acl as defaults
        where defaults.defaclrole = 'postgres'::regrole
          and defaults.defaclnamespace = 'public'::regnamespace
          and defaults.defaclobjtype = 'f'
          and not exists (
              select 1
              from aclexplode(
                  coalesce(
                      defaults.defaclacl,
                      acldefault('f', defaults.defaclrole)
                  )
              ) as privilege
              left join pg_roles as grantee
                on grantee.oid = privilege.grantee
              where privilege.privilege_type = 'EXECUTE'
                and (
                    privilege.grantee = 0
                    or grantee.rolname = 'authenticated'
                )
          )
    ),
    'postgres function defaults do not grant execute to PUBLIC or authenticated'
);

select * from finish();

rollback;
