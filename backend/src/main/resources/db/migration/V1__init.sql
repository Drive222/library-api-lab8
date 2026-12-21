-- Таблица книг
CREATE TABLE books (
                       isbn VARCHAR(13) PRIMARY KEY,
                       title VARCHAR(255) NOT NULL
                           CHECK (TRIM(title) <> ''),
                       year INTEGER NOT NULL
                           CHECK (year >= 1450),
    copies INTEGER NOT NULL
        CHECK (copies >= 1)
);

-- Таблица авторов
CREATE TABLE authors (
                         id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         name VARCHAR(255) NOT NULL UNIQUE
);

-- Связь книг и авторов
CREATE TABLE book_authors (
                              book_isbn VARCHAR(13) NOT NULL,
                              author_id BIGINT NOT NULL,

                              PRIMARY KEY (book_isbn, author_id),

                              FOREIGN KEY (book_isbn)
                                  REFERENCES books(isbn),

                              FOREIGN KEY (author_id)
                                  REFERENCES authors(id)
);

-- Таблица читателей
CREATE TABLE readers (
                         card_number VARCHAR(50) PRIMARY KEY,
                         full_name VARCHAR(255) NOT NULL,
                         category VARCHAR(20) NOT NULL
                             CHECK (
                                 category IN (
                                              'STUDENT',
                                              'TEACHER',
                                              'GUEST'
                                     )
                                 )
);

-- Таблица выдачи книг
CREATE TABLE loans (
                       id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

                       book_isbn VARCHAR(13) NOT NULL,
                       card_number VARCHAR(50) NOT NULL,

                       issued_on DATE NOT NULL,
                       due_on DATE NOT NULL,
                       returned_on DATE,

                       FOREIGN KEY (book_isbn)
                           REFERENCES books(isbn),

                       FOREIGN KEY (card_number)
                           REFERENCES readers(card_number),

                       CHECK (due_on >= issued_on),

                       CHECK (
                           returned_on IS NULL
                               OR returned_on >= issued_on
                           )
);

-- Индексы для быстрого поиска
CREATE INDEX idx_loans_card_number
    ON loans(card_number);

CREATE INDEX idx_loans_book_isbn
    ON loans(book_isbn);