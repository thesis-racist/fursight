begin;

revoke all privileges
on function public.check_user_identity(text)
from public, anon, authenticated, service_role;

drop function if exists public.check_user_identity(text);

notify pgrst, 'reload schema';

commit;