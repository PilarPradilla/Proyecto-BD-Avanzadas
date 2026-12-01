ALTER TABLE restaurante DROP CONSTRAINT IF EXISTS ck_restaurante_horario;
ALTER TABLE restaurante ADD CONSTRAINT ck_restaurante_horario CHECK (hora_cierre > hora_apertura);
