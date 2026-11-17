-- Extend the already-applied constraint via a new migration.
ALTER TABLE book DROP CONSTRAINT book_genre_valid;
ALTER TABLE book ADD CONSTRAINT book_genre_valid
    CHECK (genre IN ('FICTION','NON_FICTION','SCIENCE','FANTASY','NOVEL','HISTORY'));
