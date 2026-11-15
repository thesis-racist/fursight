-- Allow the LETHARGIC ("Tired") energy category so owners can record low energy, which the
-- Wellness Score treats as the lowest energy reading. The rule is otherwise unchanged and every
-- existing row already satisfies it.
begin;

alter table public.health_logs
    drop constraint health_logs_value_shape_check;

alter table public.health_logs
    add constraint health_logs_value_shape_check
        check (
            (
                (
                    log_type = 'APPETITE'
                    and category_code in (
                        'VERY_POOR',
                        'LOW',
                        'NORMAL',
                        'GOOD',
                        'VERY_GOOD'
                    )
                    and numeric_value between 1 and 5
                    and unit is null
                )
                or
                (
                    log_type = 'ENERGY'
                    and category_code in (
                        'JOY',
                        'FEAR',
                        'ANGER',
                        'ANXIETY',
                        'LOVE',
                        'ENERGETIC',
                        'LETHARGIC'
                    )
                    and numeric_value is null
                    and unit is null
                )
                or
                (
                    log_type = 'STOOL'
                    and category_code in (
                        'NORMAL',
                        'SOFT',
                        'LOOSE',
                        'DIARRHEA',
                        'HARD',
                        'BLOOD_PRESENT',
                        'MUCUS_PRESENT'
                    )
                    and numeric_value is null
                    and unit is null
                )
                or
                (
                    log_type = 'WEIGHT'
                    and category_code is null
                    and numeric_value > 0
                    and unit = 'kg'
                )
                or
                (
                    log_type in (
                        'VACCINE',
                        'DEWORM',
                        'NOTES'
                    )
                    and category_code is null
                    and numeric_value is null
                    and unit is null
                )
            ) is true
        );

commit;
