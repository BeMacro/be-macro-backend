-- Bottleneck rules (atomic + composite) and scope-based selections

-- Atomic rules (with domain and allow_override from start)
CREATE TABLE atomic_rules (
    id UUID PRIMARY KEY,
    code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    metric_type VARCHAR(50) NOT NULL,
    default_operator VARCHAR(30) NOT NULL,
    default_value DOUBLE PRECISION,
    warning_threshold DOUBLE PRECISION,
    critical_threshold DOUBLE PRECISION,
    default_severity VARCHAR(20),
    system_defined BOOLEAN DEFAULT true,
    enabled_by_default BOOLEAN DEFAULT true,
    allow_override BOOLEAN NOT NULL DEFAULT true,
    domain VARCHAR(50) NOT NULL DEFAULT 'GIT',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE composite_rules (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    severity VARCHAR(20),
    root_logic VARCHAR(10) NOT NULL,
    enabled BOOLEAN DEFAULT true,
    allow_override BOOLEAN NOT NULL DEFAULT true,
    domain VARCHAR(50) NOT NULL DEFAULT 'GIT',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100)
);

CREATE TABLE condition_groups (
    id UUID PRIMARY KEY,
    composite_rule_id UUID REFERENCES composite_rules(id) ON DELETE CASCADE,
    parent_group_id UUID REFERENCES condition_groups(id) ON DELETE CASCADE,
    logic VARCHAR(10) NOT NULL,
    negated BOOLEAN DEFAULT false,
    order_index INTEGER DEFAULT 0
);

CREATE TABLE rule_conditions (
    id UUID PRIMARY KEY,
    condition_group_id UUID REFERENCES condition_groups(id) ON DELETE CASCADE,
    metric_type VARCHAR(50) NOT NULL,
    operator VARCHAR(30) NOT NULL,
    value DOUBLE PRECISION NOT NULL,
    order_index INTEGER DEFAULT 0
);

