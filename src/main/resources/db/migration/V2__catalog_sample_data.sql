-- Synthetic teaching data, preserving the catalogue from lab08.
INSERT INTO author (name, country) VALUES
('Joshua Bloch', 'USA'), ('Robert Martin', 'USA'), ('George Orwell', 'UK');
INSERT INTO tag (name) VALUES ('Java'), ('Architecture'), ('Classic'), ('Dystopia');
INSERT INTO book (title, genre, year, archived, author_id) VALUES
('Effective Java', 'NON_FICTION', 2018, FALSE, 1),
('Java Puzzlers', 'NON_FICTION', 2005, FALSE, 1),
('Clean Code', 'NON_FICTION', 2008, FALSE, 2),
('Clean Architecture', 'NON_FICTION', 2017, FALSE, 2),
('Clean Agile', 'NON_FICTION', 2019, FALSE, 2),
('1984', 'NOVEL', 1949, TRUE, 3),
('Animal Farm', 'NOVEL', 1945, TRUE, 3),
('Homage to Catalonia', 'HISTORY', 1938, TRUE, 3);
INSERT INTO book_tag (book_id, tag_id) VALUES
(1,1), (1,2), (2,1), (3,2), (4,2), (6,3), (6,4);
