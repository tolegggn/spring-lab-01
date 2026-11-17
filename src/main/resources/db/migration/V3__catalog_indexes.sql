CREATE INDEX idx_book_author ON book(author_id);
CREATE INDEX idx_book_genre_year ON book(genre, year);
CREATE INDEX idx_book_tag_tag ON book_tag(tag_id);
