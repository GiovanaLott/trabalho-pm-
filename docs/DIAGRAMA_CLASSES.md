# Diagrama de classes — Sprints 1 a 3

O modelo usa herança `SINGLE_TABLE` para profissionais e consultas. `Atendimento` é uma `@MappedSuperclass`, portanto consultas e cirurgias continuam em tabelas separadas.

```mermaid
classDiagram
direction LR

class Paciente {
  +Long id
  +String nome
  +String cpf
  +LocalDate dataNascimento
}
class Cpf

class ProfissionalSaude {
  <<abstract>>
  +Long id
  +String nome
  +String registroProfissional
  +String especialidade
  +getCategoria()* CategoriaProfissional
  +podeRealizar(ModalidadeAtendimento) boolean
  +possuiRqe() boolean
}
class ProfissionalEspecializado {
  <<abstract>>
  +String rqe
}
class ClinicoGeral
class Especialista
class Cirurgiao
ProfissionalSaude <|-- ClinicoGeral
ProfissionalSaude <|-- ProfissionalEspecializado
ProfissionalEspecializado <|-- Especialista
ProfissionalEspecializado <|-- Cirurgiao
class CompatibilidadeProfissional {
  <<utility>>
  +verificarModalidade(ProfissionalSaude, ModalidadeAtendimento)$
  +verificarConsultaEspecializada(ProfissionalSaude, String)$
  +verificarCirurgia(ProfissionalSaude)$
}

class Atendimento {
  <<MappedSuperclass>>
  +Long id
  +LocalDateTime inicioPrevisto
  +Integer duracaoMinutos
  +getFimPrevisto()
  +validarCondicoesAtendimento()
}
class Consulta {
  <<abstract>>
  +String motivoConsulta
  +SituacaoConsulta situacao
}
class ConsultaRotina
class ConsultaEspecializada {
  +String especialidade
}
class AtendimentoEmergencia {
  +PrioridadeAtendimento prioridade
}
class ProcedimentoCirurgico {
  +String tipo
  +String descricao
  +String codigoSala
  +LocalDateTime inicioEfetivo
  +LocalDateTime fimEfetivo
  +StatusCirurgia situacao
}
Atendimento <|-- Consulta
Atendimento <|-- ProcedimentoCirurgico
Consulta <|-- ConsultaRotina
Consulta <|-- ConsultaEspecializada
Consulta <|-- AtendimentoEmergencia

class Internacao {
  +Long id
  +LocalDateTime dataEntrada
  +LocalDate dataPrevistaAlta
  +StatusInternacao status
}
class Quarto {
  <<abstract>>
  +String numeroIdentificacao
  +Integer capacidadeMaxima
  +Integer ocupacaoAtual
  +registrarAdmissao()
}
class Enfermaria
class Apartamento
class UnidadeTerapiaIntensiva
class QuartoIsolamento
Quarto <|-- Enfermaria
Quarto <|-- Apartamento
Quarto <|-- UnidadeTerapiaIntensiva
Quarto <|-- QuartoIsolamento

class HistoricoMedico {
  +List consultas
  +List internacoes
  +List procedimentosCirurgicos
}
class CategoriaProfissional {
  <<enumeration>>
  CLINICO_GERAL
  ESPECIALISTA
  CIRURGIAO
  +getModalidadesPermitidas() Set
  +isRealizaCirurgias() boolean
}
class ModalidadeAtendimento {
  <<enumeration>>
}
class PrioridadeAtendimento {
  <<enumeration>>
}
class SituacaoConsulta {
  <<enumeration>>
}
class StatusConsulta {
  <<enumeration>>
}
class StatusCirurgia {
  <<enumeration>>
}
class StatusInternacao {
  <<enumeration>>
}
class StatusQuarto {
  <<enumeration>>
}
class TipoIsolamento {
  <<enumeration>>
}
class TipoQuarto {
  <<enumeration>>
}

Paciente *-- Cpf
Paciente "1" --> "0..*" Atendimento
ProfissionalSaude "1" --> "0..*" Atendimento
Paciente "1" --> "0..*" Internacao
ProfissionalSaude "1" --> "0..*" Internacao
Quarto "1" --> "0..*" Internacao
HistoricoMedico --> Paciente
HistoricoMedico o-- Consulta
HistoricoMedico o-- Internacao
HistoricoMedico o-- ProcedimentoCirurgico
ProfissionalSaude --> CategoriaProfissional
CompatibilidadeProfissional ..> ProfissionalSaude : verifica
CompatibilidadeProfissional ..> CategoriaProfissional : matriz
Consulta ..> CompatibilidadeProfissional
ProcedimentoCirurgico ..> CompatibilidadeProfissional
Consulta --> ModalidadeAtendimento
Consulta --> SituacaoConsulta
Consulta ..> StatusConsulta : compatibilidade
AtendimentoEmergencia --> PrioridadeAtendimento
ProcedimentoCirurgico --> StatusCirurgia
Internacao --> StatusInternacao
Quarto --> StatusQuarto
Quarto --> TipoQuarto
QuartoIsolamento --> TipoIsolamento
```

