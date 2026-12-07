package com.hospital.controladores;

import com.hospital.dtos.ConsultaDTO;
import com.hospital.dtos.ConsultaRequestDTO;
import com.hospital.entidades.ModalidadeAtendimento;
import com.hospital.entidades.SituacaoConsulta;
import com.hospital.servicos.ConsultaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/consultas")
public class ConsultaController {

    private final ConsultaService consultaService;

    public ConsultaController(ConsultaService consultaService) {
        this.consultaService = consultaService;
    }

    @PostMapping
    public ResponseEntity<ConsultaDTO> agendarConsulta(@Valid @RequestBody ConsultaRequestDTO dto) {
        ConsultaDTO consultaAgendada = consultaService.agendarConsulta(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(consultaAgendada);
    }

    @GetMapping
    public ResponseEntity<List<ConsultaDTO>> listarTodas(
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) Long profissionalId,
            @RequestParam(required = false) SituacaoConsulta situacao,
            @RequestParam(required = false) ModalidadeAtendimento modalidade,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim,
            @RequestParam(defaultValue = "false") boolean ordenarPorPrioridade) {
        boolean semFiltros = pacienteId == null && profissionalId == null && situacao == null
                && modalidade == null && inicio == null && fim == null && !ordenarPorPrioridade;
        if (semFiltros) {
            return ResponseEntity.ok(consultaService.listarTodas());
        }
        return ResponseEntity.ok(consultaService.filtrar(
                pacienteId, profissionalId, situacao, modalidade, inicio, fim, ordenarPorPrioridade));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConsultaDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(consultaService.buscarPorId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ConsultaDTO> atualizarConsulta(@PathVariable Long id,
                                                         @Valid @RequestBody ConsultaRequestDTO dto) {
        return ResponseEntity.ok(consultaService.atualizarConsulta(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelarConsultaLogicamente(@PathVariable Long id) {
        consultaService.cancelarConsulta(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/paciente/{pacienteId}")
    public ResponseEntity<List<ConsultaDTO>> buscarPorPaciente(@PathVariable Long pacienteId) {
        return ResponseEntity.ok(consultaService.buscarPorPaciente(pacienteId));
    }

    @GetMapping("/profissional/{profissionalId}")
    public ResponseEntity<List<ConsultaDTO>> buscarPorProfissional(@PathVariable Long profissionalId) {
        return ResponseEntity.ok(consultaService.buscarPorProfissional(profissionalId));
    }

    @GetMapping("/situacao/{situacao}")
    public ResponseEntity<List<ConsultaDTO>> buscarPorSituacao(@PathVariable SituacaoConsulta situacao) {
        return ResponseEntity.ok(consultaService.buscarPorSituacao(situacao));
    }

    @GetMapping("/modalidade/{modalidade}")
    public ResponseEntity<List<ConsultaDTO>> buscarPorModalidade(@PathVariable ModalidadeAtendimento modalidade) {
        return ResponseEntity.ok(consultaService.buscarPorModalidade(modalidade));
    }

    @GetMapping("/emergencias/aguardando")
    public ResponseEntity<List<ConsultaDTO>> buscarEmergenciasAguardando() {
        return ResponseEntity.ok(consultaService.buscarEmergenciasAguardando());
    }

    @GetMapping("/emergencias/prioridade")
    public ResponseEntity<List<ConsultaDTO>> listarEmergenciasPorPrioridade(
            @RequestParam(defaultValue = "false") boolean apenasAguardando) {
        return ResponseEntity.ok(consultaService.listarEmergenciasOrdenadasPorPrioridade(apenasAguardando));
    }

    @PutMapping("/{id}/confirmar")
    public ResponseEntity<ConsultaDTO> confirmarConsulta(@PathVariable Long id) {
        return ResponseEntity.ok(consultaService.confirmarConsulta(id));
    }

    @PutMapping("/{id}/iniciar")
    public ResponseEntity<ConsultaDTO> iniciarAtendimento(@PathVariable Long id) {
        return ResponseEntity.ok(consultaService.iniciarAtendimento(id));
    }

    @PutMapping("/{id}/concluir")
    public ResponseEntity<ConsultaDTO> concluirConsulta(@PathVariable Long id,
                                                        @RequestParam(required = false) String observacoesMedicas) {
        return ResponseEntity.ok(consultaService.finalizarConsulta(id, observacoesMedicas));
    }

    @PutMapping("/{id}/finalizar")
    public ResponseEntity<ConsultaDTO> finalizarConsulta(@PathVariable Long id,
                                                         @RequestParam(required = false) String observacoesMedicas) {
        return ResponseEntity.ok(consultaService.finalizarConsulta(id, observacoesMedicas));
    }

    @PutMapping("/{id}/nao-compareceu")
    public ResponseEntity<ConsultaDTO> registrarNaoComparecimento(@PathVariable Long id) {
        return ResponseEntity.ok(consultaService.registrarNaoComparecimento(id));
    }

    @PutMapping("/{id}/cancelar")
    public ResponseEntity<ConsultaDTO> cancelarConsulta(@PathVariable Long id) {
        return ResponseEntity.ok(consultaService.cancelarConsulta(id));
    }
}
