-- V25: Add Sprint Filter fields to Specification Analysis
-- For Scrum boards, allows filtering data by sprint or date

ALTER TABLE specification_analysis 
ADD COLUMN sprint_filter_mode VARCHAR(20) DEFAULT 'ALL';

ALTER TABLE specification_analysis 
ADD COLUMN sprint_filter_start_id VARCHAR(100);

ALTER TABLE specification_analysis 
ADD COLUMN sprint_filter_start_date TIMESTAMP WITH TIME ZONE;

COMMENT ON COLUMN specification_analysis.sprint_filter_mode IS 'Sprint filter mode: ALL, FROM_SPRINT, FROM_DATE';
COMMENT ON COLUMN specification_analysis.sprint_filter_start_id IS 'Sprint ID to start analysis from (when mode is FROM_SPRINT)';
COMMENT ON COLUMN specification_analysis.sprint_filter_start_date IS 'Date to start analysis from (when mode is FROM_DATE)';
