-- Migration: Create pets table with user ownership and RLS policies
-- Created: 2025-04-04

-- Create the pets table
CREATE TABLE IF NOT EXISTS public.pets (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    species TEXT NOT NULL CHECK (species IN ('DOG', 'CAT')),
    name TEXT NOT NULL,
    breed TEXT NOT NULL,
    sex TEXT NOT NULL DEFAULT 'Unknown',
    birth_date_millis BIGINT NOT NULL,
    weight_kg DOUBLE PRECISION,
    vaccinated BOOLEAN NOT NULL DEFAULT false,
    image_url TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Enable Row Level Security
ALTER TABLE public.pets ENABLE ROW LEVEL SECURITY;

-- RLS Policy: Users can only view their own pets
CREATE POLICY "Users can only view their own pets"
    ON public.pets
    FOR SELECT
    TO authenticated
    USING (auth.uid() = user_id);

-- RLS Policy: Users can only insert their own pets
CREATE POLICY "Users can only insert their own pets"
    ON public.pets
    FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = user_id);

-- RLS Policy: Users can only update their own pets
CREATE POLICY "Users can only update their own pets"
    ON public.pets
    FOR UPDATE
    TO authenticated
    USING (auth.uid() = user_id);

-- RLS Policy: Users can only delete their own pets
CREATE POLICY "Users can only delete their own pets"
    ON public.pets
    FOR DELETE
    TO authenticated
    USING (auth.uid() = user_id);

-- Create updated_at trigger function
CREATE OR REPLACE FUNCTION public.update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Attach trigger to pets table
CREATE TRIGGER update_pets_updated_at
    BEFORE UPDATE ON public.pets
    FOR EACH ROW
    EXECUTE FUNCTION public.update_updated_at_column();

-- Grant access to authenticated roles
GRANT ALL ON public.pets TO authenticated;

-- Create index for faster user-based queries
CREATE INDEX IF NOT EXISTS idx_pets_user_id ON public.pets(user_id);
