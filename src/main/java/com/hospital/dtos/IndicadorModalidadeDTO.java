package com.hospital.dtos;

/**
 * Indicador da quantidade de atendimentos agrupados por modalidade
 * (ROTINA, ESPECIALIZADA, EMERGENCIA e CIRURGIA).
 */
public record IndicadorModalidadeDTO(
        String modalidade,
        String descricao,
        long quantidade) {
}
