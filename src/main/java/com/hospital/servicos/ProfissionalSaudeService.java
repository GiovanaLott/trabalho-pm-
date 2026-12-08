package com.hospital.servicos;

import com.hospital.dtos.ProfissionalSaudeDTO;
import com.hospital.entidades.*;
import com.hospital.excecoes.RecursoNaoEncontradoException;
import com.hospital.excecoes.TipoRecurso;
import com.hospital.excecoes.ProfissionalIncompativelException;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.repositorios.ProfissionalSaudeRepository;
import com.hospital.repositorios.ConsultaRepository;
import com.hospital.repositorios.InternacaoRepository;
import com.hospital.repositorios.ProcedimentoCirurgicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
public class ProfissionalSaudeService {

    private static final Set<SituacaoConsulta> SITUACOES_PENDENTES = EnumSet.of(
            SituacaoConsulta.AGENDADA, SituacaoConsulta.CONFIRMADA, SituacaoConsulta.EM_ATENDIMENTO);

    private final ProfissionalSaudeRepository profissionalRepository;
    private final ConsultaRepository consultaRepository;
    private final InternacaoRepository internacaoRepository;
    private final ProcedimentoCirurgicoRepository procedimentoRepository;

    public ProfissionalSaudeService(ProfissionalSaudeRepository profissionalRepository,
                                    ConsultaRepository consultaRepository,
                                    InternacaoRepository internacaoRepository,
                                    ProcedimentoCirurgicoRepository procedimentoRepository) {
        this.profissionalRepository = profissionalRepository;
        this.consultaRepository = consultaRepository;
        this.internacaoRepository = internacaoRepository;
        this.procedimentoRepository = procedimentoRepository;
    }

    @Transactional
    public ProfissionalSaudeDTO cadastrar(ProfissionalSaudeDTO dto) {
        if (dto == null) {
            throw new RegraNegocioException("Os dados do profissional são obrigatórios.");
        }
        if (profissionalRepository.existsByRegistroProfissional(dto.getRegistroProfissional())) {
            throw new RegraNegocioException("Já existe um profissional cadastrado com o registro: " + dto.getRegistroProfissional() + ".");
        }
        if (dto.getCategoria() == null) {
            throw new RegraNegocioException("A categoria profissional é obrigatória.");
        }
        validarDadosDaCategoria(dto.getCategoria(), dto);

        ProfissionalSaude profissional = switch (dto.getCategoria()) {
            case CLINICO_GERAL -> new ClinicoGeral();
            case ESPECIALISTA -> new Especialista();
            case CIRURGIAO -> new Cirurgiao();
        };
        aplicarDados(profissional, dto);

        ProfissionalSaude salvo = profissionalRepository.save(profissional);
        return new ProfissionalSaudeDTO(salvo);
    }

    /**
     * Especialistas precisam de especialidade e RQE; cirurgiões, de especialidade cirúrgica e RQE.
     * Sem esses dados o profissional não teria habilitação para os atendimentos da sua categoria.
     */
    private void validarDadosDaCategoria(CategoriaProfissional categoria, ProfissionalSaudeDTO dto) {
        boolean semEspecialidade = dto.getEspecialidade() == null || dto.getEspecialidade().isBlank();
        if (categoria == CategoriaProfissional.ESPECIALISTA && semEspecialidade) {
            throw new RegraNegocioException("A especialidade é obrigatória para profissionais especialistas.");
        }
        if (categoria == CategoriaProfissional.CIRURGIAO && semEspecialidade) {
            throw new RegraNegocioException("A especialidade cirúrgica é obrigatória para cirurgiões.");
        }
        if (categoria.isExigeRqe() && (dto.getRqe() == null || dto.getRqe().isBlank())) {
            throw new RegraNegocioException(
                    "O RQE (Registro de Qualificação de Especialista) é obrigatório para especialistas e cirurgiões.");
        }
    }

    private void aplicarDados(ProfissionalSaude profissional, ProfissionalSaudeDTO dto) {
        profissional.setNome(dto.getNome());
        profissional.setRegistroProfissional(dto.getRegistroProfissional());
        profissional.setEspecialidade(dto.getEspecialidade());
        profissional.setTelefone(dto.getTelefone());
        profissional.setEmail(dto.getEmail());
        if (profissional instanceof ProfissionalEspecializado especializado) {
            especializado.setRqe(dto.getRqe());
        }
    }

