# Sistema de Informação Hospitalar

Trabalho Prático desenvolvido para a disciplina de **Programação Modular** do curso de Engenharia de Software da **Pontifícia Universidade Católica de Minas Gerais (PUC Minas)**.

**Integrantes:** Bernardo · Giovana Lott · Guilherme Oliveira · Sofia de Abreu Botelho Romualdo

---

## 📌 Visão Geral do Sistema

O **Sistema de Informação Hospitalar** é uma aplicação desenvolvida em **Java** com o framework **Spring Boot**. O objetivo do sistema é fornecer uma API REST robusta, modular e de fácil manutenção para o gerenciamento dos fluxos hospitalares essenciais, incluindo:

* Cadastro e gestão de **pacientes**;
* Cadastro e gestão de **profissionais de saúde** (médicos clínicos, especialistas e cirurgiões);
* Gerenciamento de **quartos/leitos** por tipo (enfermaria, apartamento, UTI e isolamento), com controle de vagas, manutenção e painel de ocupação;
* Agendamento, confirmação, atendimento e controle de **consultas ambulatoriais e atendimentos de emergência**;
* Controle de **internações hospitalares** e altas médicas;
* Gestão de **procedimentos cirúrgicos**;
* Consulta unificada do **histórico médico / prontuário** dos pacientes;
* Interface web responsiva e funcional, integrada aos endpoints das Sprints 1, 2 e 3 (incluindo cirurgias, filtros funcionais e painel de indicadores).

---

## 📦 Artefatos e Documentação (Sprints 1, 2 e 3)

O projeto reúne todos os artefatos exigidos ao longo das três sprints:

1. **Front-end integrado à API REST**:
   * Interface web responsiva construída em HTML5, CSS3 e JavaScript (em `src/main/resources/static/`).
   * Acessível em `http://localhost:8080/` ao executar a aplicação Spring Boot.
   * Telas integradas para: *Visão Geral*, *Pacientes*, *Profissionais*, *Consultas*, *Cirurgias*, *Internações*, *Quartos*, *Indicadores* e *Histórico Médico*.

2. **Diagrama de Classes**:
   * Diagrama atualizado (domínio, exceções e módulo funcional) disponível em [`docs/DIAGRAMA_CLASSES.md`](docs/DIAGRAMA_CLASSES.md), [`docs/diagrama-classes.mmd`](docs/diagrama-classes.mmd), [`docs/diagrama-classes.svg`](docs/diagrama-classes.svg) e [`docs/Diagrama_classes.jpeg`](docs/Diagrama_classes.jpeg).

3. **Cartões CRC**:
   * Cartões no modelo acadêmico (Classe, Responsabilidades, Colaborações) disponíveis em [`docs/crc.md`](docs/crc.md) e na versão final em PDF [`docs/Cartões CRC - Sistema Hospitalar (Versão Final).pdf`](docs/Cart%C3%B5es%20CRC%20-%20Sistema%20Hospitalar%20(Vers%C3%A3o%20Final).pdf).

4. **Banco de Dados e Persistência**:
   * Justificativa técnica da escolha do PostgreSQL (Supabase), perfis de execução e migrações em [`docs/BANCO_DE_DADOS.md`](docs/BANCO_DE_DADOS.md), [`docs/sql/ajuste_banco_sprint2.sql`](docs/sql/ajuste_banco_sprint2.sql) e [`docs/sql/ajuste_banco_sprint3.sql`](docs/sql/ajuste_banco_sprint3.sql).

5. **Interfaces Funcionais e Indicadores Gerenciais (`com.hospital.funcional`)**:
   * Filtragem, ordenação, contagem e agrupamento parametrizados por `Predicate`, `Comparator` e `Function` (`ProcessadorDados`, `FiltrosAtendimento`, `FiltrosQuarto`, `OrdenadoresAtendimento` e `IndicadoresService`), evitando duplicação de métodos.

---

## 🏢 Arquitetura e Decisões Técnicas

O projeto adota uma **Arquitetura em Camadas (Layered Architecture)** com separação estrita de responsabilidades:

```
src/main/java/com/hospital/
├── controladores/     # Camada de Apresentação (REST Controllers)
├── servicos/          # Camada de Negócio (Regras, validações, agenda e indicadores)
├── funcional/         # Interfaces funcionais (Predicate, Comparator, Function) e processamento genérico
├── repositorios/      # Camada de Acesso a Dados (Spring Data JPA)
├── entidades/         # Camada de Domínio / Entidades ORM (JPA)
├── dtos/              # Objetos de Transferência de Dados (Data Transfer Objects)
└── excecoes/          # Tratamento Global de Erros e Exceções Customizadas
```

