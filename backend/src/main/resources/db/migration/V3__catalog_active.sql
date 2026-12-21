-- Удалённые книги скрываются из каталога, а история выдач остаётся.
-- V1 и V2 уже могли выполниться, поэтому добавляем отдельную миграцию.
ALTER TABLE books ADD COLUMN catalog_active BOOLEAN NOT NULL DEFAULT TRUE;
