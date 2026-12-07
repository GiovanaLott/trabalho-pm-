package com.hospital.controladores;

import com.hospital.dtos.AtendimentoResumoDTO;
import com.hospital.dtos.ConsultaDTO;
import com.hospital.entidades.ModalidadeAtendimento;
import com.hospital.entidades.PrioridadeAtendimento;
import com.hospital.entidades.SituacaoConsulta;
import com.hospital.servicos.IndicadoresService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AtendimentoController.class)
class AtendimentoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private IndicadoresService indicadoresService;

    @Test
    @DisplayName("GET /atendimentos/paciente/{id} deve retornar atendimentos do paciente")
    void deveBuscarAtendimentosPorPaciente() throws Exception {
        AtendimentoResumoDTO resumo = new AtendimentoResumoDTO(
                1L, "CONSULTA", "ROTINA", 5L, "Ana", 10L, "Dr. Carlos",
                LocalDateTime.of(2026, 12, 10, 9, 0), 30, "AGENDADA", "Rotina", null, null);
        when(indicadoresService.buscarAtendimentosPorPaciente(5L)).thenReturn(List.of(resumo));

        mockMvc.perform(get("/atendimentos/paciente/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].pacienteNome").value("Ana"));
    }

    @Test
    @DisplayName("GET /atendimentos/profissional/{id} deve filtrar atendimentos por profissional")
    void deveFiltrarAtendimentosPorProfissional() throws Exception {
        AtendimentoResumoDTO resumo = new AtendimentoResumoDTO(
                2L, "CIRURGIA", "CIRURGIA", 5L, "Ana", 30L, "Dr. Marcos",
                LocalDateTime.of(2026, 12, 15, 14, 0), 60, "AGENDADA", "Apendicectomia", null, null);
        when(indicadoresService.filtrarAtendimentosPorProfissional(30L)).thenReturn(List.of(resumo));

        mockMvc.perform(get("/atendimentos/profissional/30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipoAtendimento").value("CIRURGIA"))
                .andExpect(jsonPath("$[0].profissionalNome").value("Dr. Marcos"));
    }

    @Test
    @DisplayName("GET /atendimentos/situacao/{situacao} deve filtrar atendimentos por situação")
    void deveFiltrarAtendimentosPorSituacao() throws Exception {
        AtendimentoResumoDTO resumo = new AtendimentoResumoDTO(
                1L, "CONSULTA", "ESPECIALIZADA", 5L, "Ana", 20L, "Dra. Helena",
                LocalDateTime.of(2026, 12, 11, 10, 0), 30, "CONCLUIDA", "Avaliação", null, "Cardiologia");
        when(indicadoresService.filtrarAtendimentosPorSituacao("CONCLUIDA")).thenReturn(List.of(resumo));

        mockMvc.perform(get("/atendimentos/situacao/CONCLUIDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].situacao").value("CONCLUIDA"));
    }

    @Test
    @DisplayName("GET /atendimentos/emergencias/prioridade deve retornar emergências ordenadas")
    void deveListarEmergenciasOrdenadasPorPrioridade() throws Exception {
        ConsultaDTO critica = new ConsultaDTO();
        critica.setId(10L);
        critica.setModalidade(ModalidadeAtendimento.EMERGENCIA);
        critica.setPrioridade(PrioridadeAtendimento.CRITICA);
        critica.setSituacao(SituacaoConsulta.AGENDADA);

        when(indicadoresService.listarEmergenciasOrdenadasPorPrioridade(true)).thenReturn(List.of(critica));

        mockMvc.perform(get("/atendimentos/emergencias/prioridade").param("apenasAguardando", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].prioridade").value("CRITICA"));
    }
}
