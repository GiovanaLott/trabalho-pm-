package com.hospital.controladores;

import com.hospital.dtos.ProfissionalSaudeDTO;
import com.hospital.entidades.ModalidadeAtendimento;
import com.hospital.servicos.ProfissionalSaudeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/profissionais")
public class ProfissionalController {

    private final ProfissionalSaudeService profissionalService;

    public ProfissionalController(ProfissionalSaudeService profissionalService) {
        this.profissionalService = profissionalService;
    }

    @PostMapping
    public ResponseEntity<ProfissionalSaudeDTO> cadastrar(@Valid @RequestBody ProfissionalSaudeDTO dto) {
        ProfissionalSaudeDTO profissionalSalvo = profissionalService.cadastrar(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(profissionalSalvo);
    }

    @GetMapping
    public ResponseEntity<List<ProfissionalSaudeDTO>> listarTodos() {
        return ResponseEntity.ok(profissionalService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProfissionalSaudeDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(profissionalService.buscarPorId(id));
    }

    @GetMapping("/especialidade/{especialidade}")
    public ResponseEntity<List<ProfissionalSaudeDTO>> buscarPorEspecialidade(
            @PathVariable String especialidade) {
        return ResponseEntity.ok(profissionalService.buscarPorEspecialidade(especialidade));
    }

    /**
     * Profissionais aptos a realizar uma modalidade de consulta, segundo a matriz de compatibilidade.
     * Ex.: {@code /profissionais/aptos?modalidade=ESPECIALIZADA&especialidade=Cardiologia}.
     */
    @GetMapping("/aptos")
    public ResponseEntity<List<ProfissionalSaudeDTO>> listarAptos(@RequestParam ModalidadeAtendimento modalidade,
                                                                  @RequestParam(required = false) String especialidade) {
        return ResponseEntity.ok(profissionalService.listarAptos(modalidade, especialidade));
    }

    /** Cirurgiões habilitados (com especialidade cirúrgica e RQE) para realizar procedimentos. */
    @GetMapping("/aptos/cirurgia")
    public ResponseEntity<List<ProfissionalSaudeDTO>> listarHabilitadosParaCirurgia() {
        return ResponseEntity.ok(profissionalService.listarHabilitadosParaCirurgia());
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProfissionalSaudeDTO> atualizar(@PathVariable Long id,
                                                          @Valid @RequestBody ProfissionalSaudeDTO dto) {
        return ResponseEntity.ok(profissionalService.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        profissionalService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
