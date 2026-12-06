package com.hospital.excecoes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Testes unitários do tratamento padronizado de exceções. */
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", "/consultas");
    }

    static Stream<Arguments> excecoesDoSistema() {
        return Stream.of(
                Arguments.of(new RecursoNaoEncontradoException(TipoRecurso.PACIENTE, 9L),
                        HttpStatus.NOT_FOUND, "RECURSO_NAO_ENCONTRADO", "Recurso não encontrado"),
                Arguments.of(new RegraNegocioException("Regra violada."),
                        HttpStatus.BAD_REQUEST, "REGRA_NEGOCIO", "Violação de regra de negócio"),
                Arguments.of(new ProfissionalIncompativelException("Profissional incompatível com a consulta."),
                        HttpStatus.UNPROCESSABLE_ENTITY, "PROFISSIONAL_INCOMPATIVEL", "Profissional incompatível"),
                Arguments.of(new ChoqueHorarioException("Horário ocupado."),
                        HttpStatus.CONFLICT, "CHOQUE_HORARIO", "Conflito de regra de negócio"),
                Arguments.of(new AtendimentoIndisponivelException("Paciente ocupado."),
                        HttpStatus.CONFLICT, "ATENDIMENTO_INDISPONIVEL", "Conflito de regra de negócio"),
                Arguments.of(new QuartoIndisponivelException("Quarto em manutenção."),
                        HttpStatus.CONFLICT, "QUARTO_INDISPONIVEL", "Conflito de regra de negócio"),
                Arguments.of(new QuartoLotadoException("Quarto lotado."),
                        HttpStatus.CONFLICT, "QUARTO_SEM_VAGAS", "Conflito de regra de negócio"),
                Arguments.of(new QuartoSemVagasException("101", 2),
                        HttpStatus.CONFLICT, "QUARTO_SEM_VAGAS", "Conflito de regra de negócio"));
    }

    @ParameterizedTest(name = "{2}")
    @MethodSource("excecoesDoSistema")
    @DisplayName("Cada exceção personalizada gera status, título, código e mensagem padronizados")
    void tratamentoPadronizado(HospitalException excecao, HttpStatus status, String codigo, String titulo) {
        ResponseEntity<RespostaErro> resposta = handler.handleExcecaoDoSistema(excecao, request);
        RespostaErro corpo = resposta.getBody();

        assertEquals(status, resposta.getStatusCode());
        assertNotNull(corpo);
        assertEquals(status.value(), corpo.status());
        assertEquals(titulo, corpo.error());
        assertEquals(codigo, corpo.codigo());
        assertEquals(excecao.getMessage(), corpo.message());
        assertEquals("/consultas", corpo.path());
        assertNotNull(corpo.timestamp());
        assertNull(corpo.errors());
    }

    @Test
    @DisplayName("Exceções mais específicas herdam da regra de negócio e da base comum")
    void hierarquia() {
        assertInstanceOf(RegraNegocioException.class, new ProfissionalIncompativelException("x"));
        assertInstanceOf(RegraNegocioException.class, new AtendimentoIndisponivelException("x"));
        assertInstanceOf(QuartoIndisponivelException.class, new QuartoSemVagasException("x"));
        assertInstanceOf(HospitalException.class, new RecursoNaoEncontradoException("x"));
    }

    @Test
    @DisplayName("Mensagens de recurso não encontrado seguem o mesmo padrão")
    void mensagensDeRecursoNaoEncontrado() {
        assertEquals("Paciente não encontrado com ID: 5.",
                new RecursoNaoEncontradoException(TipoRecurso.PACIENTE, 5L).getMessage());
        assertEquals("Internação não encontrada com ID: 3.",
                new RecursoNaoEncontradoException(TipoRecurso.INTERNACAO, 3L).getMessage());
        assertEquals("Paciente não encontrado com CPF: 529.982.247-25.",
                new RecursoNaoEncontradoException(TipoRecurso.PACIENTE, "CPF", "529.982.247-25").getMessage());
    }

    @Test
    @DisplayName("Violação de integridade vira 409 sem expor detalhes do banco")
    void violacaoDeIntegridade() {
        ResponseEntity<RespostaErro> resposta = handler.handleIntegridade(
                new DataIntegrityViolationException("duplicate key value violates unique constraint \"uk_cpf\""), request);

        assertEquals(HttpStatus.CONFLICT, resposta.getStatusCode());
        assertEquals("VIOLACAO_INTEGRIDADE", resposta.getBody().codigo());
        assertFalse(resposta.getBody().message().contains("uk_cpf"));
    }

    @Test
    @DisplayName("Conflito de concorrência vira 409")
    void conflitoDeConcorrencia() {
        ResponseEntity<RespostaErro> resposta = handler.handleConcorrencia(
                new OptimisticLockingFailureException("versao"), request);

        assertEquals(HttpStatus.CONFLICT, resposta.getStatusCode());
        assertEquals("CONFLITO_CONCORRENCIA", resposta.getBody().codigo());
    }

    @Test
    @DisplayName("Erro inesperado vira 500 com mensagem genérica, sem vazar detalhes internos")
    void erroInesperado() {
        ResponseEntity<RespostaErro> resposta = handler.handleErroInesperado(
                new NullPointerException("campo interno nulo"), request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, resposta.getStatusCode());
        assertEquals("ERRO_INTERNO", resposta.getBody().codigo());
        assertEquals("Ocorreu um erro inesperado. Tente novamente mais tarde.", resposta.getBody().message());
    }

    @Test
    @DisplayName("Todo tipo de erro tem código, título e status definidos")
    void catalogoCompleto() {
        for (TipoErro tipo : TipoErro.values()) {
            assertNotNull(tipo.getStatus(), tipo.name());
            assertFalse(tipo.getTitulo().isBlank(), tipo.name());
            assertEquals(tipo.name(), tipo.getCodigo());
        }
    }
}
