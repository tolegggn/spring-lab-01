ALTER TABLE book ADD CONSTRAINT book_title_not_blank CHECK (length(trim(title)) > 0);
ALTER TABLE book ADD CONSTRAINT book_genre_valid CHECK (genre IN ('FICTION','NON_FICTION','NOVEL','HISTORY'));
