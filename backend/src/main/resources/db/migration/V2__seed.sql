-- 1. Добавление авторов

INSERT INTO authors (name)
VALUES
    ('Джошуа Блох'),
    ('Л. Н. Толстой'),
    ('Роберт Мартин'),
    ('Кей Хорстманн'),
    ('Гари Корнелл');


-- 2. Добавление книг

INSERT INTO books (isbn, title, year, copies)
VALUES
    ('9785446109149',
     'Java. Эффективное программирование', 2019, 2),

    ('9785170906302',
     'Война и мир', 2015, 1),

    ('9785446109606',
     'Чистый код', 2019, 1),

    ('9785446111012',
     'Java. Библиотека профессионала', 2022, 3);


-- 3. Связи книг с авторами

INSERT INTO book_authors (book_isbn, author_id)
SELECT '9785446109149', id
FROM authors
WHERE name = 'Джошуа Блох';

INSERT INTO book_authors (book_isbn, author_id)
SELECT '9785170906302', id
FROM authors
WHERE name = 'Л. Н. Толстой';

INSERT INTO book_authors (book_isbn, author_id)
SELECT '9785446109606', id
FROM authors
WHERE name = 'Роберт Мартин';

INSERT INTO book_authors (book_isbn, author_id)
SELECT '9785446111012', id
FROM authors
WHERE name = 'Кей Хорстманн';

INSERT INTO book_authors (book_isbn, author_id)
SELECT '9785446111012', id
FROM authors
WHERE name = 'Гари Корнелл';


-- 4. Добавление читателей

INSERT INTO readers (card_number, full_name, category)
VALUES
    ('R-00001', 'Иванов Иван Иванович', 'STUDENT'),
    ('R-00002', 'Петрова Анна Сергеевна', 'TEACHER'),
    ('R-00003', 'Сидоров Сидор Сидорович', 'GUEST');