### 1. Camada de Controladores (`controladores`)
* Responsável por expor os endpoints HTTP e receber as requisições REST.
* Injeção de dependências via construtor.
* Validação de entrada utilizando anotações do Bean Validation (`@Valid`, `@NotBlank`, `@NotNull`, `@Email`).
* Retorna códigos de status HTTP adequados (`200 OK`, `201 CREATED`, `400 BAD REQUEST`, `404 NOT FOUND`).

### 2. Camada de Serviços (`servicos`)
* Centraliza toda a lógica de negócio (e.g., choque de horários e capacidade máxima de leitos).
* Controle transacional (`@Transactional` e `@Transactional(readOnly = true)`).
* Conversão entre entidades e DTOs.

### 3. Camada de Repositórios (`repositorios`)
* Interfaces estendendo `JpaRepository` com queries derivadas e JPQL.

### 4. Camada de Entidades (`entidades`)
* Entidades JPA mapeadas para banco relacional com herança polimórfica (`SINGLE_TABLE`) e enums para controle de estado.

### 5. Camada de DTOs (`dtos`)
* Objetos que isolam a camada de dados da camada de apresentação, evitando acoplamento excessivo.

### 6. Tratamento de Exceções (`excecoes`)
* Todas as exceções personalizadas estendem `HospitalException` e informam o seu `TipoErro` (código HTTP, título e código estável). O `GlobalExceptionHandler` (`@RestControllerAdvice`) trata todas com **um único método**, então uma exceção nova passa a ser tratada sem alterar o handler.
* Toda resposta de erro tem o mesmo JSON (`RespostaErro`): `timestamp`, `status`, `error` (título), `codigo` (identificador estável para o front-end), `message`, `path` e, em erros de validação, `errors` por campo.

  ```json
  { "status": 422, "error": "Profissional incompatível", "codigo": "PROFISSIONAL_INCOMPATIVEL",
    "message": "Consulta especializada exige um profissional da categoria Especialista. O profissional Dra. Ana é da categoria Clínico geral.",
    "path": "/consultas" }
  ```

  | Status | `codigo` | Exceção / situação |
  |---|---|---|
  | `400` | `REGRA_NEGOCIO` | `RegraNegocioException` |
  | `400` | `DADOS_INVALIDOS` · `REQUISICAO_INVALIDA` · `PARAMETRO_INVALIDO` | Campos inválidos · JSON malformado · parâmetro com valor inválido |
  | `404` | `RECURSO_NAO_ENCONTRADO` · `ROTA_NAO_ENCONTRADA` | `RecursoNaoEncontradoException` · rota inexistente |
  | `405` | `METODO_NAO_PERMITIDO` | Método HTTP não permitido |
  | `409` | `CHOQUE_HORARIO` | `ChoqueHorarioException` (agenda do profissional) |
  | `409` | `ATENDIMENTO_INDISPONIVEL` | `AtendimentoIndisponivelException` (agenda do paciente ou sala cirúrgica) |
  | `409` | `QUARTO_INDISPONIVEL` · `QUARTO_SEM_VAGAS` | `QuartoIndisponivelException` · `QuartoSemVagasException` |
  | `409` | `VIOLACAO_INTEGRIDADE` · `CONFLITO_CONCORRENCIA` | Restrição do banco · alteração simultânea |
  | `415` | `MIDIA_NAO_SUPORTADA` | Corpo que não é JSON |
  | `422` | `PROFISSIONAL_INCOMPATIVEL` | `ProfissionalIncompativelException` |
  | `500` | `ERRO_INTERNO` | Erro inesperado (detalhes apenas no log do servidor) |

* **Padrão das mensagens:** frase completa terminada em ponto, que identifica o recurso e o motivo, sem detalhes técnicos. As mensagens de "não encontrado" são geradas por `TipoRecurso` (ex.: `Paciente não encontrado com ID: 5.`, `Internação não encontrada com ID: 3.`).

---

## ⚙️ Regras de Negócio do Sistema

1. **Pacientes (`PacienteService`)**:
   * Campos obrigatórios: Nome, CPF e Data de Nascimento.
   * CPF validado pelos dígitos verificadores, aceito com ou sem máscara e sempre gravado como `000.000.000-00` (classe `Cpf`). CPF único no sistema, também na atualização.
   * Data de nascimento no passado e idade máxima de 130 anos. A idade é calculada e devolvida pela API.
   * Pacientes com consultas, internações ou cirurgias registradas **não podem ser excluídos** (preservação do histórico).

