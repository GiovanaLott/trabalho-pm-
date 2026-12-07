package com.hospital.dtos;

/**
 * Indicador gerencial de quartos disponíveis, ocupados e em manutenção,
 * acompanhado dos totais de leitos.
 */
public record IndicadorQuartosDTO(
        long totalQuartos,
        long quartosDisponiveis,
        long quartosOcupados,
        long quartosEmManutencao,
        long quartosComPacientes,
        int totalLeitos,
        int leitosOcupados,
        int leitosDisponiveis,
        double taxaOcupacaoPercentual) {
}
