-- Specification Bottleneck Atomic Rules Seed Data
-- These rules detect bottlenecks in Jira/Azure DevOps work items

INSERT INTO atomic_rules (
    id, code, name, description, metric_type, default_operator,
    default_value, warning_threshold, critical_threshold, default_severity,
    system_defined, enabled_by_default, allow_override, domain
) VALUES
-- ZOMBIE_ITEM: Items stuck in same state for too long
(
    'a0000001-0000-0000-0000-000000000001'::UUID,
    'ZOMBIE_ITEM',
    'Zombie Item',
    'Work item has been stuck in the same state for an extended period without any progress',
    'SPEC_ITEM_ZOMBIE_DAYS',
    'GREATER_THAN',
    14, 14, 30,
    'WARNING',
    true, true, true,
    'SPECIFICATION'
),
-- STALE_ITEM: Items with no activity
(
    'a0000001-0000-0000-0000-000000000002'::UUID,
    'STALE_ITEM',
    'Stale Item',
    'Work item has had no activity or updates for an extended period',
    'SPEC_ITEM_STALE_DAYS',
    'GREATER_THAN',
    7, 7, 14,
    'INFO',
    true, true, true,
    'SPECIFICATION'
),
-- PING_PONG_ITEM: Items moving backwards repeatedly
(
    'a0000001-0000-0000-0000-000000000003'::UUID,
    'PING_PONG_ITEM',
    'Ping-Pong Item',
    'Work item has moved backwards in the workflow multiple times, indicating rework or indecision',
    'SPEC_PING_PONG_COUNT',
    'GREATER_THAN',
    3, 3, 5,
    'WARNING',
    true, true, true,
    'SPECIFICATION'
),
-- LONG_CYCLE_TIME: Items taking too long to complete
(
    'a0000001-0000-0000-0000-000000000004'::UUID,
    'LONG_CYCLE_TIME',
    'Long Cycle Time',
    'Work item has taken longer than expected to complete from start to done',
    'SPEC_CYCLE_TIME_HOURS',
    'GREATER_THAN',
    168, 168, 336,
    'CRITICAL',
    true, true, true,
    'SPECIFICATION'
),
-- HIGH_WIP: Too many items in progress
(
    'a0000001-0000-0000-0000-000000000005'::UUID,
    'HIGH_WIP',
    'High Work In Progress',
    'Team has too many items in progress simultaneously, reducing focus and throughput',
    'SPEC_WIP_COUNT',
    'GREATER_THAN',
    5, 5, 10,
    'WARNING',
    true, true, true,
    'SPECIFICATION'
),
-- BLOCKED_RATIO: High percentage of blocked items
(
    'a0000001-0000-0000-0000-000000000006'::UUID,
    'BLOCKED_RATIO',
    'Blocked Ratio',
    'High percentage of work items are currently blocked, impeding flow',
    'SPEC_BLOCKED_PERCENT',
    'GREATER_THAN',
    15, 15, 30,
    'WARNING',
    true, true, true,
    'SPECIFICATION'
),
-- HIGH_DEFECT_RATE: High percentage of defects
(
    'a0000001-0000-0000-0000-000000000007'::UUID,
    'HIGH_DEFECT_RATE',
    'High Defect Rate',
    'High percentage of work items in the backlog are defects or bugs',
    'SPEC_DEFECT_RATE_PERCENT',
    'GREATER_THAN',
    20, 20, 40,
    'CRITICAL',
    true, true, true,
    'SPECIFICATION'
),
-- UNASSIGNED_ITEM: Items without assignee
(
    'a0000001-0000-0000-0000-000000000008'::UUID,
    'UNASSIGNED_ITEM',
    'Unassigned Item',
    'Work item has no assignee, may indicate ownership or responsibility issues',
    'SPEC_UNASSIGNED_PERCENT',
    'GREATER_THAN',
    10, 10, 25,
    'INFO',
    true, true, true,
    'SPECIFICATION'
)
ON CONFLICT (code) DO NOTHING;