2. **Profissionais de Saúde (`ProfissionalSaudeService`) — Compatibilidade e habilitação**:
   * Registro profissional (CRM) único. Campos obrigatórios: nome, registro e categoria (`CLINICO_GERAL`, `ESPECIALISTA`, `CIRURGIAO`), que não pode ser alterada depois do cadastro.
   * Especialistas e cirurgiões (`ProfissionalEspecializado`) exigem **especialidade** e **RQE** (Registro de Qualificação de Especialista, só números). O clínico geral não tem RQE.
   * **Matriz de compatibilidade** (definida em `CategoriaProfissional` e aplicada por `CompatibilidadeProfissional`):

     | Categoria | Rotina | Especializada | Emergência | Cirurgia |
     |---|---|---|---|---|
     | Clínico geral | ✅ | ❌ | ✅ | ❌ |
     | Especialista | ✅ | ✅ na própria especialidade, com RQE | ✅ | ❌ |
     | Cirurgião | ✅ | ❌ | ✅ | ✅ com especialidade cirúrgica e RQE |

   * A compatibilidade é verificada ao agendar ou atualizar consultas e ao agendar cirurgias, **antes de consultar a agenda**; um profissional incompatível ou sem habilitação gera `ProfissionalIncompativelException` (`422`).
   * Um especialista não pode trocar de especialidade enquanto tiver consultas especializadas pendentes (agendadas, confirmadas ou em atendimento) na especialidade antiga (`422`).
   * Especialistas e cirurgiões sem especialidade ou RQE (ex.: cadastrados antes da Sprint 3) aparecem com `habilitacaoPendente: true` na API e com aviso na tela de profissionais; o script `ajuste_banco_sprint3.sql` também os lista.

3. **Quartos (`QuartoService`) — Herança e Polimorfismo**:
   * `Quarto` é abstrato; cada tipo é uma subclasse criada pela fábrica `TipoQuarto.novoQuarto()`:

     | Tipo | Classe | Leitos | Regra específica |
     |---|---|---|---|
     | `ENFERMARIA` | `Enfermaria` | 2 a 8 | — |
     | `APARTAMENTO` | `Apartamento` | 1 a 2 | Atributo `permiteAcompanhante` (padrão: sim) |
     | `UTI` | `UnidadeTerapiaIntensiva` | 1 a 10 | Internação exige justificativa clínica nas observações |
     | `ISOLAMENTO` | `QuartoIsolamento` | exatamente 1 | Tipo de isolamento obrigatório (`CONTATO`, `GOTICULAS`, `AEROSSOIS`) |
   * Situação (`StatusQuarto`): `DISPONIVEL` e `OCUPADO` são calculadas automaticamente pela ocupação; `EM_MANUTENCAO` é definida manualmente.
   * A ocupação nunca ultrapassa a capacidade máxima: o próprio quarto valida a admissão (`registrarAdmissao`, padrão *Template Method*) e lança `QuartoSemVagasException` (subclasse de `QuartoLotadoException`).
   * Só quartos vazios entram em manutenção; quartos em manutenção não recebem internações.
   * A capacidade não pode ser reduzida abaixo da ocupação atual nem sair da faixa do tipo.
   * Número de identificação único. Quartos com internações registradas não podem ser excluídos.
   * Controle de concorrência otimista (`@Version`): duas internações simultâneas no último leito não ultrapassam a capacidade.

4. **Consultas e Atendimentos (`ConsultaService`)**:
   * Prevenção de choque de horários (janela mínima de 30 minutos por profissional).
   * Validação obrigatória da existência do paciente e do médico responsável.
   * **Modalidades de Atendimento (Herança e Polimorfismo)**:
     * **Consulta de Rotina**: Destinada à avaliação geral do paciente. Requer motivo da consulta e permite anotações médicas após a realização.
     * **Consulta Especializada**: Associada a uma especialidade médica. Exige obrigatoriamente que a área de atuação do médico seja compatível com a especialidade solicitada.
     * **Atendimento de Emergência**: Atendimento imediato classificado por prioridade (`BAIXA`, `MODERADA`, `ALTA`, `CRITICA`). Permite identificar pacientes aguardando avaliação versus já em atendimento ou concluídos.
   * **Máquina de Situações da Consulta (`SituacaoConsulta`)**:
     * Estados: `AGENDADA`, `CONFIRMADA`, `EM_ATENDIMENTO`, `CONCLUIDA`, `CANCELADA`, `NAO_COMPARECEU`.
     * Transições controladas: apenas consultas em atendimento podem ser concluídas; consultas agendadas ou confirmadas podem ser canceladas ou marcadas como não compareceu; consultas finalizadas (`CONCLUIDA`, `CANCELADA`, `NAO_COMPARECEU`) não permitem alteração de status.

