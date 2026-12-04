USE pet_vaccination_db;

-- Existing installations can run this script to index the dashboard's daily count.
SET @phase8_sql = IF(
    EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name = 'vaccination_doses'
          AND index_name = 'idx_doses_given_status_schedule'
    ),
    'SELECT ''Phase 8 index already exists'' AS result',
    'CREATE INDEX idx_doses_given_status_schedule ON vaccination_doses (date_given, status, schedule_id)'
);
PREPARE phase8_statement FROM @phase8_sql;
EXECUTE phase8_statement;
DEALLOCATE PREPARE phase8_statement;
