package com.hospital.dtos;

import com.hospital.entidades.SituacaoConsulta;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Indicador de quantidade de consultas em determinado período, com detalhamento por situação.
 */
public record ConsultasPorPeriodoDTO(
        LocalDateTime inicio,
        LocalDateTime fim,
        boolean apenasConcluidas,
        long totalConsultas,
        Map<SituacaoConsulta, Long> porSituacao) {
}
