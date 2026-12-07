# Cartões CRC — Sistema Hospitalar

## Paciente

- Responsabilidades: manter dados cadastrais, CPF único e idade calculada.
- Colaborações: `Consulta`, `Internacao`, `ProcedimentoCirurgico`, `HistoricoMedico`.

## ProfissionalSaude (abstrata)

- Responsabilidades: concentrar nome, registro, especialidade e contato; informar a própria categoria (polimorfismo) e se pode realizar cada modalidade; indicar se possui especialidade e RQE.
- Colaborações: `CategoriaProfissional`, `ClinicoGeral`, `ProfissionalEspecializado`, `CompatibilidadeProfissional`, `Atendimento`, `Internacao`.

## ProfissionalEspecializado (abstrata)

- Responsabilidades: guardar o RQE (Registro de Qualificação de Especialista) que habilita especialistas e cirurgiões.
- Colaborações: `ProfissionalSaude`, `Especialista`, `Cirurgiao`.

## ClinicoGeral

- Responsabilidades: representar o profissional de clínica geral, que realiza consultas de rotina e emergências.
- Colaborações: `ProfissionalSaude`, `ConsultaRotina`, `AtendimentoEmergencia`.

## Especialista

- Responsabilidades: declarar especialidade e RQE obrigatórios; realizar rotina, emergência e consulta especializada somente na própria especialidade; permitir pesquisa por área.
- Colaborações: `ProfissionalEspecializado`, `ConsultaEspecializada`, `CompatibilidadeProfissional`, `ProfissionalSaudeRepository`.

## Cirurgiao

- Responsabilidades: realizar procedimentos cirúrgicos quando possuir especialidade cirúrgica e RQE; também atender rotina e emergência.
- Colaborações: `ProfissionalEspecializado`, `ProcedimentoCirurgico`, `CompatibilidadeProfissional`.

## Atendimento (abstrata, MappedSuperclass)

- Responsabilidades: compartilhar paciente, profissional, início previsto, duração positiva, fim calculado e validações comuns.
- Colaborações: `Paciente`, `ProfissionalSaude`, `Consulta`, `ProcedimentoCirurgico`.

## Consulta (abstrata)

- Responsabilidades: manter motivo, observações e situação; validar transições; oferecer confirmação, início, conclusão, ausência e cancelamento lógico.
- Colaborações: `Atendimento`, `ConsultaRotina`, `ConsultaEspecializada`, `AtendimentoEmergencia`, `AgendaService`.

## ConsultaRotina

- Responsabilidades: representar consulta regular e exigir motivo.
- Colaborações: `Consulta`, `ClinicoGeral`.

## ConsultaEspecializada

- Responsabilidades: exigir a especialidade requerida e delegar a verificação de habilitação do profissional (especialista da área, com RQE).
- Colaborações: `Consulta`, `Especialista`, `CompatibilidadeProfissional`.

## AtendimentoEmergencia

- Responsabilidades: classificar prioridade e acompanhar o fluxo de atendimento emergencial.
- Colaborações: `Consulta`, `PrioridadeAtendimento`.

## ProcedimentoCirurgico

- Responsabilidades: registrar tipo, descrição, previsão, duração, horários efetivos, observações pré/pós, situação; exigir cirurgião habilitado (via `CompatibilidadeProfissional`); impedir conclusão antes do início.
- Colaborações: `Atendimento`, `Cirurgiao`, `CompatibilidadeProfissional`, `StatusCirurgia`, `AgendaService`.

## AgendaService

- Responsabilidades: centralizar a verificação de intervalos `[início, fim)`; cruzar consultas e cirurgias; ignorar cancelados e o próprio registro em atualização.
- Colaborações: `ConsultaRepository`, `ProcedimentoCirurgicoRepository`, `ConsultaService`, `ProcedimentoCirurgicoService`.

## Internacao

- Responsabilidades: registrar entrada, previsão/efetivação da alta, observações e situação; preservar registros cancelados.
- Colaborações: `Paciente`, `ProfissionalSaude`, `Quarto`, `InternacaoService`.

## Quarto (abstrata)

- Responsabilidades: controlar capacidade e ocupação; impedir lotação; validar manutenção e liberar leito na alta/cancelamento.
- Colaborações: `Enfermaria`, `Apartamento`, `UnidadeTerapiaIntensiva`, `QuartoIsolamento`, `Internacao`.

## Enfermaria

- Responsabilidades: representar quarto coletivo e limitar a capacidade entre dois e oito leitos.
- Colaborações: `Quarto`, `Internacao`.

## Apartamento

- Responsabilidades: representar quarto privativo, controlar até dois leitos e informar se aceita acompanhante.
- Colaborações: `Quarto`, `Internacao`.

## UnidadeTerapiaIntensiva

- Responsabilidades: representar leito de UTI e exigir justificativa clínica para a admissão.
- Colaborações: `Quarto`, `Internacao`.

## QuartoIsolamento

- Responsabilidades: manter um único leito e exigir a classificação do isolamento.
- Colaborações: `Quarto`, `TipoIsolamento`, `Internacao`.

## Cpf

- Responsabilidades: normalizar, validar e formatar o CPF do paciente como objeto de valor.
- Colaborações: `Paciente`, `PacienteService`.

## CategoriaProfissional

- Responsabilidades: enumerar clínico geral, especialista e cirurgião; definir a matriz de modalidades permitidas, quem realiza cirurgias e quem exige RQE.
- Colaborações: `ProfissionalSaude`, `CompatibilidadeProfissional`, `ProfissionalSaudeService`.

## CompatibilidadeProfissional

