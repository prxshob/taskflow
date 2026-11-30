-- Add description
ALTER TABLE tasks
ADD COLUMN description TEXT;

-- Add task status with a default for existing and future records
ALTER TABLE tasks
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'TODO';

-- Preserve existing completion status
UPDATE tasks
SET status = CASE
                 WHEN completed = TRUE THEN 'COMPLETED'
                 ELSE 'TODO'
    END;

-- Add task priority
ALTER TABLE tasks
    ADD COLUMN priority VARCHAR(20) NOT NULL DEFAULT 'NONE';

-- Add optional due date
ALTER TABLE tasks
    ADD COLUMN due_date DATE;

-- Add last updated timestamp
ALTER TABLE tasks
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE;

-- Remove the old completion flag
ALTER TABLE tasks
DROP COLUMN completed;