5. **Internações (`InternacaoService`)**:
   * Verificação de vaga e dos requisitos do tipo de quarto antes de internar (feita pelo próprio `Quarto`, lançando `QuartoSemVagasException` quando sem vagas).
   * A data prevista de alta não pode ser anterior à data de entrada.
   * Controle automático de ocupação (incremento na entrada e decremento na alta com atualização imediata da disponibilidade do quarto).
   * Bloqueio de internações simultâneas para o mesmo paciente.
   * Manutenção do histórico completo de internações (datas de entrada, saída e quartos utilizados), com consultas por paciente, quarto, período e filtragem dinâmica via `Predicate<Internacao>`.

6. **Histórico Médico (`HistoricoMedicoService`)**:
   * Consolidação de todas as consultas, internações e procedimentos cirúrgicos do paciente em um único prontuário.

---

## 🚀 Endpoints da API REST

### 👤 Pacientes (`/pacientes`)
* `POST /pacientes` — Cadastrar um novo paciente.
* `GET /pacientes` — Listar todos os pacientes (ordem alfabética). Filtro opcional: `?nome=` (parte do nome).
* `GET /pacientes/{id}` — Buscar paciente por ID.
* `GET /pacientes/cpf/{cpf}` — Buscar paciente por CPF (com ou sem máscara).
* `PUT /pacientes/{id}` — Atualizar os dados do paciente.
* `DELETE /pacientes/{id}` — Excluir paciente (somente sem histórico).

### 🩺 Profissionais de Saúde (`/profissionais`)
* `POST /profissionais` — Cadastrar um novo profissional de saúde.
* `GET /profissionais` — Listar todos os profissionais de saúde.
* `GET /profissionais/{id}` — Buscar profissional por ID.
* `GET /profissionais/especialidade/{especialidade}` — Pesquisar especialistas por área.
* `GET /profissionais/aptos?modalidade=ESPECIALIZADA&especialidade=Cardiologia` — Profissionais aptos para a modalidade (e especialidade) informada, segundo a matriz de compatibilidade.
* `GET /profissionais/aptos/cirurgia` — Cirurgiões habilitados (especialidade cirúrgica e RQE) para procedimentos.
* `PUT /profissionais/{id}` — Atualizar os dados do profissional sem alterar sua categoria.
* `DELETE /profissionais/{id}` — Excluir profissional somente quando não houver histórico associado.

### 🚪 Quartos (`/quartos`)
* `POST /quartos` — Cadastrar um novo quarto. Corpo: `numeroIdentificacao`, `andar`, `capacidadeMaxima`, `tipo` (padrão `ENFERMARIA`) e, conforme o tipo, `permiteAcompanhante` ou `tipoIsolamento`.
* `GET /quartos` — Listar quartos. Filtros opcionais: `?tipo=UTI&andar=2&situacao=DISPONIVEL`.
* `GET /quartos/disponiveis` — Listar quartos com leitos livres. Filtro opcional: `?tipo=`.
* `GET /quartos/ocupacao` — Painel de ocupação (leitos totais, ocupados, disponíveis e taxa de ocupação, geral e por tipo).
* `GET /quartos/{id}` — Buscar quarto por ID.
* `GET /quartos/{id}/disponibilidade` — Verificar disponibilidade e quantidade de leitos livres do quarto.
* `GET /quartos/{id}/internacoes` — Internações em andamento no quarto (quem ocupa os leitos).
* `PUT /quartos/{id}` — Atualizar número, andar, capacidade e atributos do tipo.
* `PUT /quartos/{id}/manutencao` — Colocar o quarto (vazio) em manutenção.
* `PUT /quartos/{id}/liberar` — Liberar o quarto da manutenção.
* `DELETE /quartos/{id}` — Excluir quarto (somente se nunca teve internações).

