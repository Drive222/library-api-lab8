-- Пользователи и роли для лабораторной 6.
CREATE TABLE users (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  username VARCHAR(80) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL CHECK (role IN ('READER','LIBRARIAN','ADMIN')),
  card_number VARCHAR(50) REFERENCES readers(card_number),
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT users_reader_link CHECK (
    (role = 'READER' AND card_number IS NOT NULL) OR
    (role IN ('LIBRARIAN','ADMIN') AND card_number IS NULL)
  )
);
-- Старые читательские номера сохраняем, новые начинаются с R-10000.
CREATE SEQUENCE reader_card_seq START WITH 10000 MINVALUE 10000 MAXVALUE 99999 NO CYCLE;
