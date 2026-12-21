-- Сохранение старого поведения DELETE /api/books/{isbn} без потери истории выдач.
-- V1 и V2 не меняются: миграция применяется также к уже созданной базе library.
ALTER TABLE books ADD COLUMN catalog_active BOOLEAN NOT NULL DEFAULT TRUE;
