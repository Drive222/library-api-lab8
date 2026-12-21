-- V3 уже занята catalog_active, поэтому версию книги добавляем в V4.
ALTER TABLE books ADD COLUMN version INTEGER NOT NULL DEFAULT 0;