## Persistência

| Hierarquia | Estratégia | Tabela(s) |
|---|---|---|
| Profissionais | `SINGLE_TABLE`, discriminador `categoria` | `profissionais_saude` |
| Consultas | `SINGLE_TABLE`, discriminador `modalidade` | `consultas` |
| Atendimento | `@MappedSuperclass` | sem tabela própria |
| Cirurgias | entidade concreta | `procedimentos_cirurgicos` |
| Quartos | `SINGLE_TABLE`, discriminador `tipo` | `quartos` |

`AgendaService` é o colaborador de domínio que impede sobreposição de intervalos entre consultas e cirurgias do mesmo profissional.

`CompatibilidadeProfissional` concentra as regras de compatibilidade entre profissional e atendimento: a matriz de modalidades fica em `CategoriaProfissional` e a habilitação (especialidade + RQE) em `ProfissionalEspecializado`. Uma incompatibilidade gera `ProfissionalIncompativelException`.

## Exceções

```mermaid
classDiagram
direction LR
class RuntimeException
class HospitalException {
  <<abstract>>
  +getTipoErro()* TipoErro
}
class TipoErro {
  <<enumeration>>
  +HttpStatus status
  +String titulo
  +getCodigo() String
}
class RegraNegocioException
class RecursoNaoEncontradoException
class ProfissionalIncompativelException
class ChoqueHorarioException
class AtendimentoIndisponivelException
class QuartoIndisponivelException
class QuartoLotadoException
class QuartoSemVagasException
class TipoRecurso {
  <<enumeration>>
}
class GlobalExceptionHandler {
  +handleExcecaoDoSistema(HospitalException) RespostaErro
}
class RespostaErro {
  <<record>>
  timestamp, status, error, codigo, message, path, errors
}
RuntimeException <|-- HospitalException
HospitalException <|-- RegraNegocioException
HospitalException <|-- RecursoNaoEncontradoException
RegraNegocioException <|-- ProfissionalIncompativelException
RegraNegocioException <|-- ChoqueHorarioException
RegraNegocioException <|-- AtendimentoIndisponivelException
RegraNegocioException <|-- QuartoIndisponivelException
QuartoIndisponivelException <|-- QuartoLotadoException
QuartoLotadoException <|-- QuartoSemVagasException
HospitalException --> TipoErro
RecursoNaoEncontradoException ..> TipoRecurso
GlobalExceptionHandler ..> HospitalException : trata
GlobalExceptionHandler ..> RespostaErro : gera
```

Cada exceção informa o seu `TipoErro` (status HTTP, título e código); o `GlobalExceptionHandler` trata todas com um único método e devolve sempre um `RespostaErro`.

## Módulo Funcional e Indicadores (Sprint 3)

```mermaid
classDiagram
direction LR
class ProcessadorDados {
  <<utility>>
  +filtrar(Collection, Predicate)$ List
  +filtrarEOrdenar(Collection, Predicate, Comparator)$ List
  +contar(Collection, Predicate)$ long
  +agruparEContar(Collection, Predicate, Function)$ Map
  +combinar(Predicate...)$ Predicate
}
class FiltrosAtendimento {
  <<utility>>
  +porPaciente(Long)$ Predicate
  +porProfissional(Long)$ Predicate
  +porSituacao(String)$ Predicate
  +porModalidade(String)$ Predicate
  +noPeriodo(LocalDateTime, LocalDateTime)$ Predicate
}
class FiltrosQuarto {
  <<utility>>
  +disponiveisParaInternacao()$ Predicate
  +ocupados()$ Predicate
  +porMaisVagasDisponiveis()$ Comparator
}
class OrdenadoresAtendimento {
  <<utility>>
  +porPrioridadeEmergencia()$ Comparator
  +consultaPorPrioridadeEmergencia()$ Comparator
  +atendimentoPorInicioDesc()$ Comparator
}
class IndicadoresService {
  +consultarAtendimentos(Predicate, Comparator) List
  +listarEmergenciasOrdenadasPorPrioridade(boolean) List
  +consultarQuantidadeConsultasPorPeriodo(LocalDateTime, LocalDateTime, boolean) ConsultasPorPeriodoDTO
  +consultarAtendimentosPorModalidade(Predicate) List
  +consultarIndicadorQuartos() IndicadorQuartosDTO
  +consultarAtendimentosPorProfissional(Predicate) List
  +gerarPainelIndicadores(LocalDateTime, LocalDateTime, boolean) PainelIndicadoresDTO
}
IndicadoresService ..> ProcessadorDados : usa
IndicadoresService ..> FiltrosAtendimento : usa
IndicadoresService ..> FiltrosQuarto : usa
IndicadoresService ..> OrdenadoresAtendimento : usa
```
