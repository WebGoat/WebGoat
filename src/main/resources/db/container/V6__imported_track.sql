-- Paths a user imported from a file, for example one a teacher shared with a class.
CREATE TABLE CONTAINER.imported_track
(
    id          VARCHAR(64)   NOT NULL PRIMARY KEY,
    username    VARCHAR(255)  NOT NULL,
    title       VARCHAR(80)   NOT NULL,
    description VARCHAR(300),
    lessons     VARCHAR(4000) NOT NULL
);
CREATE INDEX imported_track_username ON CONTAINER.imported_track (username);