- Responsabilidades: concentrar as regras de compatibilidade entre profissional e atendimento (modalidade, consulta especializada e cirurgia); informar o motivo de uma incompatibilidade e lançar `ProfissionalIncompativelException`.
- Colaborações: `ProfissionalSaude`, `CategoriaProfissional`, `Consulta`, `ConsultaEspecializada`, `ProcedimentoCirurgico`, `ConsultaService`, `ProcedimentoCirurgicoService`, `ProfissionalSaudeService`.

## ModalidadeAtendimento

- Responsabilidades: identificar consulta de rotina, especializada ou emergência.
- Colaborações: `Consulta`, `ConsultaRequestDTO`.

## PrioridadeAtendimento

- Responsabilidades: classificar a prioridade clínica dos atendimentos de emergência.
- Colaborações: `AtendimentoEmergencia`.

## SituacaoConsulta e StatusConsulta

- Responsabilidades: controlar o fluxo atual da consulta e preservar a enumeração legada usada por integrações antigas.
- Colaborações: `Consulta`, `ConsultaService`.

## StatusCirurgia

- Responsabilidades: controlar as transições de cirurgia agendada, em andamento, concluída ou cancelada.
- Colaborações: `ProcedimentoCirurgico`, `ProcedimentoCirurgicoService`.

## StatusInternacao

- Responsabilidades: distinguir internação em andamento, alta e cancelamento lógico.
- Colaborações: `Internacao`, `InternacaoService`.

## StatusQuarto e TipoQuarto

- Responsabilidades: controlar disponibilidade/manutenção e selecionar a subclasse de quarto.
- Colaborações: `Quarto`, `QuartoService`.

## TipoIsolamento

- Responsabilidades: classificar isolamento de contato, gotículas ou aerossóis.
- Colaborações: `QuartoIsolamento`.

## HistoricoMedico

- Responsabilidades: consolidar consultas, internações e cirurgias de um paciente, inclusive canceladas.
- Colaborações: `Paciente`, `Consulta`, `Internacao`, `ProcedimentoCirurgico`, `HistoricoMedicoService`.

## Serviços REST

- Responsabilidades: aplicar regras, controlar transações, converter entidades/DTOs e expor CRUD sem colocar regra de negócio nos controladores.
- Colaborações: controladores, repositórios, DTOs e entidades correspondentes.

## HospitalException (abstrata) e TipoErro

- Responsabilidades: ser a base das exceções personalizadas; cada exceção informa o seu `TipoErro` (status HTTP, título e código estável do erro).
- Colaborações: `RegraNegocioException`, `RecursoNaoEncontradoException`, `GlobalExceptionHandler`.

## ProfissionalIncompativelException

- Responsabilidades: sinalizar que o profissional não pode realizar o atendimento (categoria incompatível ou sem habilitação), respondendo `422`.
- Colaborações: `RegraNegocioException`, `CompatibilidadeProfissional`.

## RecursoNaoEncontradoException e TipoRecurso

- Responsabilidades: sinalizar recurso inexistente (`404`) com mensagem padronizada ("Paciente não encontrado com ID: 5.").
- Colaborações: serviços, `GlobalExceptionHandler`.

## GlobalExceptionHandler

- Responsabilidades: converter qualquer exceção em `RespostaErro` padronizada (status, título, código, mensagem, rota e erros por campo), sem expor detalhes internos.
- Colaborações: `HospitalException`, `TipoErro`, `RespostaErro`, controladores.

## AtendimentoIndisponivelException

- Responsabilidades: sinalizar conflito de agenda do paciente, do profissional ou da sala cirúrgica no período solicitado, respondendo `409`.
- Colaborações: `RegraNegocioException`, `AgendaService`, `ConsultaService`, `ProcedimentoCirurgicoService`.

## QuartoSemVagasException

- Responsabilidades: sinalizar tentativa de internar paciente em quarto sem vagas disponíveis ou com capacidade máxima atingida, respondendo `409`.
- Colaborações: `QuartoLotadoException`, `QuartoIndisponivelException`, `Quarto`, `InternacaoService`.

## ProcessadorDados

- Responsabilidades: centralizar operações genéricas de filtragem, ordenação, contagem, agrupamento e composição de critérios por meio das interfaces funcionais `Predicate`, `Comparator` e `Function`.
- Colaborações: `FiltrosAtendimento`, `FiltrosQuarto`, `OrdenadoresAtendimento`, `IndicadoresService`, `ConsultaService`.

## FiltrosAtendimento e FiltrosQuarto

- Responsabilidades: fornecer fábricas de predicados (`Predicate`) combináveis para filtrar consultas, cirurgias, atendimentos unificados e quartos sem duplicação de código.
- Colaborações: `Atendimento`, `Consulta`, `ProcedimentoCirurgico`, `Quarto`, `ProcessadorDados`, `IndicadoresService`.

## OrdenadoresAtendimento

- Responsabilidades: fornecer comparadores (`Comparator`) para ordenar atendimentos por data/horário e priorizar a fila de emergências (`CRITICA` -> `ALTA` -> `MODERADA` -> `BAIXA`).
- Colaborações: `Atendimento`, `AtendimentoEmergencia`, `PrioridadeAtendimento`, `ProcessadorDados`, `IndicadoresService`.

## IndicadoresService

- Responsabilidades: gerar consultas filtradas unificadas, fila de emergências por prioridade e indicadores gerenciais (consultas por período, atendimentos por modalidade, ocupação de quartos e atendimentos por profissional) usando interfaces funcionais.
- Colaborações: `ProcessadorDados`, `FiltrosAtendimento`, `FiltrosQuarto`, `OrdenadoresAtendimento`, `ConsultaRepository`, `ProcedimentoCirurgicoRepository`, `QuartoRepository`, `ProfissionalSaudeRepository`, `IndicadoresController`, `AtendimentoController`.
