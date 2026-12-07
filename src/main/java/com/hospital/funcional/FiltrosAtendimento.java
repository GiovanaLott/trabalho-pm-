package com.hospital.funcional;

import com.hospital.entidades.Atendimento;
import com.hospital.entidades.AtendimentoEmergencia;
import com.hospital.entidades.Consulta;
import com.hospital.entidades.ModalidadeAtendimento;
import com.hospital.entidades.ProcedimentoCirurgico;
import com.hospital.entidades.SituacaoConsulta;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Fábrica de critérios funcionais ({@link Predicate}) reutilizáveis e combináveis para
 * consultas e atendimentos hospitalares.
 */
public final class FiltrosAtendimento {

    private FiltrosAtendimento() {
    }

    // ------------------------------------------------------------------
    // Predicados genéricos sobre Atendimento (Consulta + ProcedimentoCirurgico)
    // ------------------------------------------------------------------

    public static Predicate<Atendimento> porPaciente(Long pacienteId) {
        if (pacienteId == null) {
            return a -> true;
        }
        return a -> a.getPaciente() != null && Objects.equals(a.getPaciente().getId(), pacienteId);
    }

    public static Predicate<Atendimento> porProfissional(Long profissionalId) {
        if (profissionalId == null) {
            return a -> true;
        }
        return a -> a.getProfissional() != null && Objects.equals(a.getProfissional().getId(), profissionalId);
    }

    public static Predicate<Atendimento> porSituacao(String situacao) {
        if (situacao == null || situacao.isBlank()) {
            return a -> true;
        }
        String alvo = situacao.trim().toUpperCase(Locale.ROOT);
        return a -> alvo.equals(extrairSituacao(a));
    }

    public static Predicate<Atendimento> porModalidade(String modalidade) {
        if (modalidade == null || modalidade.isBlank()) {
            return a -> true;
        }
        String alvo = modalidade.trim().toUpperCase(Locale.ROOT);
        return a -> alvo.equals(extrairModalidade(a));
    }

    public static Predicate<Atendimento> noPeriodo(LocalDateTime inicio, LocalDateTime fim) {
        return a -> {
            LocalDateTime data = a.getInicioPrevisto();
            if (data == null) {
                return false;
            }
            boolean aposInicio = inicio == null || !data.isBefore(inicio);
            boolean antesFim = fim == null || !data.isAfter(fim);
            return aposInicio && antesFim;
        };
    }

    public static String extrairSituacao(Atendimento atendimento) {
        if (atendimento instanceof Consulta consulta && consulta.getSituacao() != null) {
            return consulta.getSituacao().name();
        }
        if (atendimento instanceof ProcedimentoCirurgico cirurgia && cirurgia.getSituacao() != null) {
            return cirurgia.getSituacao().name();
        }
        return "DESCONHECIDA";
    }

    public static String extrairModalidade(Atendimento atendimento) {
        if (atendimento instanceof Consulta consulta && consulta.getModalidade() != null) {
            return consulta.getModalidade().name();
        }
        if (atendimento instanceof ProcedimentoCirurgico) {
            return "CIRURGIA";
        }
        return "OUTROS";
    }

    // ------------------------------------------------------------------
    // Predicados específicos sobre Consulta
    // ------------------------------------------------------------------

    public static Predicate<Consulta> consultaPorPaciente(Long pacienteId) {
        if (pacienteId == null) {
            return c -> true;
        }
        return c -> c.getPaciente() != null && Objects.equals(c.getPaciente().getId(), pacienteId);
    }

    public static Predicate<Consulta> consultaPorProfissional(Long profissionalId) {
        if (profissionalId == null) {
            return c -> true;
        }
        return c -> c.getProfissional() != null && Objects.equals(c.getProfissional().getId(), profissionalId);
    }

    public static Predicate<Consulta> consultaPorSituacao(SituacaoConsulta situacao) {
        if (situacao == null) {
            return c -> true;
        }
        return c -> c.getSituacao() == situacao;
    }

    public static Predicate<Consulta> consultaPorModalidade(ModalidadeAtendimento modalidade) {
        if (modalidade == null) {
            return c -> true;
        }
        return c -> c.getModalidade() == modalidade;
    }

    public static Predicate<Consulta> consultaNoPeriodo(LocalDateTime inicio, LocalDateTime fim) {
        return c -> {
            LocalDateTime data = c.getDataHora();
            if (data == null) {
                return false;
            }
            boolean aposInicio = inicio == null || !data.isBefore(inicio);
            boolean antesFim = fim == null || !data.isAfter(fim);
            return aposInicio && antesFim;
        };
    }

    public static Predicate<Consulta> consultaConcluida() {
        return consultaPorSituacao(SituacaoConsulta.CONCLUIDA);
    }

    public static Predicate<Consulta> apenasEmergencias() {
        return c -> c instanceof AtendimentoEmergencia;
    }

    public static Predicate<Consulta> emergenciaAguardandoAvaliacao() {
        return c -> c instanceof AtendimentoEmergencia emergencia && emergencia.isAguardandoAvaliacao();
    }
}
