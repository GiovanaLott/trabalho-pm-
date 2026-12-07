package com.hospital.controladores;

import com.hospital.dtos.ConsultasPorPeriodoDTO;
import com.hospital.dtos.IndicadorModalidadeDTO;
import com.hospital.dtos.IndicadorProfissionalDTO;
import com.hospital.dtos.IndicadorQuartosDTO;
import com.hospital.dtos.PainelIndicadoresDTO;
import com.hospital.servicos.IndicadoresService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Endpoints dos indicadores e informações gerenciais do hospital.
 */
@RestController
@RequestMapping("/indicadores")
public class IndicadoresController {

    private final IndicadoresService indicadoresService;

    public IndicadoresController(IndicadoresService indicadoresService) {
        this.indicadoresService = indicadoresService;
    }

    @GetMapping("/painel")
    public ResponseEntity<PainelIndicadoresDTO> painel(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim,
            @RequestParam(defaultValue = "false") boolean apenasConcluidas) {
        return ResponseEntity.ok(indicadoresService.gerarPainelIndicadores(inicio, fim, apenasConcluidas));
    }

    @GetMapping("/consultas-por-periodo")
    public ResponseEntity<ConsultasPorPeriodoDTO> consultasPorPeriodo(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim,
            @RequestParam(defaultValue = "false") boolean apenasConcluidas) {
        return ResponseEntity.ok(indicadoresService.consultarQuantidadeConsultasPorPeriodo(
                inicio, fim, apenasConcluidas));
    }

    @GetMapping("/atendimentos-por-modalidade")
    public ResponseEntity<List<IndicadorModalidadeDTO>> atendimentosPorModalidade() {
        return ResponseEntity.ok(indicadoresService.consultarAtendimentosPorModalidade(null));
    }

    @GetMapping("/quartos")
    public ResponseEntity<IndicadorQuartosDTO> quartos() {
        return ResponseEntity.ok(indicadoresService.consultarIndicadorQuartos());
    }

    @GetMapping("/atendimentos-por-profissional")
    public ResponseEntity<List<IndicadorProfissionalDTO>> atendimentosPorProfissional() {
        return ResponseEntity.ok(indicadoresService.consultarAtendimentosPorProfissional(null));
    }
}
