-- Specification Bottleneck Detection Results Table
-- Stores persisted bottleneck detection results for historical data and trend analysis

CREATE TABLE specification_bottleneck_detection_results (
    id UUID PRIMARY KEY,
    analysis_id UUID NOT NULL,
    rule_code VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    root_cause_message TEXT,
    subject_type VARCHAR(20) NOT NULL,
    subject_id VARCHAR(255),
    affected_count INTEGER NOT NULL,
    payload JSONB,
    detected_at TIMESTAMP NOT NULL,
    date_range_start TIMESTAMP NOT NULL,
    date_range_end TIMESTAMP NOT NULL
);

-- Indexes for efficient querying
CREATE INDEX idx_spec_bottleneck_analysis ON specification_bottleneck_detection_results(analysis_id);
CREATE INDEX idx_spec_bottleneck_analysis_range ON specification_bottleneck_detection_results(analysis_id, date_range_start, date_range_end);
CREATE INDEX idx_spec_bottleneck_rule ON specification_bottleneck_detection_results(rule_code);
CREATE INDEX idx_spec_bottleneck_severity ON specification_bottleneck_detection_results(severity);
