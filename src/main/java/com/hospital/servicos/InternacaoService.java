package com.hospital.servicos;

import com.hospital.dtos.InternacaoDTO;
import com.hospital.dtos.InternacaoRequestDTO;
import com.hospital.entidades.*;
import com.hospital.excecoes.RecursoNaoEncontradoException;
import com.hospital.excecoes.TipoRecurso;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.repositorios.InternacaoRepository;
import com.hospital.repositorios.PacienteRepository;
import com.hospital.repositorios.ProfissionalSaudeRepository;
import com.hospital.repositorios.QuartoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
public class InternacaoService {

    private final InternacaoRepository internacaoRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfissionalSaudeRepository profissionalRepository;
    private final QuartoRepository quartoRepository;

    public InternacaoService(InternacaoRepository internacaoRepository,
                             PacienteRepository pacienteRepository,
                             ProfissionalSaudeRepository profissionalRepository,
                             QuartoRepository quartoRepository) {
        this.internacaoRepository = internacaoRepository;
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.quartoRepository = quartoRepository;
    }

    @Transactional
    public InternacaoDTO realizarInternacao(InternacaoRequestDTO dto) {
        if (dto == null) {
            throw new RegraNegocioException("Os dados da internação são obrigatórios.");
        }
        Paciente paciente = pacienteRepository.findById(dto.getPacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.PACIENTE, dto.getPacienteId()));

        ProfissionalSaude profissional = profissionalRepository.findById(dto.getProfissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.PROFISSIONAL, dto.getProfissionalId()));

        Quarto quarto = quartoRepository.findById(dto.getQuartoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.QUARTO, dto.getQuartoId()));

        if (internacaoRepository.existsByPacienteIdAndStatus(paciente.getId(), StatusInternacao.EM_ANDAMENTO)) {
            throw new RegraNegocioException("O paciente " + paciente.getNome() + " já possui uma internação em andamento.");
        }

        Internacao internacao = new Internacao();
        internacao.setPaciente(paciente);
        internacao.setProfissional(profissional);
        internacao.setQuarto(quarto);
        internacao.setDataEntrada(dto.getDataEntrada() != null ? dto.getDataEntrada() : LocalDateTime.now());
        internacao.setDataPrevistaAlta(dto.getDataPrevistaAlta());
        internacao.setObservacoes(dto.getObservacoes());
        internacao.setStatus(StatusInternacao.EM_ANDAMENTO);

        internacao.validarDatas();

        // O próprio quarto verifica manutenção, vagas e os requisitos do seu tipo (ex.: UTI exige justificativa)
        // e ocupa o leito; lança QuartoSemVagasException se não houver vaga.
        quarto.registrarAdmissao(internacao);
        quartoRepository.save(quarto);

        Internacao salva = internacaoRepository.save(internacao);
        return new InternacaoDTO(salva);
    }

    @Transactional
    public InternacaoDTO darAlta(Long internacaoId) {
        return darAlta(internacaoId, null);
    }

    @Transactional
    public InternacaoDTO darAlta(Long internacaoId, String observacoesAlta) {
        Internacao internacao = internacaoRepository.findById(internacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.INTERNACAO, internacaoId));

        internacao.registrarAlta(LocalDateTime.now(), observacoesAlta);

        Quarto quarto = internacao.getQuarto();
        quarto.decrementarOcupacao();
        quartoRepository.save(quarto);

        Internacao atualizada = internacaoRepository.save(internacao);
        return new InternacaoDTO(atualizada);
    }

    @Transactional
    public InternacaoDTO cancelarInternacao(Long internacaoId) {
        Internacao internacao = internacaoRepository.findById(internacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.INTERNACAO, internacaoId));

        internacao.cancelar();

        Quarto quarto = internacao.getQuarto();
        quarto.decrementarOcupacao();
        quartoRepository.save(quarto);

        Internacao atualizada = internacaoRepository.save(internacao);
        return new InternacaoDTO(atualizada);
    }

    @Transactional
    public InternacaoDTO atualizarInformacoes(Long internacaoId, com.hospital.dtos.InternacaoUpdateDTO dto) {
        Internacao internacao = internacaoRepository.findById(internacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.INTERNACAO, internacaoId));

        if (internacao.getStatus() != StatusInternacao.EM_ANDAMENTO) {
            throw new RegraNegocioException("Apenas internações em andamento podem ser atualizadas.");
        }

        if (dto != null) {
            if (dto.getObservacoes() != null) {
                internacao.setObservacoes(dto.getObservacoes());
            }
            if (dto.getDataPrevistaAlta() != null) {
                if (dto.getDataPrevistaAlta().isBefore(internacao.getDataEntrada().toLocalDate())) {
                    throw new RegraNegocioException(
                            "A data prevista de alta não pode ser anterior à data de entrada.");
                }
                internacao.setDataPrevistaAlta(dto.getDataPrevistaAlta());
            }
        }

        Internacao atualizada = internacaoRepository.save(internacao);
        return new InternacaoDTO(atualizada);
    }

    @Transactional(readOnly = true)
    public List<InternacaoDTO> listarTodas() {
        return internacaoRepository.findAll().stream()
                .map(InternacaoDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InternacaoDTO> listarEmAndamento() {
        return listarPorStatus(StatusInternacao.EM_ANDAMENTO);
    }

    @Transactional(readOnly = true)
    public List<InternacaoDTO> listarPorStatus(StatusInternacao status) {
        return internacaoRepository.findByStatus(status).stream()
                .map(InternacaoDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public InternacaoDTO buscarPorId(Long id) {
        Internacao internacao = internacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.INTERNACAO, id));
        return new InternacaoDTO(internacao);
    }

    @Transactional(readOnly = true)
    public List<InternacaoDTO> buscarPorPaciente(Long pacienteId) {
        return internacaoRepository.findByPacienteId(pacienteId).stream()
                .map(InternacaoDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InternacaoDTO> buscarHistoricoPorPaciente(Long pacienteId) {
        return internacaoRepository.findByPacienteIdOrderByDataEntradaDesc(pacienteId).stream()
                .map(InternacaoDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InternacaoDTO> buscarHistoricoPorQuarto(Long quartoId) {
        return internacaoRepository.findByQuartoIdOrderByDataEntradaDesc(quartoId).stream()
                .map(InternacaoDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InternacaoDTO> buscarHistoricoPorPeriodo(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio == null || fim == null) {
            throw new RegraNegocioException("As datas de início e fim do período são obrigatórias.");
        }
        if (fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data final do período não pode ser anterior à data inicial.");
        }
        return internacaoRepository.findByDataEntradaBetweenOrderByDataEntradaDesc(inicio, fim).stream()
                .map(InternacaoDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InternacaoDTO> filtrarInternacoes(Predicate<Internacao> criterio) {
        Predicate<Internacao> filtro = criterio != null ? criterio : i -> true;
        return internacaoRepository.findAll().stream()
                .filter(filtro)
                .map(InternacaoDTO::new)
                .collect(Collectors.toList());
    }
}