-- Legacy analysis-level selections (by rule_id)
CREATE TABLE analysis_rule_selections (
    id UUID PRIMARY KEY,
    analysis_id UUID NOT NULL,
    rule_id UUID NOT NULL,
    rule_type VARCHAR(20) NOT NULL,
    enabled BOOLEAN DEFAULT true,
    threshold_override DOUBLE PRECISION,
    warning_override DOUBLE PRECISION,
    critical_override DOUBLE PRECISION,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_analysis_rule_selections_analysis ON analysis_rule_selections(analysis_id);
CREATE INDEX IF NOT EXISTS idx_analysis_rule_selections_rule ON analysis_rule_selections(rule_id, rule_type);

-- Scope-based rule selections (bottleneck-core; scope_type='ANALYSIS', scope_id=analysis_id)
CREATE TABLE rule_selections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    scope_type VARCHAR(50) NOT NULL,
    scope_id UUID NOT NULL,
    rule_id UUID NOT NULL,
    rule_type VARCHAR(20) NOT NULL,
    enabled BOOLEAN DEFAULT true,
    threshold_override DOUBLE PRECISION,
    warning_override DOUBLE PRECISION,
    critical_override DOUBLE PRECISION,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_rule_selections_scope ON rule_selections(scope_type, scope_id);
CREATE INDEX IF NOT EXISTS idx_rule_selections_rule ON rule_selections(rule_id, rule_type);

CREATE INDEX IF NOT EXISTS idx_atomic_rules_code ON atomic_rules(code);
CREATE INDEX IF NOT EXISTS idx_atomic_rules_enabled ON atomic_rules(enabled_by_default);
CREATE INDEX IF NOT EXISTS idx_condition_groups_rule ON condition_groups(composite_rule_id);
CREATE INDEX IF NOT EXISTS idx_rule_conditions_group ON rule_conditions(condition_group_id);

-- Seed atomic rules (core + extended)
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'SLOW_PICKUP', 'Slow Review Pickup', 'PRs waiting too long for first review', 'PR_PICKUP_HOURS', 'GREATER_THAN', 4, 4, 8, 'WARNING', true, true),
(gen_random_uuid(), 'LONG_REVIEW', 'Long Review Time', 'PRs taking too long to merge after review started', 'PR_MERGE_HOURS', 'GREATER_THAN', 24, 24, 48, 'WARNING', true, true),
(gen_random_uuid(), 'OVERSIZED_PR', 'Oversized PRs', 'PRs with too many lines of code', 'PR_SIZE_LINES', 'GREATER_THAN', 400, 400, 1000, 'WARNING', true, true),
(gen_random_uuid(), 'PING_PONG', 'Review Ping-Pong', 'PRs with excessive review rounds', 'PR_REVIEW_ROUNDS', 'GREATER_THAN_OR_EQUAL', 3, 3, 5, 'WARNING', true, true),
(gen_random_uuid(), 'STALE_PR', 'Stale PRs', 'PRs with no recent activity', 'PR_INACTIVE_DAYS', 'GREATER_THAN_OR_EQUAL', 7, 7, 14, 'WARNING', true, true),
(gen_random_uuid(), 'HIGH_CHURN', 'High Churn', 'Code being changed frequently in short time', 'COMMIT_CHURN_PERCENT', 'GREATER_THAN_OR_EQUAL', 30, 30, 50, 'WARNING', true, true),
(gen_random_uuid(), 'LARGE_COMMITS', 'Large Commits', 'Commits with excessive changes', 'COMMIT_LINES', 'GREATER_THAN_OR_EQUAL', 500, 500, 1000, 'WARNING', true, true),
(gen_random_uuid(), 'HOT_FILES', 'Hot Files', 'Files being modified too frequently', 'FILE_CHANGE_COUNT', 'GREATER_THAN_OR_EQUAL', 5, 5, 10, 'INFO', true, true),
(gen_random_uuid(), 'TOO_MANY_FILES', 'Too Many Files', 'PRs with excessive number of files changed', 'PR_FILE_COUNT', 'GREATER_THAN', 15, 15, 30, 'WARNING', true, true),
(gen_random_uuid(), 'SELF_MERGE', 'Self-Merged PR', 'PRs merged by the author without external review', 'PR_SELF_MERGE', 'EQUAL', 1, 1, 1, 'WARNING', true, true),
(gen_random_uuid(), 'NO_REVIEWER', 'No Reviewer Assigned', 'PRs without any reviewer assigned', 'PR_REVIEWER_COUNT', 'LESS_THAN', 1, 1, 1, 'CRITICAL', true, true),
(gen_random_uuid(), 'HIGH_REWORK', 'High Rework Rate', 'PRs requiring major changes after initial review', 'PR_REWORK_PERCENT', 'GREATER_THAN', 20, 20, 40, 'WARNING', true, true),
(gen_random_uuid(), 'REVIEWER_OVERLOAD', 'Reviewer Overload', 'Reviewer assigned to too many PRs per week', 'REVIEWER_PR_COUNT', 'GREATER_THAN', 10, 10, 20, 'WARNING', true, true),
(gen_random_uuid(), 'RUBBER_STAMP', 'Rubber Stamp Review', 'Large PRs approved too quickly', 'PR_REVIEW_SECONDS', 'LESS_THAN', 60, 60, 30, 'CRITICAL', true, true),
(gen_random_uuid(), 'SINGLE_REVIEWER', 'Single Reviewer Only', 'PRs reviewed by only one person', 'PR_REVIEWER_COUNT', 'EQUAL', 1, 1, 1, 'INFO', true, false),
(gen_random_uuid(), 'AFTER_HOURS', 'After-Hours Commits', 'High percentage of commits outside work hours', 'COMMIT_AFTER_HOURS_PERCENT', 'GREATER_THAN', 20, 20, 40, 'WARNING', true, true),
(gen_random_uuid(), 'WEEKEND_WORK', 'Weekend Work', 'High percentage of commits on weekends', 'COMMIT_WEEKEND_PERCENT', 'GREATER_THAN', 10, 10, 25, 'WARNING', true, true),
(gen_random_uuid(), 'CONTINUOUS_WORK', 'Continuous Work Days', 'Developer working too many consecutive days', 'WORK_CONSECUTIVE_DAYS', 'GREATER_THAN', 10, 10, 14, 'CRITICAL', true, true),
(gen_random_uuid(), 'KNOWLEDGE_ISLAND', 'Knowledge Island', 'Code known by only one developer', 'FILE_SINGLE_CONTRIBUTOR_PERCENT', 'GREATER_THAN', 30, 30, 50, 'WARNING', true, true),
(gen_random_uuid(), 'LOW_OWNERSHIP', 'Low Code Ownership', 'Poor distribution of code ownership', 'FILE_OWNERSHIP_SCORE', 'LESS_THAN', 50, 50, 30, 'WARNING', true, true),
(gen_random_uuid(), 'FORMER_CONTRIBUTOR', 'Former Contributor Code', 'Code maintained by departed developers', 'FILE_FORMER_CONTRIBUTOR_PERCENT', 'GREATER_THAN', 40, 40, 60, 'INFO', true, false),
(gen_random_uuid(), 'POOR_COMMIT_MSG', 'Poor Commit Message', 'Commits with very short messages', 'COMMIT_MESSAGE_LENGTH', 'LESS_THAN', 10, 10, 5, 'WARNING', true, true),
(gen_random_uuid(), 'FIXUP_COMMITS', 'Fixup/WIP Commits', 'High percentage of fixup/wip commits', 'COMMIT_FIXUP_PERCENT', 'GREATER_THAN', 15, 15, 30, 'INFO', true, true);
