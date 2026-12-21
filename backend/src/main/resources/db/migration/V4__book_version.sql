-- В проекте лабораторной 4 V3 уже занята миграцией catalog_active.
-- Версию для оптимистической блокировки добавляем следующей миграцией.
ALTER TABLE books ADD COLUMN version INTEGER NOT NULL DEFAULT 0;