### 📅 Consultas (`/consultas`)
* `POST /consultas` — Agendar nova consulta médica (rotina, especializada ou emergência).
* `GET /consultas` — Listar consultas com filtros opcionais combináveis via `Predicate` (`?pacienteId=&profissionalId=&situacao=&modalidade=&inicio=&fim=&ordenarPorPrioridade=`).
* `GET /consultas/{id}` — Buscar consulta por ID.
* `GET /consultas/paciente/{pacienteId}` — Listar consultas de um paciente.
* `GET /consultas/profissional/{profissionalId}` — Listar consultas de um profissional.
* `GET /consultas/situacao/{situacao}` — Filtrar consultas por situação (`AGENDADA`, `CONFIRMADA`, `EM_ATENDIMENTO`, etc.).
* `GET /consultas/modalidade/{modalidade}` — Filtrar consultas por modalidade (`ROTINA`, `ESPECIALIZADA`, `EMERGENCIA`).
* `GET /consultas/emergencias/aguardando` — Listar atendimentos de emergência aguardando avaliação médica.
* `GET /consultas/emergencias/prioridade` — Listar atendimentos de emergência ordenados por prioridade (`CRITICA` → `ALTA` → `MODERADA` → `BAIXA`) via `Comparator` (`?apenasAguardando=true|false`).
* `PUT /consultas/{id}/confirmar` — Confirmar presença na consulta agendada.
* `PUT /consultas/{id}/iniciar` — Iniciar atendimento médico (passa para `EM_ATENDIMENTO`).
* `PUT /consultas/{id}/concluir` — Concluir atendimento médico registrando observações clínicas.
* `PUT /consultas/{id}/finalizar` — Alias/compatibilidade para conclusão do atendimento.
* `PUT /consultas/{id}/nao-compareceu` — Registrar não comparecimento do paciente.
* `PUT /consultas/{id}/cancelar` — Cancelar uma consulta.
* `PUT /consultas/{id}` — Atualizar os dados de uma consulta ainda não finalizada.
* `DELETE /consultas/{id}` — Cancelar logicamente e preservar o histórico.

### 🏥 Internações (`/internacoes`)
* `POST /internacoes` — Registrar internação hospitalar.
* `GET /internacoes` — Listar todas as internações.
* `GET /internacoes/em-andamento` — Listar internações ativas.
* `GET /internacoes/status/{status}` — Filtrar por situação, inclusive `CANCELADA`.
* `GET /internacoes/{id}` — Buscar internação por ID.
* `GET /internacoes/paciente/{pacienteId}` — Listar internações de um paciente.
* `GET /internacoes/paciente/{pacienteId}/historico` — Consultar histórico ordenado de internações de um paciente.
* `GET /internacoes/quarto/{quartoId}` — Consultar histórico de internações de um quarto específico.
* `GET /internacoes/periodo` — Consultar histórico de internações por intervalo de datas (`inicio` e `fim`).
* `PUT /internacoes/{id}/alta` — Dar alta médica ao paciente (aceita `observacoesAlta` opcional) liberando o leito e atualizando a disponibilidade do quarto.
* `PUT /internacoes/{id}/cancelar` — Cancelar internação ativa liberando o leito.
* `PUT /internacoes/{id}` — Atualizar observações e previsão de alta da internação.
* `DELETE /internacoes/{id}` — Cancelar logicamente e preservar o histórico.

### 🔬 Procedimentos Cirúrgicos (`/procedimentos`)
* `POST /procedimentos` — Agendar novo procedimento cirúrgico.
* `GET /procedimentos` — Listar todos os procedimentos cirúrgicos.
* `GET /procedimentos/{id}` — Buscar procedimento cirúrgico por ID.
* `GET /procedimentos/paciente/{pacienteId}` — Listar procedimentos cirúrgicos de um paciente.
* `GET /procedimentos/cirurgiao/{cirurgiaoId}` — Listar procedimentos cirúrgicos de um cirurgião.
* `PUT /procedimentos/{id}/iniciar` — Iniciar cirurgia agendada (passa para EM_ANDAMENTO).
* `PUT /procedimentos/{id}/concluir` — Concluir cirurgia em andamento com horário de término e observações.
* `PUT /procedimentos/{id}/cancelar` — Cancelar cirurgia agendada ou em andamento.

### 📂 Histórico Médico (`/historico`)
* `GET /historico/paciente/{pacienteId}` — Obter prontuário consolidado do paciente.

