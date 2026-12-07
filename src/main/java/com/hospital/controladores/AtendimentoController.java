package com.hospital.controladores;

import com.hospital.dtos.AtendimentoResumoDTO;
import com.hospital.dtos.ConsultaDTO;
import com.hospital.servicos.IndicadoresService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Endpoints de consulta e filtragem unificada de atendimentos (consultas e cirurgias)
 * e ordenação de emergências por prioridade.
 */
@RestController
@RequestMapping("/atendimentos")
public class AtendimentoController {

    private final IndicadoresService indicadoresService;

    public AtendimentoController(IndicadoresService indicadoresService) {
        this.indicadoresService = indicadoresService;
    }

    @GetMapping
    public ResponseEntity<List<AtendimentoResumoDTO>> filtrar(
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) Long profissionalId,
            @RequestParam(required = false) String situacao,
            @RequestParam(required = false) String modalidade,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim) {
        return ResponseEntity.ok(indicadoresService.filtrarAtendimentos(
                pacienteId, profissionalId, situacao, modalidade, inicio, fim));
    }

    @GetMapping("/paciente/{pacienteId}")
    public ResponseEntity<List<AtendimentoResumoDTO>> buscarPorPaciente(@PathVariable Long pacienteId) {
        return ResponseEntity.ok(indicadoresService.buscarAtendimentosPorPaciente(pacienteId));
    }

    @GetMapping("/profissional/{profissionalId}")
    public ResponseEntity<List<AtendimentoResumoDTO>> filtrarPorProfissional(@PathVariable Long profissionalId) {
        return ResponseEntity.ok(indicadoresService.filtrarAtendimentosPorProfissional(profissionalId));
    }

    @GetMapping("/situacao/{situacao}")
    public ResponseEntity<List<AtendimentoResumoDTO>> filtrarPorSituacao(@PathVariable String situacao) {
        return ResponseEntity.ok(indicadoresService.filtrarAtendimentosPorSituacao(situacao));
    }

    @GetMapping("/emergencias/prioridade")
    public ResponseEntity<List<ConsultaDTO>> listarEmergenciasPorPrioridade(
            @RequestParam(defaultValue = "false") boolean apenasAguardando) {
        return ResponseEntity.ok(indicadoresService.listarEmergenciasOrdenadasPorPrioridade(apenasAguardando));
    }
}
