begin;

revoke insert, update
on table public.user_profiles
from authenticated;

grant update (
    display_name,
    avatar_url
)
on table public.user_profiles
to authenticated;

drop policy if exists user_profiles_insert_own
on public.user_profiles;

notify pgrst, 'reload schema';

commit;
