package com.hospital.servicos;

import com.hospital.dtos.AtendimentoResumoDTO;
import com.hospital.dtos.ConsultaDTO;
import com.hospital.dtos.ConsultasPorPeriodoDTO;
import com.hospital.dtos.IndicadorModalidadeDTO;
import com.hospital.dtos.IndicadorProfissionalDTO;
import com.hospital.dtos.IndicadorQuartosDTO;
import com.hospital.dtos.PainelIndicadoresDTO;
import com.hospital.dtos.QuartoDTO;
import com.hospital.entidades.Apartamento;
import com.hospital.entidades.AtendimentoEmergencia;
import com.hospital.entidades.Cirurgiao;
import com.hospital.entidades.ClinicoGeral;
import com.hospital.entidades.Consulta;
import com.hospital.entidades.ConsultaEspecializada;
import com.hospital.entidades.ConsultaRotina;
import com.hospital.entidades.Enfermaria;
import com.hospital.entidades.Especialista;
import com.hospital.entidades.Paciente;
import com.hospital.entidades.PrioridadeAtendimento;
import com.hospital.entidades.ProcedimentoCirurgico;
import com.hospital.entidades.ProfissionalSaude;
import com.hospital.entidades.Quarto;
import com.hospital.entidades.SituacaoConsulta;
import com.hospital.entidades.StatusCirurgia;
import com.hospital.entidades.StatusQuarto;
import com.hospital.entidades.TipoQuarto;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.funcional.FiltrosAtendimento;
import com.hospital.funcional.FiltrosQuarto;
import com.hospital.repositorios.ConsultaRepository;
import com.hospital.repositorios.ProcedimentoCirurgicoRepository;
import com.hospital.repositorios.ProfissionalSaudeRepository;
import com.hospital.repositorios.QuartoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IndicadoresServiceTest {

    @Mock
    private ConsultaRepository consultaRepository;

    @Mock
    private ProcedimentoCirurgicoRepository procedimentoRepository;

    @Mock
    private QuartoRepository quartoRepository;

    @Mock
    private ProfissionalSaudeRepository profissionalRepository;

    @InjectMocks
    private IndicadoresService indicadoresService;

    private Paciente paciente1;
    private Paciente paciente2;
    private ProfissionalSaude clinico;
    private ProfissionalSaude especialista;
    private ProfissionalSaude cirurgiao;

    private ConsultaRotina consultaRotina;
    private ConsultaEspecializada consultaEspecializada;
    private AtendimentoEmergencia emergenciaBaixa;
    private AtendimentoEmergencia emergenciaCritica;
    private AtendimentoEmergencia emergenciaAltaConcluida;
    private ProcedimentoCirurgico cirurgia;

    @BeforeEach
    void setUp() {
        paciente1 = new Paciente(1L, "João Silva", "111.222.333-44", LocalDate.of(1990, 1, 15), "31999991111", "Rua A", "joao@email.com");
        paciente2 = new Paciente(2L, "Maria Costa", "555.666.777-88", LocalDate.of(1988, 6, 20), "31999992222", "Rua B", "maria@email.com");

        clinico = new ClinicoGeral(10L, "Dr. Pedro", "CRM-100", "31988881111", "pedro@hospital.com");
        especialista = new Especialista(20L, "Dra. Clara", "CRM-200", "Cardiologia", "54321", "31988882222", "clara@hospital.com");
        cirurgiao = new Cirurgiao(30L, "Dr. Renato", "CRM-300", "Ortopedia", "98765", "31988883333", "renato@hospital.com");

        consultaRotina = new ConsultaRotina(1L, paciente1, clinico,
                LocalDateTime.of(2026, 12, 10, 9, 0), "Check-up", null, SituacaoConsulta.CONCLUIDA);
        consultaEspecializada = new ConsultaEspecializada(2L, paciente1, especialista,
                LocalDateTime.of(2026, 12, 11, 10, 0), "Avaliação cardíaca", null, SituacaoConsulta.AGENDADA, "Cardiologia");
        emergenciaBaixa = new AtendimentoEmergencia(3L, paciente2, clinico,
                LocalDateTime.of(2026, 12, 12, 8, 0), "Entorse leve", null, SituacaoConsulta.AGENDADA, PrioridadeAtendimento.BAIXA);
        emergenciaCritica = new AtendimentoEmergencia(4L, paciente1, clinico,
                LocalDateTime.of(2026, 12, 12, 8, 30), "Insuficiência respiratória", null, SituacaoConsulta.CONFIRMADA, PrioridadeAtendimento.CRITICA);
        emergenciaAltaConcluida = new AtendimentoEmergencia(5L, paciente2, clinico,
                LocalDateTime.of(2026, 12, 5, 11, 0), "Dor aguda", "Estabilizado", SituacaoConsulta.CONCLUIDA, PrioridadeAtendimento.ALTA);

        cirurgia = new ProcedimentoCirurgico(100L, "Artroscopia", paciente1, cirurgiao,
                LocalDate.of(2026, 12, 15), LocalTime.of(14, 0), null, "Jejum", null, StatusCirurgia.AGENDADA);
        cirurgia.setTipo("Ortopédica");
    }

    @Test
    @DisplayName("Deve consultar todos os atendimentos (consultas e cirurgias) de um paciente específico")
    void deveConsultarAtendimentosPorPaciente() {
        when(consultaRepository.findAll()).thenReturn(List.of(consultaRotina, consultaEspecializada, emergenciaBaixa));
        when(procedimentoRepository.findAll()).thenReturn(List.of(cirurgia));

        List<AtendimentoResumoDTO> resultado = indicadoresService.buscarAtendimentosPorPaciente(1L);

        assertEquals(3, resultado.size());
        assertTrue(resultado.stream().allMatch(a -> Long.valueOf(1L).equals(a.pacienteId())));
        assertEquals("CIRURGIA", resultado.get(0).tipoAtendimento());
    }

    @Test
    @DisplayName("Deve lançar exceção ao consultar atendimentos com pacienteId nulo")
    void deveLancarExcecaoQuandoPacienteIdNulo() {
        assertThrows(RegraNegocioException.class, () -> indicadoresService.buscarAtendimentosPorPaciente(null));
    }

    @Test
    @DisplayName("Deve filtrar atendimentos por profissional responsável")
    void deveFiltrarAtendimentosPorProfissional() {
        when(consultaRepository.findAll()).thenReturn(List.of(consultaRotina, consultaEspecializada, emergenciaBaixa));
        when(procedimentoRepository.findAll()).thenReturn(List.of(cirurgia));

        List<AtendimentoResumoDTO> doClinico = indicadoresService.filtrarAtendimentosPorProfissional(10L);
        assertEquals(2, doClinico.size());
        assertTrue(doClinico.stream().allMatch(a -> Long.valueOf(10L).equals(a.profissionalId())));

        List<AtendimentoResumoDTO> doCirurgiao = indicadoresService.filtrarAtendimentosPorProfissional(30L);
        assertEquals(1, doCirurgiao.size());
        assertEquals("CIRURGIA", doCirurgiao.get(0).modalidade());
    }

    @Test
    @DisplayName("Deve filtrar atendimentos por situação (incluindo consultas e cirurgias)")
    void deveFiltrarAtendimentosPorSituacao() {
        when(consultaRepository.findAll()).thenReturn(List.of(consultaRotina, consultaEspecializada, emergenciaBaixa));
        when(procedimentoRepository.findAll()).thenReturn(List.of(cirurgia));

        List<AtendimentoResumoDTO> agendados = indicadoresService.filtrarAtendimentosPorSituacao("AGENDADA");
        assertEquals(3, agendados.size());

        List<AtendimentoResumoDTO> concluidos = indicadoresService.filtrarAtendimentosPorSituacao("CONCLUIDA");
        assertEquals(1, concluidos.size());
        assertEquals(1L, concluidos.get(0).id());
    }

    @Test
    @DisplayName("Deve ordenar atendimentos de emergência por prioridade (todas e apenas aguardando)")
    void deveListarEmergenciasOrdenadasPorPrioridade() {
        when(consultaRepository.findAll()).thenReturn(List.of(
                consultaRotina, emergenciaBaixa, emergenciaCritica, emergenciaAltaConcluida));

        List<ConsultaDTO> todasEmergencias = indicadoresService.listarEmergenciasOrdenadasPorPrioridade(false);
        assertEquals(3, todasEmergencias.size());
        assertEquals(PrioridadeAtendimento.CRITICA, todasEmergencias.get(0).getPrioridade());
        assertEquals(PrioridadeAtendimento.ALTA, todasEmergencias.get(1).getPrioridade());
        assertEquals(PrioridadeAtendimento.BAIXA, todasEmergencias.get(2).getPrioridade());

        List<ConsultaDTO> aguardando = indicadoresService.listarEmergenciasOrdenadasPorPrioridade(true);
        assertEquals(2, aguardando.size());
        assertEquals(PrioridadeAtendimento.CRITICA, aguardando.get(0).getPrioridade());
        assertEquals(PrioridadeAtendimento.BAIXA, aguardando.get(1).getPrioridade());
    }

    @Test
    @DisplayName("Deve consultar quartos disponíveis aplicando Predicate adicional")
    void deveConsultarQuartosDisponiveisComPredicateAdicional() {
        Quarto q1 = new Enfermaria(1L, "101", 1, 4, 2, StatusQuarto.DISPONIVEL);
        Quarto q2 = new Apartamento(2L, "201", 2, 2, 0, StatusQuarto.DISPONIVEL, true);
        Quarto q3 = new Apartamento(3L, "202", 2, 1, 1, StatusQuarto.OCUPADO, true);
        when(quartoRepository.findAll()).thenReturn(List.of(q1, q2, q3));

        List<QuartoDTO> apartamentosDisponiveis = indicadoresService.consultarQuartosDisponiveis(
                FiltrosQuarto.porTipo(TipoQuarto.APARTAMENTO),
                FiltrosQuarto.porAndarENumero());

        assertEquals(1, apartamentosDisponiveis.size());
        assertEquals("201", apartamentosDisponiveis.get(0).getNumeroIdentificacao());
    }

    @Test
    void deveAceitarPeriodoComInicioEQuaseFimIguais() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 1, 10, 0);
        when(consultaRepository.findAll()).thenReturn(List.of());

        ConsultasPorPeriodoDTO resultado = indicadoresService.consultarQuantidadeConsultasPorPeriodo(
                inicio, inicio, false);

        assertEquals(0L, resultado.totalConsultas());
    }

    @Test
    @DisplayName("Indicador: deve calcular quantidade de consultas em determinado período")
    void deveCalcularConsultasPorPeriodo() {
        when(consultaRepository.findAll()).thenReturn(List.of(
                consultaRotina, consultaEspecializada, emergenciaBaixa, emergenciaCritica, emergenciaAltaConcluida));

        LocalDateTime inicio = LocalDateTime.of(2026, 12, 10, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 12, 23, 59);

        ConsultasPorPeriodoDTO todasNoPeriodo = indicadoresService.consultarQuantidadeConsultasPorPeriodo(inicio, fim, false);
        assertEquals(4L, todasNoPeriodo.totalConsultas());
        assertEquals(1L, todasNoPeriodo.porSituacao().get(SituacaoConsulta.CONCLUIDA));
        assertEquals(2L, todasNoPeriodo.porSituacao().get(SituacaoConsulta.AGENDADA));
        assertEquals(1L, todasNoPeriodo.porSituacao().get(SituacaoConsulta.CONFIRMADA));

        ConsultasPorPeriodoDTO apenasConcluidas = indicadoresService.consultarQuantidadeConsultasPorPeriodo(inicio, fim, true);
        assertEquals(1L, apenasConcluidas.totalConsultas());
    }

    @Test
    @DisplayName("Indicador: deve lançar RegraNegocioException para período inválido")
    void deveLancarExcecaoParaPeriodoInvalido() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 20, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2026, 12, 10, 0, 0);

        assertThrows(RegraNegocioException.class,
                () -> indicadoresService.consultarQuantidadeConsultasPorPeriodo(inicio, fim, false));
        assertThrows(RegraNegocioException.class,
                () -> indicadoresService.consultarQuantidadeConsultasPorPeriodo(null, fim, false));
    }

    @Test
    @DisplayName("Indicador: deve calcular quantidade de atendimentos por modalidade")
    void deveCalcularAtendimentosPorModalidade() {
        when(consultaRepository.findAll()).thenReturn(List.of(
                consultaRotina, consultaEspecializada, emergenciaBaixa, emergenciaCritica));
        when(procedimentoRepository.findAll()).thenReturn(List.of(cirurgia));

        List<IndicadorModalidadeDTO> modalidades = indicadoresService.consultarAtendimentosPorModalidade(null);

        assertEquals(4, modalidades.size());
        assertEquals(1L, modalidades.stream().filter(m -> m.modalidade().equals("ROTINA")).findFirst().orElseThrow().quantidade());
        assertEquals(1L, modalidades.stream().filter(m -> m.modalidade().equals("ESPECIALIZADA")).findFirst().orElseThrow().quantidade());
        assertEquals(2L, modalidades.stream().filter(m -> m.modalidade().equals("EMERGENCIA")).findFirst().orElseThrow().quantidade());
        assertEquals(1L, modalidades.stream().filter(m -> m.modalidade().equals("CIRURGIA")).findFirst().orElseThrow().quantidade());

        List<IndicadorModalidadeDTO> apenasPaciente1 = indicadoresService.consultarAtendimentosPorModalidade(
                FiltrosAtendimento.porPaciente(1L));
        assertEquals(1L, apenasPaciente1.stream().filter(m -> m.modalidade().equals("EMERGENCIA")).findFirst().orElseThrow().quantidade());
    }

    @Test
    @DisplayName("Indicador: deve calcular quantidade de quartos disponíveis, ocupados e em manutenção")
    void deveCalcularIndicadorQuartos() {
        Quarto q1 = new Enfermaria(1L, "101", 1, 4, 1, StatusQuarto.DISPONIVEL);
        Quarto q2 = new Apartamento(2L, "201", 2, 1, 1, StatusQuarto.OCUPADO, true);
        Quarto q3 = new Apartamento(3L, "202", 2, 2, 0, StatusQuarto.DISPONIVEL, false);
        Quarto q4 = new Enfermaria(4L, "102", 1, 3, 0, StatusQuarto.EM_MANUTENCAO);
        when(quartoRepository.findAll()).thenReturn(List.of(q1, q2, q3, q4));

        IndicadorQuartosDTO indicador = indicadoresService.consultarIndicadorQuartos();

        assertEquals(4L, indicador.totalQuartos());
        assertEquals(2L, indicador.quartosDisponiveis());
        assertEquals(1L, indicador.quartosOcupados());
        assertEquals(1L, indicador.quartosEmManutencao());
        assertEquals(2L, indicador.quartosComPacientes());
        assertEquals(10, indicador.totalLeitos());
        assertEquals(2, indicador.leitosOcupados());
        assertEquals(5, indicador.leitosDisponiveis());
        assertEquals(20.0, indicador.taxaOcupacaoPercentual());
    }

    @Test
    @DisplayName("Indicador: deve calcular quantidade de atendimentos por profissional ordenado por volume")
    void deveCalcularAtendimentosPorProfissional() {
        ProfissionalSaude semAtendimentos = new ClinicoGeral(40L, "Dr. Zero", "CRM-400", null, null);

        when(consultaRepository.findAll()).thenReturn(List.of(
                consultaRotina, consultaEspecializada, emergenciaBaixa, emergenciaCritica));
        when(procedimentoRepository.findAll()).thenReturn(List.of(cirurgia));
        when(profissionalRepository.findAll()).thenReturn(List.of(clinico, especialista, cirurgiao, semAtendimentos));

        List<IndicadorProfissionalDTO> ranking = indicadoresService.consultarAtendimentosPorProfissional(null);

        assertEquals(4, ranking.size());
        assertEquals(10L, ranking.get(0).profissionalId());
        assertEquals(3L, ranking.get(0).totalAtendimentos());
        assertEquals(3L, ranking.get(0).totalConsultas());
        assertEquals(0L, ranking.get(0).totalCirurgias());

        IndicadorProfissionalDTO cirurgiaoInd = ranking.stream()
                .filter(i -> i.profissionalId().equals(30L)).findFirst().orElseThrow();
        assertEquals(1L, cirurgiaoInd.totalAtendimentos());
        assertEquals(0L, cirurgiaoInd.totalConsultas());
        assertEquals(1L, cirurgiaoInd.totalCirurgias());

        assertEquals(40L, ranking.get(3).profissionalId());
        assertEquals(0L, ranking.get(3).totalAtendimentos());
    }

    @Test
    @DisplayName("Deve gerar painel consolidado com todos os indicadores gerenciais")
    void deveGerarPainelIndicadores() {
        when(consultaRepository.findAll()).thenReturn(List.of(consultaRotina, consultaEspecializada));
        when(procedimentoRepository.findAll()).thenReturn(List.of(cirurgia));
        when(quartoRepository.findAll()).thenReturn(List.of(
                new Enfermaria(1L, "101", 1, 4, 0, StatusQuarto.DISPONIVEL)));
        when(profissionalRepository.findAll()).thenReturn(List.of(clinico, especialista, cirurgiao));

        PainelIndicadoresDTO painel = indicadoresService.gerarPainelIndicadores(
                LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 31, 23, 59),
                false);

        assertNotNull(painel);
        assertEquals(2L, painel.consultasPorPeriodo().totalConsultas());
        assertEquals(4, painel.atendimentosPorModalidade().size());
        assertEquals(1L, painel.quartos().quartosDisponiveis());
        assertEquals(3, painel.atendimentosPorProfissional().size());
    }
}
