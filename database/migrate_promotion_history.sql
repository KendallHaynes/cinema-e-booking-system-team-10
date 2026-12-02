USE cinema_db_schema;

SET @migration_sql = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'promotions'
          AND column_name = 'lastSentAt'
    ),
    'SELECT ''promotions.lastSentAt already exists'' AS migration_note',
    'ALTER TABLE promotions ADD COLUMN lastSentAt DATETIME NULL'
);
PREPARE migration_statement FROM @migration_sql;
EXECUTE migration_statement;
DEALLOCATE PREPARE migration_statement;

SET @migration_sql = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'promotions'
          AND column_name = 'lastEmailsSent'
    ),
    'SELECT ''promotions.lastEmailsSent already exists'' AS migration_note',
    'ALTER TABLE promotions ADD COLUMN lastEmailsSent INT NOT NULL DEFAULT 0'
);
PREPARE migration_statement FROM @migration_sql;
EXECUTE migration_statement;
DEALLOCATE PREPARE migration_statement;

SET @migration_sql = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'promotions'
          AND column_name = 'lastEmailFailures'
    ),
    'SELECT ''promotions.lastEmailFailures already exists'' AS migration_note',
    'ALTER TABLE promotions ADD COLUMN lastEmailFailures INT NOT NULL DEFAULT 0'
);
PREPARE migration_statement FROM @migration_sql;
EXECUTE migration_statement;
DEALLOCATE PREPARE migration_statement;
