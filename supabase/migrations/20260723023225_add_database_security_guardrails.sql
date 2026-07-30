begin;

revoke create
on schema public
from public, anon, authenticated;

revoke all privileges
on schema fursight_private
from public, anon;

grant usage
on schema fursight_private
to authenticated;

alter default privileges
in schema public
revoke all privileges
on tables
from anon, authenticated;

alter default privileges
in schema public
revoke all privileges
on sequences
from anon, authenticated;

alter default privileges
in schema public
revoke execute
on functions
from public, anon, authenticated;

alter default privileges for role postgres
in schema public
revoke all privileges
on tables
from anon, authenticated;

alter default privileges for role postgres
in schema public
revoke all privileges
on sequences
from anon, authenticated;

alter default privileges for role postgres
in schema public
revoke execute
on functions
from public, anon, authenticated;

alter default privileges for role service_role
in schema public
revoke all privileges
on tables
from anon, authenticated;

alter default privileges for role service_role
in schema public
revoke all privileges
on sequences
from anon, authenticated;

alter default privileges for role service_role
in schema public
revoke execute
on functions
from public, anon, authenticated;

commit;