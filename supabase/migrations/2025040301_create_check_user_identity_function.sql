-- Create a PostgreSQL function to check user identity by email
-- This function is exposed via PostgREST and can be called anonymously

CREATE OR REPLACE FUNCTION public.check_user_identity(p_email TEXT)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_user RECORD;
    v_providers TEXT[];
    v_exists BOOLEAN := false;
    v_is_verified BOOLEAN := false;
    v_has_password BOOLEAN := false;
BEGIN
    -- Query auth.users for the email
    -- Note: This requires the service_role or a security definer function
    SELECT 
        id,
        email,
        email_confirmed_at,
        raw_app_meta_data
    INTO v_user
    FROM auth.users
    WHERE email = p_email
    LIMIT 1;
    
    IF v_user.id IS NOT NULL THEN
        v_exists := true;
        v_is_verified := v_user.email_confirmed_at IS NOT NULL;
        
        -- Check providers from identities
        -- Providers are stored in auth.identities table
        SELECT array_agg(provider)
        INTO v_providers
        FROM auth.identities
        WHERE user_id = v_user.id;
        
        v_has_password := 'email' = ANY(COALESCE(v_providers, ARRAY[]::TEXT[]));
    END IF;
    
    RETURN jsonb_build_object(
        'exists', v_exists,
        'providers', COALESCE(v_providers, ARRAY[]::TEXT[]),
        'isVerified', v_is_verified,
        'hasPassword', v_has_password
    );
END;
$$;

-- Grant execute permission to anon and authenticated roles
GRANT EXECUTE ON FUNCTION public.check_user_identity(TEXT) TO anon;
GRANT EXECUTE ON FUNCTION public.check_user_identity(TEXT) TO authenticated;

-- Add comment for documentation
COMMENT ON FUNCTION public.check_user_identity(TEXT) IS 
'Checks if an email exists in auth.users and returns provider information. 
Can be called anonymously for pre-sign-up checks.';
