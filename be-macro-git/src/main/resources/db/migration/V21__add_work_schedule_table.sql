CREATE TABLE work_schedule_config (
    id UUID PRIMARY KEY,
    context_name VARCHAR(255) NOT NULL UNIQUE,
    timezone VARCHAR(255) NOT NULL,
    shift_start TIME NOT NULL,
    shift_end TIME NOT NULL,
    week_start_day VARCHAR(50) NOT NULL,
    allow_override BOOLEAN NOT NULL
);

CREATE TABLE work_schedule_days (
    schedule_id UUID NOT NULL REFERENCES work_schedule_config(id),
    day_of_week VARCHAR(50) NOT NULL
);

CREATE INDEX idx_work_schedule_context ON work_schedule_config(context_name);