### 🔎 Atendimentos Unificados (`/atendimentos`)
* `GET /atendimentos` — Filtrar atendimentos (consultas e cirurgias) com composição de `Predicate` (`?pacienteId=&profissionalId=&situacao=&modalidade=&inicio=&fim=`).
* `GET /atendimentos/paciente/{pacienteId}` — Consultar todos os atendimentos de determinado paciente.
* `GET /atendimentos/profissional/{profissionalId}` — Filtrar atendimentos por profissional responsável.
* `GET /atendimentos/situacao/{situacao}` — Filtrar atendimentos por situação.
* `GET /atendimentos/emergencias/prioridade` — Ordenar atendimentos de emergência conforme classificação de prioridade (`?apenasAguardando=true|false`).

### 📊 Indicadores Gerenciais (`/indicadores`)
* `GET /indicadores/painel` — Painel consolidado com todos os indicadores (`?inicio=&fim=&apenasConcluidas=`).
* `GET /indicadores/consultas-por-periodo` — Quantidade de consultas em determinado período (`?inicio=&fim=&apenasConcluidas=`).
* `GET /indicadores/atendimentos-por-modalidade` — Quantidade de atendimentos agrupados por modalidade (`ROTINA`, `ESPECIALIZADA`, `EMERGENCIA`, `CIRURGIA`).
* `GET /indicadores/quartos` — Quantidade de quartos disponíveis, ocupados, em manutenção e taxa de ocupação.
* `GET /indicadores/atendimentos-por-profissional` — Quantidade de atendimentos por profissional de saúde (total, consultas e cirurgias).

---

## 🛠️ Tecnologias e Dependências

* **Java 17** (LTS)
* **Spring Boot 3.2.3** (Spring Web, Spring Data JPA, Spring Validation)
* **PostgreSQL (Supabase)** (Banco de dados relacional em produção/desenvolvimento — justificativa da escolha em [`docs/BANCO_DE_DADOS.md`](docs/BANCO_DE_DADOS.md))
* **H2 Database** (Banco de dados em memória para execução isolada e rápida da suíte de testes)
* **JUnit 5, Mockito & MockMvc** (Testes unitários de serviços e testes automatizados de integração da API REST)
* **HTML5 / CSS3 / JavaScript** (front-end responsivo integrado à API REST)
* **Maven** (Gerenciador de dependências e build)

---

## 💻 Como Executar a Aplicação

### Pré-requisitos
* Java JDK 17 ou superior.
* Maven instalado (ou executar diretamente via IDE).

### Configuração do Banco de Dados (PostgreSQL / Supabase)
A aplicação está configurada para conectar ao PostgreSQL hospedado no Supabase (`shluawyyxdnitwcaagwx`). As propriedades no `src/main/resources/application.properties` podem ser customizadas diretamente ou via variáveis de ambiente:

* `DB_URL`: URL JDBC do PostgreSQL (padrão: `jdbc:postgresql://db.shluawyyxdnitwcaagwx.supabase.co:5432/postgres?sslmode=require`)
* `DB_USERNAME`: Usuário do banco (padrão: `postgres`)
* `DB_PASSWORD`: Senha do banco definida no Supabase
> **Banco criado em versões anteriores?** Execute [`docs/sql/ajuste_banco_sprint2.sql`](docs/sql/ajuste_banco_sprint2.sql) e depois [`docs/sql/ajuste_banco_sprint3.sql`](docs/sql/ajuste_banco_sprint3.sql) no SQL Editor do Supabase. O esquema é apenas validado (`ddl-auto=validate`), então a aplicação não inicia sem essas colunas (detalhes em [`docs/BANCO_DE_DADOS.md`](docs/BANCO_DE_DADOS.md)).

### Executar a API e o Front-end
```bash
mvn spring-boot:run
```

Sem acesso ao Supabase, use o perfil `h2` (banco em memória, zerado a cada execução; console em `http://localhost:8080/h2-console`):
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

* **Front-end**: Acesse `http://localhost:8080/` no navegador.
* **API REST**: Endpoints disponíveis na porta `8080` (`/pacientes`, `/profissionais`, `/consultas`, `/procedimentos`, `/internacoes`, `/quartos`, `/atendimentos`, `/indicadores`, `/historico`).

### Executar os Testes Automatizados (Serviços e API REST)
Os testes utilizam automaticamente o banco H2 em memória, garantindo execução rápida, idempotente e sem dependência de rede. A suíte inclui testes unitários (entidades e services, com Mockito), testes de controller (`@WebMvcTest`), testes de repositório (`@DataJpaTest`) e testes de integração da API completa (`HospitalApiIntegrationTest`, com `@SpringBootTest`), que também garantem que a aplicação consegue iniciar:
```bash
mvn test
```
