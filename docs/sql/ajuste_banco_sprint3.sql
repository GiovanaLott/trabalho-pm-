-- Identificação opcional da sala para o agendamento de cirurgias.
-- Execute antes de subir a aplicação com o esquema validado pelo Hibernate.
ALTER TABLE procedimentos_cirurgicos ADD COLUMN IF NOT EXISTS codigo_sala VARCHAR(50);

-- RQE (Registro de Qualificação de Especialista) de especialistas e cirurgiões.
-- Obrigatório no cadastro dessas categorias; profissionais antigos sem RQE precisam ser
-- atualizados (PUT /profissionais/{id}) antes de realizar consultas especializadas ou cirurgias.
ALTER TABLE profissionais_saude ADD COLUMN IF NOT EXISTS rqe VARCHAR(10);
