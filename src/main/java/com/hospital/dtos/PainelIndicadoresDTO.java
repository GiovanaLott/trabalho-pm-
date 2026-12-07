package com.hospital.dtos;

import java.util.List;

/**
 * Painel consolidado com os indicadores gerenciais do hospital.
 */
public record PainelIndicadoresDTO(
        ConsultasPorPeriodoDTO consultasPorPeriodo,
        List<IndicadorModalidadeDTO> atendimentosPorModalidade,
        IndicadorQuartosDTO quartos,
        List<IndicadorProfissionalDTO> atendimentosPorProfissional) {
}
