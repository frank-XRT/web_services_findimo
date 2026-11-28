ALTER TABLE findimo.tm_propiedad
    ADD COLUMN IF NOT EXISTS latitud double precision,
    ADD COLUMN IF NOT EXISTS longitud double precision;
