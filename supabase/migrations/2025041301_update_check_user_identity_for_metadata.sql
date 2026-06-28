-- Update check_user_identity function to also check for has_password in metadata
-- This ensures Google users who added a password are correctly detected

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
    v_has_password_metadata BOOLEAN := false;
BEGIN
    SELECT id, email, email_confirmed_at, raw_user_meta_data
    INTO v_user
    FROM auth.users
    WHERE email = p_email
    LIMIT 1;
    
    IF v_user.id IS NOT NULL THEN
        v_exists := true;
        v_is_verified := v_user.email_confirmed_at IS NOT NULL;
        
        -- Check for email provider in identities
        SELECT array_agg(provider)
        INTO v_providers
        FROM auth.identities
        WHERE user_id = v_user.id;
        
        -- Check for has_password in user metadata (set when Google user adds password)
        v_has_password_metadata := COALESCE(v_user.raw_user_meta_data->>'has_password', 'false')::BOOLEAN;
        
        -- Has password if either email provider exists OR metadata flag is set
        v_has_password := 'email' = ANY(COALESCE(v_providers, ARRAY[]::TEXT[])) OR v_has_password_metadata;
    END IF;
    
    RETURN jsonb_build_object(
        'exists', v_exists,
        'providers', COALESCE(v_providers, ARRAY[]::TEXT[]),
        'isVerified', v_is_verified,
        'hasPassword', v_has_password
    );
END;
$$;

GRANT EXECUTE ON FUNCTION public.check_user_identity(TEXT) TO anon;
GRANT EXECUTE ON FUNCTION public.check_user_identity(TEXT) TO authenticated;

COMMENT ON FUNCTION public.check_user_identity(TEXT) IS 
'Checks if a user exists and their authentication providers.
Also checks for has_password in metadata to detect Google users who added a password.';
