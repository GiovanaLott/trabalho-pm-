package com.hospital.entidades;

import com.hospital.excecoes.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class InternacaoTest {

    private Paciente paciente;
    private ProfissionalSaude profissional;
    private Quarto quarto;
    private LocalDateTime dataEntrada;

    @BeforeEach
    void setUp() {
        paciente = new Paciente(1L, "Ana Costa", "529.982.247-25", LocalDate.of(1988, 3, 12), "31999990000", "Rua B", "ana@email.com");
        profissional = new ClinicoGeral(1L, "Dr. Carlos", "CRM54321", "31988881111", "carlos@hospital.com");
        quarto = new Enfermaria(1L, "105-A", 1, 2, 1, StatusQuarto.DISPONIVEL);
        dataEntrada = LocalDateTime.of(2026, 11, 10, 9, 0);
    }

    @Test
    @DisplayName("Deve validar datas corretamente quando previsão de alta é posterior à entrada")
    void validarDatas_ComSucesso() {
        Internacao internacao = new Internacao(1L, paciente, profissional, quarto, dataEntrada,
                LocalDate.of(2026, 11, 15), null, "Observação clínica", StatusInternacao.EM_ANDAMENTO);

        assertDoesNotThrow(internacao::validarDatas);
        assertTrue(internacao.isEmAndamento());
    }

    @Test
    @DisplayName("Deve lançar exceção quando data prevista de alta for anterior à data de entrada")
    void validarDatas_DeveLancarExcecao_QuandoPrevisaoAnteriorAEntrada() {
        Internacao internacao = new Internacao(1L, paciente, profissional, quarto, dataEntrada,
                LocalDate.of(2026, 11, 5), null, "Observação", StatusInternacao.EM_ANDAMENTO);

        assertThrows(RegraNegocioException.class, internacao::validarDatas);
    }

    @Test
    @DisplayName("Deve registrar alta preenchendo data efetiva, status e observações")
    void registrarAlta_ComSucesso() {
        Internacao internacao = new Internacao(1L, paciente, profissional, quarto, dataEntrada,
                LocalDate.of(2026, 11, 15), null, "Pós-operatório", StatusInternacao.EM_ANDAMENTO);

        LocalDateTime dataAlta = LocalDateTime.of(2026, 11, 14, 16, 30);
        internacao.registrarAlta(dataAlta, "Paciente recuperado");

        assertEquals(StatusInternacao.ALTA, internacao.getStatus());
        assertEquals(dataAlta, internacao.getDataEfetivaAlta());
        assertFalse(internacao.isEmAndamento());
        assertTrue(internacao.getObservacoes().contains("Paciente recuperado"));
    }

    @Test
    @DisplayName("Deve impedir alta quando data efetiva for anterior à data de entrada")
    void registrarAlta_DeveLancarExcecao_QuandoDataAltaAnteriorAEntrada() {
        Internacao internacao = new Internacao(1L, paciente, profissional, quarto, dataEntrada,
                LocalDate.of(2026, 11, 15), null, "Observação", StatusInternacao.EM_ANDAMENTO);

        LocalDateTime dataInvalida = dataEntrada.minusHours(2);
        assertThrows(RegraNegocioException.class, () -> internacao.registrarAlta(dataInvalida, null));
    }

    @Test
    @DisplayName("Deve impedir dar alta em internação já concluída ou cancelada")
    void registrarAlta_DeveLancarExcecao_QuandoNaoEstaEmAndamento() {
        Internacao comAlta = new Internacao(1L, paciente, profissional, quarto, dataEntrada,
                null, dataEntrada.plusDays(2), "Obs", StatusInternacao.ALTA);
        Internacao cancelada = new Internacao(2L, paciente, profissional, quarto, dataEntrada,
                null, null, "Obs", StatusInternacao.CANCELADA);

        assertThrows(RegraNegocioException.class, comAlta::registrarAlta);
        assertThrows(RegraNegocioException.class, cancelada::registrarAlta);
    }

    @Test
    @DisplayName("Deve impedir cancelamento de internação que já recebeu alta ou já cancelada")
    void cancelar_DeveLancarExcecao_QuandoStatusInvalido() {
        Internacao comAlta = new Internacao(1L, paciente, profissional, quarto, dataEntrada,
                null, dataEntrada.plusDays(1), "Obs", StatusInternacao.ALTA);
        Internacao cancelada = new Internacao(2L, paciente, profissional, quarto, dataEntrada,
                null, null, "Obs", StatusInternacao.CANCELADA);

        assertThrows(RegraNegocioException.class, comAlta::cancelar);
        assertThrows(RegraNegocioException.class, cancelada::cancelar);
    }
}
