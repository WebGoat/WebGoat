-- The track (learning path) the user follows; NULL shows the full menu.
ALTER TABLE CONTAINER.web_goat_user ADD COLUMN track VARCHAR(255);
-- Whether the user picked a path (or every lesson) yet; until then the start page asks.
ALTER TABLE CONTAINER.web_goat_user ADD COLUMN track_chosen BOOLEAN DEFAULT FALSE NOT NULL;
