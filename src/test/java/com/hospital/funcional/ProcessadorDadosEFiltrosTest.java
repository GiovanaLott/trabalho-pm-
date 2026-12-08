package com.hospital.funcional;

import com.hospital.entidades.Apartamento;
import com.hospital.entidades.Atendimento;
import com.hospital.entidades.AtendimentoEmergencia;
import com.hospital.entidades.Cirurgiao;
import com.hospital.entidades.ClinicoGeral;
import com.hospital.entidades.Consulta;
import com.hospital.entidades.ConsultaEspecializada;
import com.hospital.entidades.ConsultaRotina;
import com.hospital.entidades.Enfermaria;
import com.hospital.entidades.Especialista;
import com.hospital.entidades.ModalidadeAtendimento;
import com.hospital.entidades.Paciente;
import com.hospital.entidades.PrioridadeAtendimento;
import com.hospital.entidades.ProcedimentoCirurgico;
import com.hospital.entidades.ProfissionalSaude;
import com.hospital.entidades.Quarto;
import com.hospital.entidades.SituacaoConsulta;
import com.hospital.entidades.StatusCirurgia;
import com.hospital.entidades.StatusQuarto;
import com.hospital.entidades.TipoQuarto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class ProcessadorDadosEFiltrosTest {

    private Paciente paciente1;
    private Paciente paciente2;
    private ProfissionalSaude clinico;
    private ProfissionalSaude especialista;
    private ProfissionalSaude cirurgiao;

    @BeforeEach
    void setUp() {
        paciente1 = new Paciente(1L, "Ana Souza", "111.111.111-11", LocalDate.of(1992, 3, 10), "31999990001", "Rua 1", "ana@email.com");
        paciente2 = new Paciente(2L, "Bruno Lima", "222.222.222-22", LocalDate.of(1985, 7, 22), "31999990002", "Rua 2", "bruno@email.com");
        clinico = new ClinicoGeral(10L, "Dr. Carlos", "CRM-10", "31988880001", "carlos@hospital.com");
        especialista = new Especialista(20L, "Dra. Helena", "CRM-20", "Cardiologia", "10203", "31988880002", "helena@hospital.com");
        cirurgiao = new Cirurgiao(30L, "Dr. Marcos", "CRM-30", "Cirurgia Geral", "30405", "31988880003", "marcos@hospital.com");
    }

    @Test
    void deveExigirClassificadorAoAgrupar() {
        assertThrows(NullPointerException.class,
                () -> ProcessadorDados.agruparEContar(List.of("a"), null));
    }

    @Test
    @DisplayName("Deve combinar múltiplos Predicates ignorando critérios nulos")
    void deveCombinarMultiplosPredicates() {
        LocalDateTime dt1 = LocalDateTime.of(2026, 12, 10, 9, 0);
        LocalDateTime dt2 = LocalDateTime.of(2026, 12, 11, 14, 0);

        ConsultaRotina c1 = new ConsultaRotina(1L, paciente1, clinico, dt1, "Check-up", null, SituacaoConsulta.AGENDADA);
        ConsultaEspecializada c2 = new ConsultaEspecializada(2L, paciente1, especialista, dt2, "Coração", null, SituacaoConsulta.CONCLUIDA, "Cardiologia");
        ConsultaRotina c3 = new ConsultaRotina(3L, paciente2, clinico, dt2, "Rotina", null, SituacaoConsulta.AGENDADA);

        Predicate<Consulta> criterio = ProcessadorDados.combinar(
                FiltrosAtendimento.consultaPorPaciente(1L),
                null,
                FiltrosAtendimento.consultaPorSituacao(SituacaoConsulta.CONCLUIDA),
                FiltrosAtendimento.consultaPorModalidade(ModalidadeAtendimento.ESPECIALIZADA)
        );

        List<Consulta> filtradas = ProcessadorDados.filtrar(List.of(c1, c2, c3), criterio);

        assertEquals(1, filtradas.size());
        assertEquals(2L, filtradas.get(0).getId());
    }

    @Test
    @DisplayName("Deve ordenar atendimentos de emergência por prioridade (CRITICA -> ALTA -> MODERADA -> BAIXA) e desempatar por horário")
    void deveOrdenarEmergenciasPorPrioridadeEHorario() {
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 10, 8, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 12, 10, 8, 15);
        LocalDateTime t3 = LocalDateTime.of(2026, 12, 10, 8, 30);

        AtendimentoEmergencia baixa = new AtendimentoEmergencia(1L, paciente1, clinico, t1, "Corte leve", null, SituacaoConsulta.AGENDADA, PrioridadeAtendimento.BAIXA);
        AtendimentoEmergencia criticaMaisTarde = new AtendimentoEmergencia(2L, paciente2, clinico, t3, "Parada", null, SituacaoConsulta.AGENDADA, PrioridadeAtendimento.CRITICA);
        AtendimentoEmergencia moderada = new AtendimentoEmergencia(3L, paciente1, clinico, t2, "Febre alta", null, SituacaoConsulta.CONFIRMADA, PrioridadeAtendimento.MODERADA);
        AtendimentoEmergencia criticaMaisCedo = new AtendimentoEmergencia(4L, paciente2, clinico, t1, "Trauma grave", null, SituacaoConsulta.AGENDADA, PrioridadeAtendimento.CRITICA);
        AtendimentoEmergencia alta = new AtendimentoEmergencia(5L, paciente1, clinico, t2, "Dor torácica", null, SituacaoConsulta.AGENDADA, PrioridadeAtendimento.ALTA);

        List<AtendimentoEmergencia> ordenadas = ProcessadorDados.filtrarEOrdenar(
                List.of(baixa, criticaMaisTarde, moderada, criticaMaisCedo, alta),
                null,
                OrdenadoresAtendimento.porPrioridadeEmergencia()
        );

        assertEquals(List.of(4L, 2L, 5L, 3L, 1L),
                ordenadas.stream().map(AtendimentoEmergencia::getId).toList());
    }

    @Test
    @DisplayName("Deve filtrar e agrupar atendimentos unificados (consultas e cirurgias) com Function e Predicate")
    void deveAgruparAtendimentosUnificadosPorModalidade() {
        LocalDateTime data = LocalDateTime.of(2026, 12, 12, 10, 0);

        ConsultaRotina rotina = new ConsultaRotina(1L, paciente1, clinico, data, "Rotina", null, SituacaoConsulta.CONCLUIDA);
        ConsultaEspecializada especializada = new ConsultaEspecializada(2L, paciente1, especialista, data.plusHours(1), "Cardio", null, SituacaoConsulta.AGENDADA, "Cardiologia");
        ProcedimentoCirurgico cirurgia = new ProcedimentoCirurgico(3L, "Apendicectomia", paciente2, cirurgiao,
                LocalDate.of(2026, 12, 12), LocalTime.of(14, 0), null, null, null, StatusCirurgia.AGENDADA);

        List<Atendimento> todos = List.of(rotina, especializada, cirurgia);

        Map<String, Long> porModalidade = ProcessadorDados.agruparEContar(todos, FiltrosAtendimento::extrairModalidade);
        assertEquals(1L, porModalidade.get("ROTINA"));
        assertEquals(1L, porModalidade.get("ESPECIALIZADA"));
        assertEquals(1L, porModalidade.get("CIRURGIA"));

        long agendados = ProcessadorDados.contar(todos, FiltrosAtendimento.porSituacao("AGENDADA"));
        assertEquals(2L, agendados);
    }

    @Test
    @DisplayName("Deve filtrar quartos disponíveis e ordenar por maior número de vagas")
    void deveFiltrarEOrdenarQuartosDisponiveis() {
        Quarto enf1 = new Enfermaria(1L, "101", 1, 4, 3, StatusQuarto.DISPONIVEL); // 1 vaga
        Quarto enf2 = new Enfermaria(2L, "102", 1, 6, 1, StatusQuarto.DISPONIVEL); // 5 vagas
        Quarto aptoLotado = new Apartamento(3L, "201", 2, 1, 1, StatusQuarto.OCUPADO, true); // 0 vagas
        Quarto aptoManut = new Apartamento(4L, "202", 2, 2, 0, StatusQuarto.EM_MANUTENCAO, true); // manutenção

        List<Quarto> quartos = List.of(enf1, enf2, aptoLotado, aptoManut);

        List<Quarto> disponiveis = ProcessadorDados.filtrarEOrdenar(
                quartos,
                FiltrosQuarto.disponiveisParaInternacao(),
                FiltrosQuarto.porMaisVagasDisponiveis());

        assertEquals(2, disponiveis.size());
        assertEquals("102", disponiveis.get(0).getNumeroIdentificacao());
        assertEquals("101", disponiveis.get(1).getNumeroIdentificacao());

        assertEquals(1L, ProcessadorDados.contar(quartos, FiltrosQuarto.ocupados()));
        assertEquals(1L, ProcessadorDados.contar(quartos, FiltrosQuarto.emManutencao()));
        assertEquals(2L, ProcessadorDados.contar(quartos, FiltrosQuarto.porTipo(TipoQuarto.APARTAMENTO)));
    }

    @Test
    @DisplayName("Deve lidar com coleções nulas ou vazias sem lançar exceções")
    void deveLidarComColecoesVaziasOuNulas() {
        assertTrue(ProcessadorDados.filtrar(null, x -> true).isEmpty());
        assertTrue(ProcessadorDados.filtrar(List.of(), x -> true).isEmpty());
        assertEquals(0L, ProcessadorDados.contar(null, x -> true));
        assertTrue(ProcessadorDados.agruparEContar(List.<String>of(), s -> s).isEmpty());
    }
}
