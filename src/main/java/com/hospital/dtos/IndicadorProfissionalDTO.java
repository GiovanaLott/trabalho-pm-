package com.hospital.dtos;

import com.hospital.entidades.CategoriaProfissional;

/**
 * Indicador de quantidade de atendimentos realizados/agendados por profissional de saúde.
 */
public record IndicadorProfissionalDTO(
        Long profissionalId,
        String nomeProfissional,
        CategoriaProfissional categoria,
        String especialidade,
        long totalAtendimentos,
        long totalConsultas,
        long totalCirurgias) {
}
