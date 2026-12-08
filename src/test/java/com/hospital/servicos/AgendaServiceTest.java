package com.hospital.servicos;

import com.hospital.entidades.Cirurgiao;
import com.hospital.entidades.ConsultaRotina;
import com.hospital.entidades.Paciente;
import com.hospital.entidades.ProcedimentoCirurgico;
import com.hospital.entidades.SituacaoConsulta;
import com.hospital.entidades.StatusCirurgia;
import com.hospital.excecoes.AtendimentoIndisponivelException;
import com.hospital.excecoes.ChoqueHorarioException;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.repositorios.ConsultaRepository;
import com.hospital.repositorios.ProcedimentoCirurgicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgendaServiceTest {

    @Mock
    private ConsultaRepository consultaRepository;

    @Mock
    private ProcedimentoCirurgicoRepository procedimentoRepository;

    private AgendaService agendaService;
    private Cirurgiao profissional;
    private Paciente paciente;
    private LocalDateTime inicio;

    @BeforeEach
    void setUp() {
        agendaService = new AgendaService(consultaRepository, procedimentoRepository);
        profissional = new Cirurgiao(7L, "Dra. Ana", "CRM700", "Cirurgia Geral", "31990000000", "ana@hospital.com");
        paciente = new Paciente(1L, "Paciente", "123.456.789-09", LocalDate.of(1990, 1, 1),
                "31991111111", "Rua A", "paciente@email.com");
        inicio = LocalDateTime.of(2030, 5, 10, 10, 0);
    }

    @Test
    void deveRejeitarIntervaloSemFimPosterior() {
        assertThrows(RegraNegocioException.class,
                () -> agendaService.validarDisponibilidade(7L, inicio, inicio, null, null));
        assertThrows(RegraNegocioException.class,
                () -> agendaService.validarDisponibilidadePaciente(1L, inicio.plusHours(1), inicio, null, null));
    }

    @Test
    void deveDetectarSobreposicaoComConsulta() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.AGENDADA);
        consulta.setDuracaoMinutos(60);
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of(consulta));
        when(procedimentoRepository.findByCirurgiaoId(7L)).thenReturn(List.of());

        assertThrows(ChoqueHorarioException.class,
                () -> agendaService.validarDisponibilidade(7L, inicio.plusMinutes(30),
                        inicio.plusMinutes(90), null, null));
    }

    @Test
    void deveDetectarConflitoCruzadoComCirurgia() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 120, StatusCirurgia.AGENDADA);
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of());
        when(procedimentoRepository.findByCirurgiaoId(7L)).thenReturn(List.of(cirurgia));

        assertThrows(ChoqueHorarioException.class,
                () -> agendaService.validarDisponibilidade(7L, inicio.plusMinutes(90),
                        inicio.plusMinutes(150), null, null));
    }

    @Test
    void deveUsarIntervaloEfetivoDaCirurgiaEmAndamento() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio.minusHours(2), 120, StatusCirurgia.EM_ANDAMENTO);
        cirurgia.setInicioEfetivo(inicio);
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of());
        when(procedimentoRepository.findByCirurgiaoId(7L)).thenReturn(List.of(cirurgia));

        assertThrows(ChoqueHorarioException.class,
                () -> agendaService.validarDisponibilidade(7L, inicio.plusMinutes(30),
                        inicio.plusMinutes(60), null, null));
    }

    @Test
    void deveUsarFimEfetivoDaCirurgiaConcluida() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio.minusHours(3), 60, StatusCirurgia.CONCLUIDA);
        cirurgia.setInicioEfetivo(inicio.minusHours(1));
        cirurgia.setFimEfetivo(inicio.plusHours(1));
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of());
        when(procedimentoRepository.findByCirurgiaoId(7L)).thenReturn(List.of(cirurgia));

        assertThrows(ChoqueHorarioException.class,
                () -> agendaService.validarDisponibilidade(7L, inicio.plusMinutes(30),
                        inicio.plusMinutes(90), null, null));
    }

    @Test
    void devePermitirIntervalosAdjacentesECancelados() {
        ConsultaRotina cancelada = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.CANCELADA);
        cancelada.setDuracaoMinutos(60);
        ProcedimentoCirurgico adjacente = cirurgia(inicio.plusHours(1), 60, StatusCirurgia.AGENDADA);
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of(cancelada));
        when(procedimentoRepository.findByCirurgiaoId(7L)).thenReturn(List.of(adjacente));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidade(7L, inicio,
                inicio.plusHours(1), null, null));
    }

    @Test
    void deveIgnorarOProprioAtendimentoDuranteAtualizacao() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.AGENDADA);
        consulta.setDuracaoMinutos(60);
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of(consulta));
        when(procedimentoRepository.findByCirurgiaoId(7L)).thenReturn(List.of());

        assertDoesNotThrow(() -> agendaService.validarDisponibilidade(7L, inicio,
                inicio.plusHours(1), 10L, null));
    }

    @Test
    void deveRejeitarConsultaNoMesmoHorarioDoProfissional() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.AGENDADA);
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of(consulta));

        assertThrows(ChoqueHorarioException.class,
                () -> agendaService.validarDisponibilidade(7L, inicio,
                        inicio.plusMinutes(30), null, null));
    }

    @Test
    void devePermitirHorarioLivreDoProfissional() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.AGENDADA);
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of(consulta));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidade(7L, inicio.plusHours(1),
                inicio.plusHours(2), null, null));
    }

    @Test
    void devePermitirHorarioDeCirurgiaCancelada() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.CANCELADA);
        when(procedimentoRepository.findByCirurgiaoId(7L)).thenReturn(List.of(cirurgia));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidade(7L, inicio,
                inicio.plusHours(1), null, null));
    }

    @Test
    void deveManterHorarioDeConsultaConcluidaOcupado() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.CONCLUIDA);
        when(consultaRepository.findByProfissionalId(7L)).thenReturn(List.of(consulta));

        assertThrows(ChoqueHorarioException.class,
                () -> agendaService.validarDisponibilidade(7L, inicio,
                        inicio.plusMinutes(30), null, null));
    }

    @Test
    void deveRejeitarConsultaNoMesmoHorarioDoPaciente() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.AGENDADA);
        when(consultaRepository.findByPacienteId(1L)).thenReturn(List.of(consulta));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agendaService.validarDisponibilidadePaciente(1L, inicio,
                        inicio.plusMinutes(30), null, null));
    }

    @Test
    void deveRejeitarSobreposicaoParcialComCirurgiaDoPaciente() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.AGENDADA);
        when(procedimentoRepository.findByPacienteId(1L)).thenReturn(List.of(cirurgia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agendaService.validarDisponibilidadePaciente(1L, inicio.plusMinutes(30),
                        inicio.plusMinutes(90), null, null));
    }

    @Test
    void devePermitirHorariosAdjacentesDoPaciente() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.AGENDADA);
        when(procedimentoRepository.findByPacienteId(1L)).thenReturn(List.of(cirurgia));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidadePaciente(1L, inicio.minusHours(1),
                inicio, null, null));
        assertDoesNotThrow(() -> agendaService.validarDisponibilidadePaciente(1L, inicio.plusHours(1),
                inicio.plusHours(2), null, null));
    }

    @Test
    void deveIgnorarOProprioRegistroNaAgendaDoPaciente() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.AGENDADA);
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.AGENDADA);
        when(consultaRepository.findByPacienteId(1L)).thenReturn(List.of(consulta));
        when(procedimentoRepository.findByPacienteId(1L)).thenReturn(List.of(cirurgia));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidadePaciente(1L, inicio,
                inicio.plusHours(1), consulta.getId(), cirurgia.getId()));
    }

    @Test
    void devePermitirHorarioDeAtendimentosCanceladosDoPaciente() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.CANCELADA);
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.CANCELADA);
        when(consultaRepository.findByPacienteId(1L)).thenReturn(List.of(consulta));
        when(procedimentoRepository.findByPacienteId(1L)).thenReturn(List.of(cirurgia));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidadePaciente(1L, inicio,
                inicio.plusHours(1), null, null));
    }

    @Test
    void deveManterHorarioDeConsultaConcluidaDoPacienteOcupado() {
        ConsultaRotina consulta = new ConsultaRotina(10L, paciente, profissional, inicio,
                "Retorno", null, SituacaoConsulta.CONCLUIDA);
        when(consultaRepository.findByPacienteId(1L)).thenReturn(List.of(consulta));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agendaService.validarDisponibilidadePaciente(1L, inicio,
                        inicio.plusMinutes(30), null, null));
    }

    @Test
    void deveUsarHorarioEfetivoDaCirurgiaConcluidaDoPaciente() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio.minusHours(3), 60, StatusCirurgia.CONCLUIDA);
        cirurgia.setInicioEfetivo(inicio.minusHours(1));
        cirurgia.setFimEfetivo(inicio.plusHours(1));
        when(procedimentoRepository.findByPacienteId(1L)).thenReturn(List.of(cirurgia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agendaService.validarDisponibilidadePaciente(1L, inicio.plusMinutes(30),
                        inicio.plusMinutes(90), null, null));
        assertDoesNotThrow(() -> agendaService.validarDisponibilidadePaciente(1L, inicio.minusHours(3),
                inicio.minusHours(2), null, null));
    }

    @Test
    void deveRejeitarMesmoHorarioNaMesmaSala() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.AGENDADA);
        when(procedimentoRepository.findByCodigoSalaIgnoreCase("CC-01")).thenReturn(List.of(cirurgia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agendaService.validarDisponibilidadeSala(" CC-01 ", inicio, inicio.plusHours(1), null));
    }

    @Test
    void deveRejeitarSobreposicaoParcialNaMesmaSala() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.AGENDADA);
        when(procedimentoRepository.findByCodigoSalaIgnoreCase("CC-01")).thenReturn(List.of(cirurgia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agendaService.validarDisponibilidadeSala("CC-01", inicio.plusMinutes(30),
                        inicio.plusMinutes(90), null));
    }

    @Test
    void devePermitirHorariosAdjacentesNaMesmaSala() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.AGENDADA);
        when(procedimentoRepository.findByCodigoSalaIgnoreCase("CC-01")).thenReturn(List.of(cirurgia));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidadeSala("CC-01", inicio.plusHours(1),
                inicio.plusHours(2), null));
    }

    @Test
    void devePermitirHorarioEmOutraSala() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.AGENDADA);
        when(procedimentoRepository.findByCodigoSalaIgnoreCase("CC-01")).thenReturn(List.of(cirurgia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agendaService.validarDisponibilidadeSala("CC-01", inicio, inicio.plusHours(1), null));
        assertDoesNotThrow(() -> agendaService.validarDisponibilidadeSala("CC-02", inicio,
                inicio.plusHours(1), null));
    }

    @Test
    void devePermitirCirurgiaSemCodigoDeSala() {
        assertDoesNotThrow(() -> agendaService.validarDisponibilidadeSala(null, inicio, inicio.plusHours(1), null));
        assertDoesNotThrow(() -> agendaService.validarDisponibilidadeSala(" ", inicio, inicio.plusHours(1), null));

        verifyNoInteractions(procedimentoRepository);
    }

    @Test
    void devePermitirHorarioDaSalaDeCirurgiaCancelada() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.CANCELADA);
        when(procedimentoRepository.findByCodigoSalaIgnoreCase("CC-01")).thenReturn(List.of(cirurgia));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidadeSala("CC-01", inicio,
                inicio.plusHours(1), null));
    }

    @Test
    void deveUsarHorarioEfetivoDaCirurgiaConcluidaNaSala() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio.minusHours(3), 60, StatusCirurgia.CONCLUIDA);
        cirurgia.setInicioEfetivo(inicio.minusHours(1));
        cirurgia.setFimEfetivo(inicio.plusHours(1));
        when(procedimentoRepository.findByCodigoSalaIgnoreCase("CC-01")).thenReturn(List.of(cirurgia));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> agendaService.validarDisponibilidadeSala("CC-01", inicio, inicio.plusHours(1), null));
        assertDoesNotThrow(() -> agendaService.validarDisponibilidadeSala("CC-01", inicio.minusHours(3),
                inicio.minusHours(2), null));
    }

    @Test
    void deveIgnorarAPropriaCirurgiaAoVerificarASala() {
        ProcedimentoCirurgico cirurgia = cirurgia(inicio, 60, StatusCirurgia.AGENDADA);
        when(procedimentoRepository.findByCodigoSalaIgnoreCase("CC-01")).thenReturn(List.of(cirurgia));

        assertDoesNotThrow(() -> agendaService.validarDisponibilidadeSala("CC-01", inicio,
                inicio.plusHours(1), cirurgia.getId()));
    }

    private ProcedimentoCirurgico cirurgia(LocalDateTime dataHora, int duracao, StatusCirurgia status) {
        ProcedimentoCirurgico cirurgia = new ProcedimentoCirurgico(20L, "Procedimento", paciente, profissional,
                dataHora.toLocalDate(), dataHora.toLocalTime(), LocalTime.NOON, null, null, status);
        cirurgia.setTipo("Cirurgia geral");
        cirurgia.setDuracaoMinutos(duracao);
        return cirurgia;
    }
}
