-- Harden the existing SECURITY DEFINER function without changing its response contract.

revoke all on function public.check_user_identity(text) from public;
grant execute on function public.check_user_identity(text) to anon, authenticated;

alter function public.check_user_identity(text)
    set search_path = pg_catalog, public;
