-- Seed default global development analysis settings (single row)
DO $$
DECLARE
    eff_id UUID := gen_random_uuid();
    pr_id UUID := gen_random_uuid();
    excl_id UUID := gen_random_uuid();
    sched_id UUID := gen_random_uuid();
    work_id UUID := gen_random_uuid();
    main_id UUID := gen_random_uuid();
BEGIN
    IF NOT EXISTS (SELECT 1 FROM global_development_analysis_settings LIMIT 1) THEN
        INSERT INTO efficiency_settings (id, churn_threshold_days, new_work_multiplier, refactor_multiplier, churn_multiplier, help_others_multiplier, addition_multiplier, deletion_multiplier)
        VALUES (eff_id, 21, 1.0, 0.8, 0.7, 1.1, 1.0, 0.5);

        INSERT INTO pr_settings (id, small_pr_lines, medium_pr_max_lines, large_pr_lines, first_review_target_hours, merge_time_target_hours, include_draft_prs, include_closed_prs)
        VALUES (pr_id, 50, 200, 400, 4, 24, false, true);

        INSERT INTO exclusion_settings (id, excluded_extensions, excluded_paths, max_file_size_kb, max_lines_per_file, exclude_merge_commits, exclude_bot_commits, bot_patterns)
        VALUES (excl_id, '.min.js,.min.css,.lock,.svg,.png,.jpg,.jpeg,.gif,.ico,.woff,.woff2,.ttf,.eot,.map,.pdf', 'node_modules/,vendor/,dist/,build/,.git/,__pycache__/,.idea/,.vscode/,target/,bin/,obj/', 1024, 10000, true, true, 'dependabot,renovate,github-actions,semantic-release,snyk-bot,greenkeeper');

        INSERT INTO scheduler_settings (id, scheduler_enabled, fetch_interval_minutes, reanalysis_interval_hours, initial_sync_days, inactive_threshold_days, max_retries, retry_delay_ms)
        VALUES (sched_id, true, 15, 24, 730, 30, 3, 60000);

        -- Çalışma saatleri ve günleri: varsayılanlar burada belirlenir (override edilebilir / workScheduleOverrideAllowed)
        INSERT INTO work_schedule_settings (id, timezone, work_days, work_start_time, work_end_time, week_start_day)
        VALUES (work_id, 'UTC', 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY', '09:00:00', '18:00:00', 'MONDAY');

        INSERT INTO global_development_analysis_settings (id, efficiency_settings_id, pr_settings_id, exclusion_settings_id, scheduler_settings_id, work_schedule_settings_id, max_commits_per_run, batch_size)
        VALUES (main_id, eff_id, pr_id, excl_id, sched_id, work_id, 5000, 100);
    END IF;
END $$;
