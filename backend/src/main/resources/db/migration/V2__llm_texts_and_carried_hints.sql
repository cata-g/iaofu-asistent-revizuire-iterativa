-- The exact prompt and the raw reply of every model call, for the error analysis (#35).
ALTER TABLE llm_call ADD COLUMN system_prompt TEXT;
ALTER TABLE llm_call ADD COLUMN user_prompt TEXT;
ALTER TABLE llm_call ADD COLUMN response_text TEXT;

-- Levels unlocked automatically because the same problem was already open in the previous
-- version; only rows with carried_over = false are levels the student asked for.
ALTER TABLE hint_reveal ADD COLUMN carried_over BOOLEAN DEFAULT FALSE NOT NULL;
