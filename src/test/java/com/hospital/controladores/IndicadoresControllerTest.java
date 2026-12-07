package com.hospital.controladores;

import com.hospital.dtos.ConsultasPorPeriodoDTO;
import com.hospital.dtos.IndicadorModalidadeDTO;
import com.hospital.dtos.IndicadorProfissionalDTO;
import com.hospital.dtos.IndicadorQuartosDTO;
import com.hospital.dtos.PainelIndicadoresDTO;
import com.hospital.entidades.CategoriaProfissional;
import com.hospital.entidades.SituacaoConsulta;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.servicos.IndicadoresService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IndicadoresController.class)
class IndicadoresControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private IndicadoresService indicadoresService;

    @Test
    @DisplayName("GET /indicadores/consultas-por-periodo deve retornar total e breakdown por situação")
    void deveRetornarConsultasPorPeriodo() throws Exception {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 31, 23, 59);
        ConsultasPorPeriodoDTO dto = new ConsultasPorPeriodoDTO(
                inicio, fim, false, 5L, Map.of(SituacaoConsulta.CONCLUIDA, 3L, SituacaoConsulta.AGENDADA, 2L));

        when(indicadoresService.consultarQuantidadeConsultasPorPeriodo(inicio, fim, false)).thenReturn(dto);

        mockMvc.perform(get("/indicadores/consultas-por-periodo")
                        .param("inicio", "2026-12-01T00:00:00")
                        .param("fim", "2026-12-31T23:59:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalConsultas").value(5))
                .andExpect(jsonPath("$.porSituacao.CONCLUIDA").value(3));
    }

    @Test
    @DisplayName("GET /indicadores/consultas-por-periodo deve retornar 400 quando período for inválido")
    void deveRetornar400QuandoPeriodoInvalido() throws Exception {
        when(indicadoresService.consultarQuantidadeConsultasPorPeriodo(any(), any(), eq(false)))
                .thenThrow(new RegraNegocioException("A data final do período não pode ser anterior à data inicial."));

        mockMvc.perform(get("/indicadores/consultas-por-periodo")
                        .param("inicio", "2026-12-31T00:00:00")
                        .param("fim", "2026-12-01T00:00:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A data final do período não pode ser anterior à data inicial."));
    }

    @Test
    @DisplayName("GET /indicadores/atendimentos-por-modalidade deve listar todas as modalidades")
    void deveRetornarAtendimentosPorModalidade() throws Exception {
        when(indicadoresService.consultarAtendimentosPorModalidade(isNull())).thenReturn(List.of(
                new IndicadorModalidadeDTO("ROTINA", "Consulta de rotina", 4L),
                new IndicadorModalidadeDTO("EMERGENCIA", "Atendimento de emergência", 2L)));

        mockMvc.perform(get("/indicadores/atendimentos-por-modalidade"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].modalidade").value("ROTINA"))
                .andExpect(jsonPath("$[0].quantidade").value(4));
    }

    @Test
    @DisplayName("GET /indicadores/quartos deve retornar quantidades de quartos disponíveis e ocupados")
    void deveRetornarIndicadorQuartos() throws Exception {
        IndicadorQuartosDTO dto = new IndicadorQuartosDTO(10, 6, 3, 1, 5, 25, 10, 12, 40.0);
        when(indicadoresService.consultarIndicadorQuartos()).thenReturn(dto);

        mockMvc.perform(get("/indicadores/quartos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuartos").value(10))
                .andExpect(jsonPath("$.quartosDisponiveis").value(6))
                .andExpect(jsonPath("$.quartosOcupados").value(3))
                .andExpect(jsonPath("$.taxaOcupacaoPercentual").value(40.0));
    }

    @Test
    @DisplayName("GET /indicadores/atendimentos-por-profissional deve retornar ranking por profissional")
    void deveRetornarAtendimentosPorProfissional() throws Exception {
        when(indicadoresService.consultarAtendimentosPorProfissional(isNull())).thenReturn(List.of(
                new IndicadorProfissionalDTO(10L, "Dr. Pedro", CategoriaProfissional.CLINICO_GERAL, null, 7L, 7L, 0L)));

        mockMvc.perform(get("/indicadores/atendimentos-por-profissional"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nomeProfissional").value("Dr. Pedro"))
                .andExpect(jsonPath("$[0].totalAtendimentos").value(7));
    }

    @Test
    @DisplayName("GET /indicadores/painel deve consolidar todos os indicadores")
    void deveRetornarPainelConsolidado() throws Exception {
        PainelIndicadoresDTO painel = new PainelIndicadoresDTO(
                new ConsultasPorPeriodoDTO(LocalDateTime.of(2026, 12, 1, 0, 0),
                        LocalDateTime.of(2026, 12, 31, 23, 59), false, 3L, Map.of()),
                List.of(new IndicadorModalidadeDTO("ROTINA", "Consulta de rotina", 3L)),
                new IndicadorQuartosDTO(5, 4, 1, 0, 1, 10, 2, 8, 20.0),
                List.of());

        when(indicadoresService.gerarPainelIndicadores(isNull(), isNull(), eq(false))).thenReturn(painel);

        mockMvc.perform(get("/indicadores/painel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consultasPorPeriodo.totalConsultas").value(3))
                .andExpect(jsonPath("$.quartos.quartosDisponiveis").value(4));
    }
}
