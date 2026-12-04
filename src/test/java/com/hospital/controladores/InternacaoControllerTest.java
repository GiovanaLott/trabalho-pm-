package com.hospital.controladores;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.dtos.InternacaoDTO;
import com.hospital.dtos.InternacaoRequestDTO;
import com.hospital.dtos.PacienteDTO;
import com.hospital.dtos.QuartoDTO;
import com.hospital.entidades.StatusInternacao;
import com.hospital.excecoes.QuartoLotadoException;
import com.hospital.excecoes.QuartoSemVagasException;
import com.hospital.servicos.InternacaoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InternacaoController.class)
class InternacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private InternacaoService internacaoService;

    @Test
    @DisplayName("Deve registrar internacao com sucesso e retornar 201 Created")
    void deveRegistrarInternacaoComSucesso() throws Exception {
        InternacaoRequestDTO request = new InternacaoRequestDTO(1L, 2L, 3L, LocalDateTime.now(), LocalDate.now().plusDays(3), "Observacao");

        InternacaoDTO response = new InternacaoDTO();
        response.setId(10L);
        PacienteDTO paciente = new PacienteDTO();
        paciente.setId(1L);
        response.setPaciente(paciente);

        QuartoDTO quarto = new QuartoDTO();
        quarto.setId(3L);
        response.setQuarto(quarto);

        response.setDataEntrada(LocalDateTime.now());
        response.setStatus(StatusInternacao.EM_ANDAMENTO);

        when(internacaoService.realizarInternacao(any(InternacaoRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/internacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
    }

    @Test
    @DisplayName("Deve retornar 400 Bad Request ao tentar internar em quarto lotado")
    void deveRetornarErroQuandoQuartoEstiverLotado() throws Exception {
        InternacaoRequestDTO request = new InternacaoRequestDTO(1L, 2L, 3L, LocalDateTime.now(), LocalDate.now().plusDays(3), "Observacao");

        when(internacaoService.realizarInternacao(any(InternacaoRequestDTO.class)))
                .thenThrow(new QuartoLotadoException("O quarto atingiu sua capacidade máxima de leitos."));

        mockMvc.perform(post("/internacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflito de regra de negócio"))
                .andExpect(jsonPath("$.message").value("O quarto atingiu sua capacidade máxima de leitos."));
    }

    @Test
    @DisplayName("Deve dar alta hospitalar e retornar status 200 OK")
    void deveDarAltaComSucesso() throws Exception {
        InternacaoDTO response = new InternacaoDTO();
        response.setId(10L);
        response.setStatus(StatusInternacao.ALTA);

        when(internacaoService.darAlta(10L)).thenReturn(response);

        mockMvc.perform(put("/internacoes/10/alta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ALTA"));
    }

    @Test
    @DisplayName("Deve listar internacoes em andamento")
    void deveListarInternacoesEmAndamento() throws Exception {
        InternacaoDTO dto = new InternacaoDTO();
        dto.setId(1L);
        when(internacaoService.listarEmAndamento()).thenReturn(List.of(dto));

        mockMvc.perform(get("/internacoes/em-andamento"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Deve filtrar internações por status, inclusive canceladas")
    void deveListarInternacoesPorStatus() throws Exception {
        InternacaoDTO dto = new InternacaoDTO();
        dto.setId(1L);
        dto.setStatus(StatusInternacao.CANCELADA);
        when(internacaoService.listarPorStatus(StatusInternacao.CANCELADA)).thenReturn(List.of(dto));

        mockMvc.perform(get("/internacoes/status/CANCELADA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("CANCELADA"));
    }

    @Test
    @DisplayName("Deve cancelar internação e retornar 200 OK")
    void deveCancelarInternacaoComSucesso() throws Exception {
        InternacaoDTO response = new InternacaoDTO();
        response.setId(10L);
        response.setStatus(StatusInternacao.CANCELADA);

        when(internacaoService.cancelarInternacao(10L)).thenReturn(response);

        mockMvc.perform(put("/internacoes/10/cancelar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
    }

    @Test
    @DisplayName("DELETE deve cancelar internação sem remover o histórico")
    void deveCancelarInternacaoLogicamenteComDelete() throws Exception {
        mockMvc.perform(delete("/internacoes/10"))
                .andExpect(status().isNoContent());

        verify(internacaoService).cancelarInternacao(10L);
    }

    @Test
    @DisplayName("Deve atualizar informações permitidas da internação e retornar 200 OK")
    void deveAtualizarInformacoesInternacaoComSucesso() throws Exception {
        com.hospital.dtos.InternacaoUpdateDTO updateDTO = new com.hospital.dtos.InternacaoUpdateDTO(
                LocalDate.now().plusDays(5), "Nova observação atualizada"
        );

        InternacaoDTO response = new InternacaoDTO();
        response.setId(10L);
        response.setObservacoes("Nova observação atualizada");

        when(internacaoService.atualizarInformacoes(eq(10L), any(com.hospital.dtos.InternacaoUpdateDTO.class)))
                .thenReturn(response);

        mockMvc.perform(put("/internacoes/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.observacoes").value("Nova observação atualizada"));
    }

    @Test
    @DisplayName("Deve retornar 409 Conflict quando lançar QuartoSemVagasException")
    void deveRetornar409ParaQuartoSemVagasException() throws Exception {
        InternacaoRequestDTO request = new InternacaoRequestDTO(1L, 2L, 3L, LocalDateTime.now(), LocalDate.now().plusDays(3), "Observacao");

        when(internacaoService.realizarInternacao(any(InternacaoRequestDTO.class)))
                .thenThrow(new QuartoSemVagasException("101-A", 2));

        mockMvc.perform(post("/internacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Conflito de regra de negócio"))
                .andExpect(jsonPath("$.message").value("O quarto 101-A não possui vagas disponíveis (capacidade máxima: 2 leito(s))."));
    }

    @Test
    @DisplayName("Deve consultar histórico de internações por paciente e por quarto")
    void deveConsultarHistoricoPorPacienteEPorQuarto() throws Exception {
        InternacaoDTO dto = new InternacaoDTO();
        dto.setId(7L);
        dto.setStatus(StatusInternacao.ALTA);

        when(internacaoService.buscarHistoricoPorPaciente(1L)).thenReturn(List.of(dto));
        when(internacaoService.buscarHistoricoPorQuarto(3L)).thenReturn(List.of(dto));

        mockMvc.perform(get("/internacoes/paciente/1/historico"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(7L));

        mockMvc.perform(get("/internacoes/quarto/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("ALTA"));
    }
}
