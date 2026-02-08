-- Rule-based bottleneck detection results (commit + PR level). Stored per development analysis; no scope.
-- Root cause and result shape come from bottleneck-core (library); persistence is in git module's schema.
CREATE TABLE IF NOT EXISTS bottleneck_detection_results (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    development_analysis_id UUID NOT NULL REFERENCES development_analyses(id) ON DELETE CASCADE,
    rule_code VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    root_cause_message TEXT,
    subject_type VARCHAR(20) NOT NULL,
    subject_id VARCHAR(255),
    affected_count INTEGER NOT NULL DEFAULT 0,
    payload JSONB,
    detected_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    date_range_start TIMESTAMPTZ NOT NULL,
    date_range_end TIMESTAMPTZ NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_bottleneck_detection_analysis ON bottleneck_detection_results(development_analysis_id);
CREATE INDEX IF NOT EXISTS idx_bottleneck_detection_analysis_range ON bottleneck_detection_results(development_analysis_id, date_range_start, date_range_end);
