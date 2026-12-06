-- Identificação opcional da sala para o agendamento de cirurgias.
-- Execute antes de subir a aplicação com o esquema validado pelo Hibernate.
ALTER TABLE procedimentos_cirurgicos ADD COLUMN IF NOT EXISTS codigo_sala VARCHAR(50);

-- RQE (Registro de Qualificação de Especialista) de especialistas e cirurgiões.
-- Obrigatório no cadastro dessas categorias; profissionais antigos sem RQE precisam ser
-- atualizados (PUT /profissionais/{id}) antes de realizar consultas especializadas ou cirurgias.
ALTER TABLE profissionais_saude ADD COLUMN IF NOT EXISTS rqe VARCHAR(10);

-- Especialistas e cirurgiões que ainda precisam de RQE ou especialidade (cadastro incompleto).
-- Atualize cada um pela API (PUT /profissionais/{id}) ou pela tela de profissionais.
SELECT id, nome, registro_profissional, categoria, especialidade, rqe
  FROM profissionais_saude
 WHERE categoria IN ('ESPECIALISTA', 'CIRURGIAO')
   AND (rqe IS NULL OR especialidade IS NULL OR trim(especialidade) = '')
 ORDER BY id;
