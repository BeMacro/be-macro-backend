-- V14: Add new atomic rules for expanded bottleneck detection
-- Categories: PR Quality, Review Quality, Developer Wellbeing, Knowledge & Risk, Commit Quality

-- ========== Category 1: PR Quality Metrics (4 rules) ==========

-- TOO_MANY_FILES: PRs with too many files are hard to review
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'TOO_MANY_FILES', 'Too Many Files', 'PRs with excessive number of files changed', 'PR_FILE_COUNT', 'GREATER_THAN', 15, 15, 30, 'WARNING', true, true);

-- SELF_MERGE: PRs merged by author without review
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'SELF_MERGE', 'Self-Merged PR', 'PRs merged by the author without external review', 'PR_SELF_MERGE', 'EQUAL', 1, 1, 1, 'WARNING', true, true);

-- NO_REVIEWER: PRs with no reviewer assigned
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'NO_REVIEWER', 'No Reviewer Assigned', 'PRs without any reviewer assigned', 'PR_REVIEWER_COUNT', 'LESS_THAN', 1, 1, 1, 'CRITICAL', true, true);

-- HIGH_REWORK: High percentage of PRs requiring major rework
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'HIGH_REWORK', 'High Rework Rate', 'PRs requiring major changes after initial review', 'PR_REWORK_PERCENT', 'GREATER_THAN', 20, 20, 40, 'WARNING', true, true);

-- ========== Category 2: Review Quality Metrics (3 rules) ==========

-- REVIEWER_OVERLOAD: Reviewer handling too many PRs
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'REVIEWER_OVERLOAD', 'Reviewer Overload', 'Reviewer assigned to too many PRs per week', 'REVIEWER_PR_COUNT', 'GREATER_THAN', 10, 10, 20, 'WARNING', true, true);

-- RUBBER_STAMP: Very fast approvals on large PRs (suspicious)
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'RUBBER_STAMP', 'Rubber Stamp Review', 'Large PRs approved too quickly (less than 60 seconds)', 'PR_REVIEW_SECONDS', 'LESS_THAN', 60, 60, 30, 'CRITICAL', true, true);

-- SINGLE_REVIEWER: PRs with only one reviewer
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'SINGLE_REVIEWER', 'Single Reviewer Only', 'PRs reviewed by only one person', 'PR_REVIEWER_COUNT', 'EQUAL', 1, 1, 1, 'INFO', true, false);

-- ========== Category 3: Developer Wellbeing Metrics (3 rules) ==========

-- AFTER_HOURS: High percentage of commits outside work hours
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'AFTER_HOURS', 'After-Hours Commits', 'High percentage of commits made outside normal work hours (9am-6pm)', 'COMMIT_AFTER_HOURS_PERCENT', 'GREATER_THAN', 20, 20, 40, 'WARNING', true, true);

-- WEEKEND_WORK: High percentage of commits on weekends
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'WEEKEND_WORK', 'Weekend Work', 'High percentage of commits made on weekends', 'COMMIT_WEEKEND_PERCENT', 'GREATER_THAN', 10, 10, 25, 'WARNING', true, true);

-- CONTINUOUS_WORK: Too many consecutive work days without break
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'CONTINUOUS_WORK', 'Continuous Work Days', 'Developer working too many consecutive days without a break', 'WORK_CONSECUTIVE_DAYS', 'GREATER_THAN', 10, 10, 14, 'CRITICAL', true, true);

-- ========== Category 4: Knowledge & Risk Metrics (3 rules) ==========

-- KNOWLEDGE_ISLAND: Code known by only one developer (bus factor = 1)
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'KNOWLEDGE_ISLAND', 'Knowledge Island', 'Code areas known by only a single developer (bus factor risk)', 'FILE_SINGLE_CONTRIBUTOR_PERCENT', 'GREATER_THAN', 30, 30, 50, 'WARNING', true, true);

-- LOW_OWNERSHIP: Low code ownership distribution
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'LOW_OWNERSHIP', 'Low Code Ownership', 'Poor distribution of code ownership across team', 'FILE_OWNERSHIP_SCORE', 'LESS_THAN', 50, 50, 30, 'WARNING', true, true);

-- FORMER_CONTRIBUTOR: High percentage of code by departed developers
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'FORMER_CONTRIBUTOR', 'Former Contributor Code', 'High percentage of code maintained by developers who have left', 'FILE_FORMER_CONTRIBUTOR_PERCENT', 'GREATER_THAN', 40, 40, 60, 'INFO', true, false);

-- ========== Category 5: Commit Quality Metrics (2 rules) ==========

-- POOR_COMMIT_MSG: Commit messages too short or meaningless
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'POOR_COMMIT_MSG', 'Poor Commit Message', 'Commits with very short or meaningless messages', 'COMMIT_MESSAGE_LENGTH', 'LESS_THAN', 10, 10, 5, 'WARNING', true, true);

-- FIXUP_COMMITS: High percentage of fixup/WIP commits
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'FIXUP_COMMITS', 'Fixup/WIP Commits', 'High percentage of commits with fixup, wip, or temp messages', 'COMMIT_FIXUP_PERCENT', 'GREATER_THAN', 15, 15, 30, 'INFO', true, true);
