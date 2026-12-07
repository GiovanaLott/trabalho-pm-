package com.hospital.funcional;

import com.hospital.entidades.Atendimento;
import com.hospital.entidades.AtendimentoEmergencia;
import com.hospital.entidades.Consulta;
import com.hospital.entidades.PrioridadeAtendimento;

import java.time.LocalDateTime;
import java.util.Comparator;

/**
 * Fábrica de comparadores funcionais ({@link Comparator}) para ordenação de atendimentos
 * hospitalares, incluindo a fila de prioridades de emergência.
 */
public final class OrdenadoresAtendimento {

    private OrdenadoresAtendimento() {
    }

    /**
     * Peso numérico de urgência (menor valor = maior prioridade na fila).
     * Ordem: CRITICA (0) -> ALTA (1) -> MODERADA (2) -> BAIXA (3) -> nula (4).
     */
    public static int pesoPrioridade(PrioridadeAtendimento prioridade) {
        if (prioridade == null) {
            return 4;
        }
        return switch (prioridade) {
            case CRITICA -> 0;
            case ALTA -> 1;
            case MODERADA -> 2;
            case BAIXA -> 3;
        };
    }

    /**
     * Ordena atendimentos de emergência da prioridade mais crítica para a mais baixa,
     * desempatando pelo horário de chegada/agendamento mais antigo.
     */
    public static Comparator<AtendimentoEmergencia> porPrioridadeEmergencia() {
        return Comparator
                .comparingInt((AtendimentoEmergencia e) -> pesoPrioridade(e.getPrioridade()))
                .thenComparing(AtendimentoEmergencia::getDataHora, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    /**
     * Comparador sobre {@link Consulta} que prioriza instâncias de {@link AtendimentoEmergencia}
     * por gravidade decrescente (CRITICA -> ALTA -> MODERADA -> BAIXA) e desempata por data/hora.
     */
    public static Comparator<Consulta> consultaPorPrioridadeEmergencia() {
        return Comparator
                .comparingInt((Consulta c) -> c instanceof AtendimentoEmergencia e
                        ? pesoPrioridade(e.getPrioridade())
                        : Integer.MAX_VALUE)
                .thenComparing(Consulta::getDataHora, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    public static Comparator<Consulta> consultaPorDataHoraAsc() {
        return Comparator.comparing(Consulta::getDataHora, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    public static Comparator<Consulta> consultaPorDataHoraDesc() {
        return Comparator.comparing(Consulta::getDataHora, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    public static Comparator<Atendimento> atendimentoPorInicioAsc() {
        return Comparator.comparing(Atendimento::getInicioPrevisto,
                Comparator.nullsLast(Comparator.naturalOrder()));
    }

    public static Comparator<Atendimento> atendimentoPorInicioDesc() {
        return Comparator.comparing(Atendimento::getInicioPrevisto,
                Comparator.nullsLast(Comparator.reverseOrder()));
    }

    /**
     * Comparador genérico que permite ordenar qualquer {@link Atendimento} pelo instante
     * mais próximo de uma data de referência.
     */
    public static Comparator<Atendimento> porProximidadeDe(LocalDateTime referencia) {
        LocalDateTime alvo = referencia != null ? referencia : LocalDateTime.now();
        return Comparator.comparingLong(a -> a.getInicioPrevisto() == null
                ? Long.MAX_VALUE
                : Math.abs(java.time.Duration.between(alvo, a.getInicioPrevisto()).toMinutes()));
    }
}
