-- Read-only checks for FurSight's final security review.

-- RLS status for application tables.
select
    schemaname,
    tablename,
    rowsecurity
from pg_tables
where schemaname = 'public'
  and tablename in ('pets', 'user_profiles')
order by tablename;

-- Policies for application tables.
select
    schemaname,
    tablename,
    policyname,
    roles,
    cmd,
    qual,
    with_check
from pg_policies
where schemaname = 'public'
  and tablename in ('pets', 'user_profiles')
order by tablename, cmd, policyname;

-- Storage policies relevant to FurSight buckets.
select
    schemaname,
    tablename,
    policyname,
    roles,
    cmd,
    qual,
    with_check
from pg_policies
where schemaname = 'storage'
  and tablename = 'objects'
order by cmd, policyname;

-- Security-definer function ownership, ACL, and configured search path.
select
    n.nspname as schema_name,
    p.proname as function_name,
    pg_get_userbyid(p.proowner) as owner,
    p.prosecdef as security_definer,
    p.proacl,
    p.proconfig
from pg_proc p
join pg_namespace n on n.oid = p.pronamespace
where n.nspname = 'public'
  and p.proname = 'check_user_identity';
