package com.hospital.controladores;

import com.hospital.dtos.InternacaoDTO;
import com.hospital.dtos.InternacaoRequestDTO;
import com.hospital.entidades.StatusInternacao;
import com.hospital.servicos.InternacaoService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/internacoes")
public class InternacaoController {

    private final InternacaoService internacaoService;

    public InternacaoController(InternacaoService internacaoService) {
        this.internacaoService = internacaoService;
    }

    @PostMapping
    public ResponseEntity<InternacaoDTO> realizarInternacao(@Valid @RequestBody InternacaoRequestDTO dto) {
        InternacaoDTO internacaoRealizada = internacaoService.realizarInternacao(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(internacaoRealizada);
    }

    @GetMapping
    public ResponseEntity<List<InternacaoDTO>> listarTodas() {
        return ResponseEntity.ok(internacaoService.listarTodas());
    }

    @GetMapping("/em-andamento")
    public ResponseEntity<List<InternacaoDTO>> listarEmAndamento() {
        return ResponseEntity.ok(internacaoService.listarEmAndamento());
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<InternacaoDTO>> listarPorStatus(@PathVariable StatusInternacao status) {
        return ResponseEntity.ok(internacaoService.listarPorStatus(status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InternacaoDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(internacaoService.buscarPorId(id));
    }

    @GetMapping("/paciente/{pacienteId}")
    public ResponseEntity<List<InternacaoDTO>> buscarPorPaciente(@PathVariable Long pacienteId) {
        return ResponseEntity.ok(internacaoService.buscarPorPaciente(pacienteId));
    }

    @GetMapping("/paciente/{pacienteId}/historico")
    public ResponseEntity<List<InternacaoDTO>> buscarHistoricoPorPaciente(@PathVariable Long pacienteId) {
        return ResponseEntity.ok(internacaoService.buscarHistoricoPorPaciente(pacienteId));
    }

    @GetMapping("/quarto/{quartoId}")
    public ResponseEntity<List<InternacaoDTO>> buscarHistoricoPorQuarto(@PathVariable Long quartoId) {
        return ResponseEntity.ok(internacaoService.buscarHistoricoPorQuarto(quartoId));
    }

    @GetMapping("/periodo")
    public ResponseEntity<List<InternacaoDTO>> buscarHistoricoPorPeriodo(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim) {
        return ResponseEntity.ok(internacaoService.buscarHistoricoPorPeriodo(inicio, fim));
    }

    @PutMapping("/{id}/alta")
    public ResponseEntity<InternacaoDTO> darAlta(@PathVariable Long id,
                                                 @RequestParam(required = false) String observacoesAlta) {
        if (observacoesAlta != null) {
            return ResponseEntity.ok(internacaoService.darAlta(id, observacoesAlta));
        }
        return ResponseEntity.ok(internacaoService.darAlta(id));
    }

    @PutMapping("/{id}/cancelar")
    public ResponseEntity<InternacaoDTO> cancelarInternacao(@PathVariable Long id) {
        return ResponseEntity.ok(internacaoService.cancelarInternacao(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InternacaoDTO> atualizarInformacoes(@PathVariable Long id,
                                                              @RequestBody com.hospital.dtos.InternacaoUpdateDTO dto) {
        return ResponseEntity.ok(internacaoService.atualizarInformacoes(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelarInternacaoLogicamente(@PathVariable Long id) {
        internacaoService.cancelarInternacao(id);
        return ResponseEntity.noContent().build();
    }
}
