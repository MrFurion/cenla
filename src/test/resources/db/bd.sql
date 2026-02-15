CREATE TABLE tasks
(
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    original_text  TEXT,
    corrected_text TEXT,
    status         VARCHAR(50) NOT NULL,
    language       VARCHAR(10) NOT NULL
);