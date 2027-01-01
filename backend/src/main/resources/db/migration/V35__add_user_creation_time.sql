-- For the number of new Users on the dashboard (spec A2.7 AC19). Empty for the accounts that are
-- older than this column, because nobody knows when they were created.
ALTER TABLE user_account ADD COLUMN created_at timestamptz;
ALTER TABLE user_account ALTER COLUMN created_at SET DEFAULT now();
