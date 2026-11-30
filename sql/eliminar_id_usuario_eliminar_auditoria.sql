BEGIN;

LOCK TABLE findimo.tt_auditoria IN ACCESS EXCLUSIVE MODE;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'findimo'
          AND table_name = 'tt_auditoria'
          AND column_name = 'idusuarioeliminar'
    ) THEN
        IF EXISTS (SELECT 1 FROM findimo.tt_auditoria WHERE idusuarioeliminar IS NOT NULL) THEN
            RAISE EXCEPTION 'La columna idusuarioeliminar contiene datos de auditoría.';
        END IF;

        ALTER TABLE findimo.tt_auditoria DROP COLUMN idusuarioeliminar;
    END IF;
END;
$$;

COMMIT;
