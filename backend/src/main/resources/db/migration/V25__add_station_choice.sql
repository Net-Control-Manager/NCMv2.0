-- Which of their two Stations a User acts as (spec A2.5 AC10): the ham one until they switch.
ALTER TABLE user_account ADD COLUMN is_gmrs_station_chosen boolean NOT NULL DEFAULT false;
