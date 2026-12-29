CREATE TABLE IF NOT EXISTS log_analysis_history (
    id UUID PRIMARY KEY,
    analyzed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    operation VARCHAR(32) NOT NULL,
    total_logs INTEGER NOT NULL CHECK (total_logs >= 0),
    info_count INTEGER NOT NULL CHECK (info_count >= 0),
    warn_count INTEGER NOT NULL CHECK (warn_count >= 0),
    error_count INTEGER NOT NULL CHECK (error_count >= 0),
    debug_count INTEGER NOT NULL CHECK (debug_count >= 0),
    error_percentage DOUBLE PRECISION NOT NULL CHECK (error_percentage BETWEEN 0 AND 100),
    CHECK (total_logs = info_count + warn_count + error_count + debug_count)
);

CREATE INDEX IF NOT EXISTS idx_log_analysis_history_recent
    ON log_analysis_history (analyzed_at DESC, id DESC);
