package com.hospital.servicos;

import com.hospital.dtos.InternacaoDTO;
import com.hospital.dtos.InternacaoRequestDTO;
import com.hospital.entidades.*;
import com.hospital.excecoes.QuartoLotadoException;
import com.hospital.excecoes.QuartoSemVagasException;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.repositorios.InternacaoRepository;
import com.hospital.repositorios.PacienteRepository;
import com.hospital.repositorios.ProfissionalSaudeRepository;
import com.hospital.repositorios.QuartoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InternacaoServiceTest {

    @Mock
    private InternacaoRepository internacaoRepository;

    @Mock
    private PacienteRepository pacienteRepository;

    @Mock
    private ProfissionalSaudeRepository profissionalRepository;

    @Mock
    private QuartoRepository quartoRepository;

    @InjectMocks
    private InternacaoService internacaoService;

    private Paciente paciente;
    private ProfissionalSaude profissional;
    private Quarto quarto;

    @BeforeEach
    void setUp() {
        paciente = new Paciente(1L, "João Silva", "123.456.789-00", LocalDate.of(1990, 5, 20), "31999998888", "Rua A", "joao@email.com");
        profissional = new ClinicoGeral(1L, "Dra. Maria", "CRM12345", "31988887777", "maria@hospital.com");
        quarto = new Enfermaria(1L, "101-A", 1, 2, 0, StatusQuarto.DISPONIVEL);
    }

    @Test
    void realizarInternacao_DeveExigirDados() {
        assertThrows(RegraNegocioException.class, () -> internacaoService.realizarInternacao(null));
        verifyNoInteractions(pacienteRepository, profissionalRepository, quartoRepository, internacaoRepository);
    }

    @Test
    void realizarInternacao_ComSucesso() {
        InternacaoRequestDTO dto = new InternacaoRequestDTO(1L, 1L, 1L, LocalDateTime.now(), LocalDate.now().plusDays(5), "Pós-operatório");

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(1L)).thenReturn(Optional.of(quarto));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);

        Internacao internacaoSalva = new Internacao(10L, paciente, profissional, quarto, dto.getDataEntrada(), dto.getDataPrevistaAlta(), null, "Pós-operatório", StatusInternacao.EM_ANDAMENTO);
        when(internacaoRepository.save(any(Internacao.class))).thenReturn(internacaoSalva);

        InternacaoDTO resultado = internacaoService.realizarInternacao(dto);

        assertNotNull(resultado);
        assertEquals(StatusInternacao.EM_ANDAMENTO, resultado.getStatus());
        assertEquals(1, quarto.getOcupacaoAtual());
        verify(quartoRepository, times(1)).save(quarto);
        verify(internacaoRepository, times(1)).save(any(Internacao.class));
    }

    @Test
    void realizarInternacao_DeveLancarExcecao_QuandoQuartoEstiverLotado() {
        quarto.setOcupacaoAtual(2);

        InternacaoRequestDTO dto = new InternacaoRequestDTO(1L, 1L, 1L, LocalDateTime.now(), LocalDate.now().plusDays(5), "Pós-operatório");

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(1L)).thenReturn(Optional.of(quarto));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);

        assertThrows(QuartoLotadoException.class, () -> internacaoService.realizarInternacao(dto));
        verify(internacaoRepository, never()).save(any(Internacao.class));
    }

    @Test
    void darAlta_ComSucesso() {
        quarto.setOcupacaoAtual(1);
        Internacao internacao = new Internacao(10L, paciente, profissional, quarto, LocalDateTime.now().minusDays(3), LocalDate.now(), null, "Observações", StatusInternacao.EM_ANDAMENTO);

        when(internacaoRepository.findById(10L)).thenReturn(Optional.of(internacao));
        when(internacaoRepository.save(any(Internacao.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InternacaoDTO resultado = internacaoService.darAlta(10L);

        assertNotNull(resultado);
        assertEquals(StatusInternacao.ALTA, resultado.getStatus());
        assertNotNull(resultado.getDataEfetivaAlta());
        assertEquals(0, quarto.getOcupacaoAtual());
        verify(quartoRepository, times(1)).save(quarto);
    }

    @Test
    void realizarInternacao_DeveLancarExcecao_QuandoQuartoEstiverIndisponivel() {
        quarto.setSituacao(StatusQuarto.OCUPADO);

        InternacaoRequestDTO dto = new InternacaoRequestDTO(1L, 1L, 1L, LocalDateTime.now(), LocalDate.now().plusDays(5), "Pós-operatório");

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(1L)).thenReturn(Optional.of(quarto));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);

        assertThrows(QuartoLotadoException.class, () -> internacaoService.realizarInternacao(dto));
        verify(internacaoRepository, never()).save(any(Internacao.class));
    }

    @Test
    void darAlta_DeveLancarExcecao_QuandoInternacaoJaRecebeuAlta() {
        Internacao internacao = new Internacao(10L, paciente, profissional, quarto, LocalDateTime.now().minusDays(3), LocalDate.now(), LocalDateTime.now().minusDays(1), "Observações", StatusInternacao.ALTA);

        when(internacaoRepository.findById(10L)).thenReturn(Optional.of(internacao));

        com.hospital.excecoes.RegraNegocioException ex = assertThrows(
                com.hospital.excecoes.RegraNegocioException.class,
                () -> internacaoService.darAlta(10L)
        );

        assertTrue(ex.getMessage().contains("Esta internação já recebeu alta anteriormente"));
        verify(quartoRepository, never()).save(any(Quarto.class));
    }

    @Test
    void cancelarInternacao_DeveLancarExcecao_QuandoJaCancelada() {
        Internacao internacao = new Internacao(10L, paciente, profissional, quarto,
                LocalDateTime.now().minusDays(1), LocalDate.now().plusDays(2), null,
                "Observações", StatusInternacao.CANCELADA);
        when(internacaoRepository.findById(10L)).thenReturn(Optional.of(internacao));

        assertThrows(RegraNegocioException.class, () -> internacaoService.cancelarInternacao(10L));
        verify(quartoRepository, never()).save(any(Quarto.class));
    }

    @Test
    void cancelarInternacao_ComSucesso_DeveDecrementarOcupacaoDoQuarto() {
        quarto.setOcupacaoAtual(1);
        Internacao internacao = new Internacao(10L, paciente, profissional, quarto, LocalDateTime.now().minusDays(1), LocalDate.now().plusDays(2), null, "Observações", StatusInternacao.EM_ANDAMENTO);

        when(internacaoRepository.findById(10L)).thenReturn(Optional.of(internacao));
        when(internacaoRepository.save(any(Internacao.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InternacaoDTO resultado = internacaoService.cancelarInternacao(10L);

        assertNotNull(resultado);
        assertEquals(StatusInternacao.CANCELADA, resultado.getStatus());
        assertEquals(0, quarto.getOcupacaoAtual());
        verify(quartoRepository, times(1)).save(quarto);
        verify(internacaoRepository, times(1)).save(internacao);
    }

    @Test
    void cancelarInternacao_DeveLancarExcecao_QuandoInternacaoJaRecebeuAlta() {
        Internacao internacao = new Internacao(10L, paciente, profissional, quarto, LocalDateTime.now().minusDays(3), LocalDate.now(), LocalDateTime.now(), "Observações", StatusInternacao.ALTA);

        when(internacaoRepository.findById(10L)).thenReturn(Optional.of(internacao));

        com.hospital.excecoes.RegraNegocioException ex = assertThrows(
                com.hospital.excecoes.RegraNegocioException.class,
                () -> internacaoService.cancelarInternacao(10L)
        );

        assertTrue(ex.getMessage().contains("Não é possível cancelar uma internação que já recebeu alta"));
        verify(quartoRepository, never()).save(any(Quarto.class));
    }

    @Test
    void atualizarInformacoes_ComSucesso() {
        Internacao internacao = new Internacao(10L, paciente, profissional, quarto, LocalDateTime.now().minusDays(1), LocalDate.now().plusDays(2), null, "Observação inicial", StatusInternacao.EM_ANDAMENTO);
        com.hospital.dtos.InternacaoUpdateDTO updateDTO = new com.hospital.dtos.InternacaoUpdateDTO(LocalDate.now().plusDays(5), "Nova observação");

        when(internacaoRepository.findById(10L)).thenReturn(Optional.of(internacao));
        when(internacaoRepository.save(any(Internacao.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InternacaoDTO resultado = internacaoService.atualizarInformacoes(10L, updateDTO);

        assertNotNull(resultado);
        assertEquals("Nova observação", resultado.getObservacoes());
        assertEquals(LocalDate.now().plusDays(5), resultado.getDataPrevistaAlta());
    }

    @Test
    void atualizarInformacoes_DeveRejeitarAltaPrevistaAnteriorAEntrada() {
        LocalDateTime entrada = LocalDateTime.now().minusDays(2);
        Internacao internacao = new Internacao(10L, paciente, profissional, quarto, entrada,
                LocalDate.now().plusDays(2), null, "Observação inicial", StatusInternacao.EM_ANDAMENTO);
        com.hospital.dtos.InternacaoUpdateDTO updateDTO = new com.hospital.dtos.InternacaoUpdateDTO(
                entrada.toLocalDate().minusDays(1), "Nova observação");

        when(internacaoRepository.findById(10L)).thenReturn(Optional.of(internacao));

        assertThrows(com.hospital.excecoes.RegraNegocioException.class,
                () -> internacaoService.atualizarInformacoes(10L, updateDTO));
        verify(internacaoRepository, never()).save(any(Internacao.class));
    }

    @Test
    void realizarInternacao_DeveLancarExcecao_QuandoUtiSemJustificativa() {
        Quarto uti = new UnidadeTerapiaIntensiva(2L, "UTI-1", 3, 4, 0, StatusQuarto.DISPONIVEL);
        InternacaoRequestDTO dto = new InternacaoRequestDTO(1L, 1L, 2L, LocalDateTime.now(), LocalDate.now().plusDays(5), null);

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(2L)).thenReturn(Optional.of(uti));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);

        assertThrows(com.hospital.excecoes.RegraNegocioException.class, () -> internacaoService.realizarInternacao(dto));
        assertEquals(0, uti.getOcupacaoAtual());
        verify(internacaoRepository, never()).save(any(Internacao.class));
    }

    @Test
    void realizarInternacao_DeveLancarExcecao_QuandoQuartoEmManutencao() {
        quarto.colocarEmManutencao();
        InternacaoRequestDTO dto = new InternacaoRequestDTO(1L, 1L, 1L, LocalDateTime.now(), LocalDate.now().plusDays(5), "Observação");

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(1L)).thenReturn(Optional.of(quarto));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);

        assertThrows(com.hospital.excecoes.QuartoIndisponivelException.class, () -> internacaoService.realizarInternacao(dto));
        verify(internacaoRepository, never()).save(any(Internacao.class));
    }

    @Test
    void realizarInternacao_DeveLancarExcecao_QuandoAltaPrevistaAntesDaEntrada() {
        InternacaoRequestDTO dto = new InternacaoRequestDTO(1L, 1L, 1L, LocalDateTime.now(), LocalDate.now().minusDays(1), "Observação");

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(1L)).thenReturn(Optional.of(quarto));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);

        assertThrows(com.hospital.excecoes.RegraNegocioException.class, () -> internacaoService.realizarInternacao(dto));
        assertEquals(0, quarto.getOcupacaoAtual());
    }

    @Test
    void realizarInternacao_DeveLancarExcecao_QuandoPacienteJaInternado() {
        InternacaoRequestDTO dto = new InternacaoRequestDTO(1L, 1L, 1L, LocalDateTime.now(), LocalDate.now().plusDays(5), "Observação");

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(1L)).thenReturn(Optional.of(quarto));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(true);

        assertThrows(RegraNegocioException.class, () -> internacaoService.realizarInternacao(dto));
        assertEquals(0, quarto.getOcupacaoAtual());
    }

    @Test
    void realizarInternacao_DeveLancarQuartoSemVagasException_QuandoCapacidadeAtingida() {
        quarto.setOcupacaoAtual(2);
        quarto.setSituacao(StatusQuarto.OCUPADO);
        InternacaoRequestDTO dto = new InternacaoRequestDTO(1L, 1L, 1L, LocalDateTime.now(), LocalDate.now().plusDays(2), "Observação");

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(1L)).thenReturn(Optional.of(quarto));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);

        assertThrows(QuartoSemVagasException.class, () -> internacaoService.realizarInternacao(dto));
        verify(internacaoRepository, never()).save(any(Internacao.class));
    }

    @Test
    void fluxoCompleto_LotarQuartoDarAltaEAtualizarDisponibilidadeParaNovaInternacao() {
        Paciente segundoPaciente = new Paciente(2L, "Maria Souza", "987.654.321-11", LocalDate.of(1985, 8, 10), "31977776666", "Rua B", "maria@email.com");
        Quarto apartamento = new Apartamento(3L, "A-301", 3, 1, 0, StatusQuarto.DISPONIVEL, true);

        when(pacienteRepository.findById(1L)).thenReturn(Optional.of(paciente));
        when(pacienteRepository.findById(2L)).thenReturn(Optional.of(segundoPaciente));
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(3L)).thenReturn(Optional.of(apartamento));
        when(internacaoRepository.existsByPacienteIdAndStatus(1L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);
        when(internacaoRepository.existsByPacienteIdAndStatus(2L, StatusInternacao.EM_ANDAMENTO)).thenReturn(false);
        when(internacaoRepository.save(any(Internacao.class))).thenAnswer(invocation -> {
            Internacao i = invocation.getArgument(0);
            if (i.getId() == null) {
                i.setId(50L);
            }
            return i;
        });

        InternacaoRequestDTO req1 = new InternacaoRequestDTO(1L, 1L, 3L, LocalDateTime.now().minusHours(4), LocalDate.now().plusDays(2), "Internação 1");
        internacaoService.realizarInternacao(req1);
        assertEquals(StatusQuarto.OCUPADO, apartamento.getSituacao());
        assertFalse(apartamento.temVagaDisponivel());

        InternacaoRequestDTO req2 = new InternacaoRequestDTO(2L, 1L, 3L, LocalDateTime.now(), LocalDate.now().plusDays(2), "Internação 2");
        assertThrows(QuartoSemVagasException.class, () -> internacaoService.realizarInternacao(req2));

        Internacao ativa = new Internacao(50L, paciente, profissional, apartamento, LocalDateTime.now().minusHours(4), LocalDate.now().plusDays(2), null, "Internação 1", StatusInternacao.EM_ANDAMENTO);
        when(internacaoRepository.findById(50L)).thenReturn(Optional.of(ativa));

        InternacaoDTO alta = internacaoService.darAlta(50L, "Alta sem intercorrências");
        assertEquals(StatusInternacao.ALTA, alta.getStatus());
        assertTrue(alta.getObservacoes().contains("Alta sem intercorrências"));
        assertEquals(StatusQuarto.DISPONIVEL, apartamento.getSituacao());
        assertEquals(0, apartamento.getOcupacaoAtual());

        InternacaoDTO novaInternacao = internacaoService.realizarInternacao(req2);
        assertEquals(StatusInternacao.EM_ANDAMENTO, novaInternacao.getStatus());
        assertEquals(1, apartamento.getOcupacaoAtual());
    }

    @Test
    void buscarHistoricoPorPacienteQuartoEPeriodo_ComSucesso() {
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 1, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 10, 31, 23, 59);
        Internacao registro = new Internacao(15L, paciente, profissional, quarto,
                LocalDateTime.of(2026, 10, 10, 14, 0), LocalDate.of(2026, 10, 12),
                LocalDateTime.of(2026, 10, 12, 11, 0), "Recuperado", StatusInternacao.ALTA);

        when(internacaoRepository.findByPacienteIdOrderByDataEntradaDesc(1L)).thenReturn(List.of(registro));
        when(internacaoRepository.findByQuartoIdOrderByDataEntradaDesc(1L)).thenReturn(List.of(registro));
        when(internacaoRepository.findByDataEntradaBetweenOrderByDataEntradaDesc(inicio, fim)).thenReturn(List.of(registro));

        assertEquals(1, internacaoService.buscarHistoricoPorPaciente(1L).size());
        assertEquals(1, internacaoService.buscarHistoricoPorQuarto(1L).size());
        assertEquals(1, internacaoService.buscarHistoricoPorPeriodo(inicio, fim).size());
        assertThrows(RegraNegocioException.class, () -> internacaoService.buscarHistoricoPorPeriodo(fim, inicio));
    }

    @Test
    void filtrarInternacoes_ComPredicate() {
        Internacao ativa = new Internacao(1L, paciente, profissional, quarto,
                LocalDateTime.now().minusDays(1), LocalDate.now().plusDays(2), null, "Ativa", StatusInternacao.EM_ANDAMENTO);
        Internacao concluida = new Internacao(2L, paciente, profissional, quarto,
                LocalDateTime.now().minusDays(5), LocalDate.now().minusDays(2), LocalDateTime.now().minusDays(2), "Alta", StatusInternacao.ALTA);

        when(internacaoRepository.findAll()).thenReturn(List.of(ativa, concluida));

        List<InternacaoDTO> apenasAltas = internacaoService.filtrarInternacoes(i -> i.getStatus() == StatusInternacao.ALTA);

        assertEquals(1, apenasAltas.size());
        assertEquals(2L, apenasAltas.get(0).getId());
    }
}
