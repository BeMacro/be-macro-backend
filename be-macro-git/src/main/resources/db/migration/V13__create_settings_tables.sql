-- Settings module tables for rule management

-- Atomic rules (system-defined bottleneck rules)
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
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Composite rules (user-defined combined rules)
CREATE TABLE composite_rules (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    severity VARCHAR(20),
    root_logic VARCHAR(10) NOT NULL,
    enabled BOOLEAN DEFAULT true,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100)
);

-- Condition groups for composite rules
CREATE TABLE condition_groups (
    id UUID PRIMARY KEY,
    composite_rule_id UUID REFERENCES composite_rules(id) ON DELETE CASCADE,
    parent_group_id UUID REFERENCES condition_groups(id) ON DELETE CASCADE,
    logic VARCHAR(10) NOT NULL,
    negated BOOLEAN DEFAULT false,
    order_index INTEGER DEFAULT 0
);

-- Individual conditions within groups
CREATE TABLE rule_conditions (
    id UUID PRIMARY KEY,
    condition_group_id UUID REFERENCES condition_groups(id) ON DELETE CASCADE,
    metric_type VARCHAR(50) NOT NULL,
    operator VARCHAR(30) NOT NULL,
    value DOUBLE PRECISION NOT NULL,
    order_index INTEGER DEFAULT 0
);

-- Analysis-specific rule selections and overrides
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

-- Indexes
CREATE INDEX idx_atomic_rules_code ON atomic_rules(code);
CREATE INDEX idx_atomic_rules_enabled ON atomic_rules(enabled_by_default);
CREATE INDEX idx_composite_rules_enabled ON composite_rules(enabled);
CREATE INDEX idx_condition_groups_rule ON condition_groups(composite_rule_id);
CREATE INDEX idx_condition_groups_parent ON condition_groups(parent_group_id);
CREATE INDEX idx_rule_conditions_group ON rule_conditions(condition_group_id);
CREATE INDEX idx_analysis_rule_selections_analysis ON analysis_rule_selections(analysis_id);
CREATE INDEX idx_analysis_rule_selections_rule ON analysis_rule_selections(rule_id, rule_type);

-- Seed atomic rules (best practices)
INSERT INTO atomic_rules (id, code, name, description, metric_type, default_operator, default_value, warning_threshold, critical_threshold, default_severity, system_defined, enabled_by_default) VALUES
(gen_random_uuid(), 'SLOW_PICKUP', 'Slow Review Pickup', 'PRs waiting too long for first review', 'PR_PICKUP_HOURS', 'GREATER_THAN', 4, 4, 8, 'WARNING', true, true),
(gen_random_uuid(), 'LONG_REVIEW', 'Long Review Time', 'PRs taking too long to merge after review started', 'PR_MERGE_HOURS', 'GREATER_THAN', 24, 24, 48, 'WARNING', true, true),
(gen_random_uuid(), 'OVERSIZED_PR', 'Oversized PRs', 'PRs with too many lines of code', 'PR_SIZE_LINES', 'GREATER_THAN', 400, 400, 1000, 'WARNING', true, true),
(gen_random_uuid(), 'PING_PONG', 'Review Ping-Pong', 'PRs with excessive review rounds', 'PR_REVIEW_ROUNDS', 'GREATER_THAN_OR_EQUAL', 3, 3, 5, 'WARNING', true, true),
(gen_random_uuid(), 'STALE_PR', 'Stale PRs', 'PRs with no recent activity', 'PR_INACTIVE_DAYS', 'GREATER_THAN_OR_EQUAL', 7, 7, 14, 'WARNING', true, true),
(gen_random_uuid(), 'HIGH_CHURN', 'High Churn', 'Code being changed frequently in short time', 'COMMIT_CHURN_PERCENT', 'GREATER_THAN_OR_EQUAL', 30, 30, 50, 'WARNING', true, true),
(gen_random_uuid(), 'LARGE_COMMITS', 'Large Commits', 'Commits with excessive changes', 'COMMIT_LINES', 'GREATER_THAN_OR_EQUAL', 500, 500, 1000, 'WARNING', true, true),
(gen_random_uuid(), 'HOT_FILES', 'Hot Files', 'Files being modified too frequently', 'FILE_CHANGE_COUNT', 'GREATER_THAN_OR_EQUAL', 5, 5, 10, 'INFO', true, true);
