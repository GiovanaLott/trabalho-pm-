-- Identificação opcional da sala para o agendamento de cirurgias.
-- Execute antes de subir a aplicação com o esquema validado pelo Hibernate.
ALTER TABLE procedimentos_cirurgicos ADD COLUMN IF NOT EXISTS codigo_sala VARCHAR(50);
