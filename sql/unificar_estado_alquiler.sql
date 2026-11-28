BEGIN;

LOCK TABLE findimo.tt_solicitud_alquiler IN ACCESS EXCLUSIVE MODE;

UPDATE findimo.tt_solicitud_alquiler
SET estado = CASE
    WHEN estado_reserva IN ('CONFIRMADA', 'FINALIZADA') THEN estado_reserva
    WHEN estado IN ('CANCELADA', 'RECHAZADA', 'false') THEN 'CANCELADA'
    WHEN estado_reserva = 'PENDIENTE' THEN 'RESERVA_PENDIENTE'
    WHEN estado_reserva = 'RECHAZADA' THEN 'RECHAZADA'
    WHEN estado = 'ACEPTADA' THEN 'ACEPTADA'
    ELSE 'PENDIENTE'
END;

ALTER TABLE findimo.tt_solicitud_alquiler
    DROP COLUMN estado_reserva,
    ADD CONSTRAINT tt_solicitud_alquiler_estado_check
        CHECK (estado IN ('PENDIENTE', 'ACEPTADA', 'CANCELADA', 'RESERVA_PENDIENTE', 'CONFIRMADA', 'RECHAZADA', 'FINALIZADA'));

CREATE UNIQUE INDEX ux_reserva_confirmada_por_vivienda
    ON findimo.tt_solicitud_alquiler (idpropiedad)
    WHERE estado = 'CONFIRMADA';

COMMIT;