    @Transactional(readOnly = true)
    public List<ProfissionalSaudeDTO> listarTodos() {
        return profissionalRepository.findAll().stream()
                .map(ProfissionalSaudeDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ProfissionalSaudeDTO buscarPorId(Long id) {
        ProfissionalSaude profissional = buscarEntidade(id);
        return new ProfissionalSaudeDTO(profissional);
    }

    @Transactional(readOnly = true)
    public List<ProfissionalSaudeDTO> buscarPorEspecialidade(String especialidade) {
        if (especialidade == null || especialidade.isBlank()) {
            throw new RegraNegocioException("Informe uma especialidade para realizar a pesquisa.");
        }
        return profissionalRepository
                .findEspecialistasByEspecialidadeContainingIgnoreCase(especialidade.trim()).stream()
                .map(ProfissionalSaudeDTO::new)
                .collect(Collectors.toList());
    }

    /**
     * Profissionais aptos a realizar a modalidade informada. Para consulta especializada com
     * especialidade, só entram os especialistas daquela especialidade com RQE cadastrado.
     */
    @Transactional(readOnly = true)
    public List<ProfissionalSaudeDTO> listarAptos(ModalidadeAtendimento modalidade, String especialidade) {
        if (modalidade == null) {
            throw new RegraNegocioException("Informe a modalidade de atendimento.");
        }
        Predicate<ProfissionalSaude> apto;
        if (modalidade == ModalidadeAtendimento.ESPECIALIZADA && especialidade != null && !especialidade.isBlank()) {
            apto = p -> CompatibilidadeProfissional.avaliarConsultaEspecializada(p, especialidade.trim()).isEmpty();
        } else if (modalidade == ModalidadeAtendimento.ESPECIALIZADA) {
            apto = p -> p.podeRealizar(modalidade) && p.possuiEspecialidade() && p.possuiRqe();
        } else {
            apto = p -> p.podeRealizar(modalidade);
        }
        return filtrar(apto);
    }

    /** Cirurgiões com especialidade cirúrgica e RQE cadastrados. */
    @Transactional(readOnly = true)
    public List<ProfissionalSaudeDTO> listarHabilitadosParaCirurgia() {
        return filtrar(p -> CompatibilidadeProfissional.avaliarCirurgia(p).isEmpty());
    }

    private List<ProfissionalSaudeDTO> filtrar(Predicate<ProfissionalSaude> criterio) {
        return profissionalRepository.findAll().stream()
                .filter(criterio)
                .sorted(Comparator.comparing(ProfissionalSaude::getNome, String.CASE_INSENSITIVE_ORDER))
                .map(ProfissionalSaudeDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional
    public ProfissionalSaudeDTO atualizar(Long id, ProfissionalSaudeDTO dto) {
        ProfissionalSaude profissional = buscarEntidade(id);
        if (dto.getCategoria() != null && dto.getCategoria() != profissional.getCategoria()) {
            throw new RegraNegocioException("A categoria profissional não pode ser alterada após o cadastro.");
        }
        if (profissionalRepository.existsByRegistroProfissionalAndIdNot(dto.getRegistroProfissional(), id)) {
            throw new RegraNegocioException("Já existe outro profissional com o registro: " + dto.getRegistroProfissional() + ".");
        }
        validarDadosDaCategoria(profissional.getCategoria(), dto);
        validarConsultasPendentesAoTrocarEspecialidade(profissional, dto.getEspecialidade());
        aplicarDados(profissional, dto);
        return new ProfissionalSaudeDTO(profissionalRepository.save(profissional));
    }

    /**
     * Um especialista não pode mudar de especialidade enquanto tiver consultas especializadas pendentes
     * (agendadas, confirmadas ou em atendimento) que ficariam incompatíveis com a nova especialidade.
     */
    private void validarConsultasPendentesAoTrocarEspecialidade(ProfissionalSaude profissional,
                                                                 String novaEspecialidade) {
        if (!profissional.podeRealizar(ModalidadeAtendimento.ESPECIALIZADA)
                || mesmaEspecialidade(profissional.getEspecialidade(), novaEspecialidade)) {
            return;
        }
        long incompativeis = consultaRepository.findByProfissionalId(profissional.getId()).stream()
                .filter(consulta -> SITUACOES_PENDENTES.contains(consulta.getSituacao()))
                .filter(ConsultaEspecializada.class::isInstance)
                .map(ConsultaEspecializada.class::cast)
                .filter(consulta -> !mesmaEspecialidade(consulta.getEspecialidade(), novaEspecialidade))
                .count();
        if (incompativeis > 0) {
            throw new ProfissionalIncompativelException("A especialidade de " + profissional.getNome()
                    + " não pode ser alterada para " + novaEspecialidade + ": há " + incompativeis
                    + " consulta(s) especializada(s) pendente(s) que ficariam incompatíveis."
                    + " Cancele ou reagende essas consultas antes.");
        }
    }

    private static boolean mesmaEspecialidade(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    @Transactional
    public void excluir(Long id) {
        buscarEntidade(id);
        if (consultaRepository.existsByProfissionalId(id)
                || internacaoRepository.existsByProfissionalId(id)
                || procedimentoRepository.existsByCirurgiaoId(id)) {
            throw new RegraNegocioException(
                    "O profissional possui atendimentos no histórico e não pode ser excluído.");
        }
        profissionalRepository.deleteById(id);
    }

    private ProfissionalSaude buscarEntidade(Long id) {
        return profissionalRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.PROFISSIONAL, id));
    }
}
