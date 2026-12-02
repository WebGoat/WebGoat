-- The page compares the path of an assignment with the address of its form. Progress that was saved
-- earlier still has the old path, so the page of challenge 8 never showed that it was solved.
UPDATE CONTAINER.assignment
SET path = REPLACE(path, '/challenge/8/notUsed', '/challenge/flag/8')
WHERE path LIKE '%/challenge/8/notUsed';
