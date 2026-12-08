package com.hospital.servicos;

import com.hospital.dtos.ConsultaDTO;
import com.hospital.dtos.ConsultaRequestDTO;
import com.hospital.entidades.*;
import com.hospital.excecoes.ChoqueHorarioException;
import com.hospital.excecoes.RecursoNaoEncontradoException;
import com.hospital.excecoes.TipoRecurso;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.funcional.FiltrosAtendimento;
import com.hospital.funcional.OrdenadoresAtendimento;
import com.hospital.funcional.ProcessadorDados;
import com.hospital.repositorios.ConsultaRepository;
import com.hospital.repositorios.PacienteRepository;
import com.hospital.repositorios.ProfissionalSaudeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
public class ConsultaService {

    private final ConsultaRepository consultaRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfissionalSaudeRepository profissionalRepository;
    private final AgendaService agendaService;

    public ConsultaService(ConsultaRepository consultaRepository,
                           PacienteRepository pacienteRepository,
                           ProfissionalSaudeRepository profissionalRepository,
                           AgendaService agendaService) {
        this.consultaRepository = consultaRepository;
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.agendaService = agendaService;
    }

    @Transactional
    public ConsultaDTO agendarConsulta(ConsultaRequestDTO dto) {
        if (dto.getDataHora() == null) {
            throw new RegraNegocioException("Data e hora da consulta são obrigatórias.");
        }

        ModalidadeAtendimento modalidade = dto.getModalidade() != null ? dto.getModalidade() : ModalidadeAtendimento.ROTINA;

        // Atendimentos de emergência podem ser registrados no momento atual
        if (modalidade != ModalidadeAtendimento.EMERGENCIA && dto.getDataHora().isBefore(LocalDateTime.now())) {
            throw new RegraNegocioException("Não é possível agendar consultas para datas passadas.");
        }

        Paciente paciente = pacienteRepository.findById(dto.getPacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.PACIENTE, dto.getPacienteId()));

        ProfissionalSaude profissional = profissionalRepository.findById(dto.getProfissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.PROFISSIONAL, dto.getProfissionalId()));

        // Compatibilidade do profissional verificada antes da agenda: um profissional que não pode
        // realizar a modalidade é recusado de imediato (422), sem consultar horários.
        CompatibilidadeProfissional.verificarConsulta(profissional, modalidade, dto.getEspecialidade());

        int duracaoMinutos = dto.getDuracaoMinutos() != null ? dto.getDuracaoMinutos() : 30;
        agendaService.validarDisponibilidade(profissional.getId(), dto.getDataHora(),
                dto.getDataHora().plusMinutes(duracaoMinutos), null, null);
        agendaService.validarDisponibilidadePaciente(paciente.getId(), dto.getDataHora(),
                dto.getDataHora().plusMinutes(duracaoMinutos), null, null);

        Consulta consulta = criarInstanciaPorModalidade(modalidade, dto);
        consulta.setPaciente(paciente);
        consulta.setProfissional(profissional);
        consulta.setDataHora(dto.getDataHora());
        consulta.setDuracaoMinutos(duracaoMinutos);
        consulta.setMotivoConsulta(dto.getMotivoConsulta());
        consulta.setObservacoesMedicas(dto.getObservacoesMedicas());
        consulta.setSituacao(SituacaoConsulta.AGENDADA);

        // Validação polimórfica específica de cada modalidade
        consulta.validarCondicoesAtendimento();

        Consulta consultaSalva = consultaRepository.save(consulta);
        return new ConsultaDTO(consultaSalva);
    }

    private Consulta criarInstanciaPorModalidade(ModalidadeAtendimento modalidade, ConsultaRequestDTO dto) {
        return switch (modalidade) {
            case ESPECIALIZADA -> {
                ConsultaEspecializada esp = new ConsultaEspecializada();
                esp.setEspecialidade(dto.getEspecialidade());
                yield esp;
            }
            case EMERGENCIA -> {
                AtendimentoEmergencia emergencia = new AtendimentoEmergencia();
                emergencia.setPrioridade(dto.getPrioridade());
                yield emergencia;
            }
            case ROTINA -> new ConsultaRotina();
        };
    }

    @Transactional(readOnly = true)
    public List<ConsultaDTO> listarTodas() {
        return consultaRepository.findAll().stream()
                .map(ConsultaDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ConsultaDTO buscarPorId(Long id) {
        Consulta consulta = buscarEntidadePorId(id);
        return new ConsultaDTO(consulta);
    }

    @Transactional
    public ConsultaDTO atualizarConsulta(Long id, ConsultaRequestDTO dto) {
        Consulta consulta = buscarEntidadePorId(id);
        if (consulta.getSituacao() != SituacaoConsulta.AGENDADA
                && consulta.getSituacao() != SituacaoConsulta.CONFIRMADA) {
            throw new RegraNegocioException(
                    "Apenas consultas agendadas ou confirmadas podem ser atualizadas.");
        }
        if (dto.getModalidade() != consulta.getModalidade()) {
            throw new RegraNegocioException(
                    "A modalidade não pode ser alterada; cancele e crie um novo agendamento.");
        }
        if (dto.getDataHora() == null || dto.getDataHora().isBefore(LocalDateTime.now())) {
            throw new RegraNegocioException("A nova data da consulta deve estar no futuro.");
        }

        Paciente paciente = pacienteRepository.findById(dto.getPacienteId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.PACIENTE, dto.getPacienteId()));
        ProfissionalSaude profissional = profissionalRepository.findById(dto.getProfissionalId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.PROFISSIONAL, dto.getProfissionalId()));
        CompatibilidadeProfissional.verificarConsulta(profissional, consulta.getModalidade(), dto.getEspecialidade());

        int duracaoMinutos = dto.getDuracaoMinutos() != null ? dto.getDuracaoMinutos() : 30;

        agendaService.validarDisponibilidade(profissional.getId(), dto.getDataHora(),
                dto.getDataHora().plusMinutes(duracaoMinutos), consulta.getId(), null);
        agendaService.validarDisponibilidadePaciente(paciente.getId(), dto.getDataHora(),
                dto.getDataHora().plusMinutes(duracaoMinutos), consulta.getId(), null);

        consulta.setPaciente(paciente);
        consulta.setProfissional(profissional);
        consulta.setDataHora(dto.getDataHora());
        consulta.setDuracaoMinutos(duracaoMinutos);
        consulta.setMotivoConsulta(dto.getMotivoConsulta());
        consulta.setObservacoesMedicas(dto.getObservacoesMedicas());
        if (consulta instanceof ConsultaEspecializada especializada) {
            especializada.setEspecialidade(dto.getEspecialidade());
        }
        if (consulta instanceof AtendimentoEmergencia emergencia) {
            emergencia.setPrioridade(dto.getPrioridade());
        }
        consulta.validarCondicoesAtendimento();
        return new ConsultaDTO(consultaRepository.save(consulta));
    }

    @Transactional(readOnly = true)
    public List<ConsultaDTO> buscarPorPaciente(Long pacienteId) {
        if (pacienteId == null) {
            throw new RegraNegocioException("O identificador do paciente é obrigatório para consulta.");
        }
        return consultaRepository.findByPacienteId(pacienteId).stream()
                .map(ConsultaDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ConsultaDTO> buscarPorProfissional(Long profissionalId) {
        if (profissionalId == null) {
            throw new RegraNegocioException("O identificador do profissional é obrigatório para consulta.");
        }
        return consultaRepository.findByProfissionalId(profissionalId).stream()
                .map(ConsultaDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ConsultaDTO> buscarPorSituacao(SituacaoConsulta situacao) {
        if (situacao == null) {
            throw new RegraNegocioException("A situação é obrigatória para consulta.");
        }
        return consultaRepository.findBySituacao(situacao).stream()
                .map(ConsultaDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ConsultaDTO> buscarPorModalidade(ModalidadeAtendimento modalidade) {
        if (modalidade == null) {
            throw new RegraNegocioException("A modalidade é obrigatória para realizar a pesquisa.");
        }
        Class<? extends Consulta> tipo = switch (modalidade) {
            case ROTINA -> ConsultaRotina.class;
            case ESPECIALIZADA -> ConsultaEspecializada.class;
            case EMERGENCIA -> AtendimentoEmergencia.class;
        };

        return consultaRepository.findByTipoConsulta(tipo).stream()
                .map(ConsultaDTO::new)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ConsultaDTO> buscarEmergenciasAguardando() {
        return ProcessadorDados.filtrarEOrdenar(
                        consultaRepository.findEmergenciasAguardandoAvaliacao(),
                        null,
                        OrdenadoresAtendimento.consultaPorPrioridadeEmergencia())
                .stream()
                .map(ConsultaDTO::new)
                .collect(Collectors.toList());
    }

    /** Consulta flexível utilizando {@link Predicate} e {@link Comparator}. */
    @Transactional(readOnly = true)
    public List<ConsultaDTO> consultar(Predicate<Consulta> criterio, Comparator<Consulta> ordenacao) {
        return ProcessadorDados.filtrarEOrdenar(consultaRepository.findAll(), criterio, ordenacao)
                .stream()
                .map(ConsultaDTO::new)
                .toList();
    }

    /** Filtra consultas por critérios opcionais combinados via {@link Predicate} e ordenação funcional. */
    @Transactional(readOnly = true)
    public List<ConsultaDTO> filtrar(Long pacienteId,
                                     Long profissionalId,
                                     SituacaoConsulta situacao,
                                     ModalidadeAtendimento modalidade,
                                     LocalDateTime inicio,
                                     LocalDateTime fim,
                                     boolean ordenarPorPrioridade) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data final do período não pode ser anterior à data inicial.");
        }
        Predicate<Consulta> criterio = ProcessadorDados.combinar(
                FiltrosAtendimento.consultaPorPaciente(pacienteId),
                FiltrosAtendimento.consultaPorProfissional(profissionalId),
                FiltrosAtendimento.consultaPorSituacao(situacao),
                FiltrosAtendimento.consultaPorModalidade(modalidade),
                (inicio != null || fim != null) ? FiltrosAtendimento.consultaNoPeriodo(inicio, fim) : null
        );
        Comparator<Consulta> ordenacao = ordenarPorPrioridade
                ? OrdenadoresAtendimento.consultaPorPrioridadeEmergencia()
                : OrdenadoresAtendimento.consultaPorDataHoraAsc();
        return consultar(criterio, ordenacao);
    }

    /** Lista atendimentos de emergência ordenados pela classificação de prioridade. */
    @Transactional(readOnly = true)
    public List<ConsultaDTO> listarEmergenciasOrdenadasPorPrioridade(boolean apenasAguardando) {
        Predicate<Consulta> criterio = apenasAguardando
                ? FiltrosAtendimento.emergenciaAguardandoAvaliacao()
                : FiltrosAtendimento.apenasEmergencias();
        return consultar(criterio, OrdenadoresAtendimento.consultaPorPrioridadeEmergencia());
    }

    @Transactional
    public ConsultaDTO confirmarConsulta(Long id) {
        Consulta consulta = buscarEntidadePorId(id);
        consulta.confirmar();
        return new ConsultaDTO(consultaRepository.save(consulta));
    }

    @Transactional
    public ConsultaDTO iniciarAtendimento(Long id) {
        Consulta consulta = buscarEntidadePorId(id);
        consulta.iniciarAtendimento();
        return new ConsultaDTO(consultaRepository.save(consulta));
    }

    @Transactional
    public ConsultaDTO finalizarConsulta(Long id, String observacoesMedicas) {
        Consulta consulta = buscarEntidadePorId(id);
        consulta.concluir(observacoesMedicas);
        return new ConsultaDTO(consultaRepository.save(consulta));
    }

    @Transactional
    public ConsultaDTO cancelarConsulta(Long id) {
        Consulta consulta = buscarEntidadePorId(id);
        consulta.cancelar();
        return new ConsultaDTO(consultaRepository.save(consulta));
    }

    @Transactional
    public ConsultaDTO registrarNaoComparecimento(Long id) {
        Consulta consulta = buscarEntidadePorId(id);
        consulta.registrarNaoComparecimento();
        return new ConsultaDTO(consultaRepository.save(consulta));
    }

    private Consulta buscarEntidadePorId(Long id) {
        return consultaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(TipoRecurso.CONSULTA, id));
    }

    private void validarChoqueHorarioMedico(Long profissionalId, LocalDateTime dataHora) {
        LocalDateTime inicioJanela = dataHora.minusMinutes(29);
        LocalDateTime fimJanela = dataHora.plusMinutes(29);

        List<Consulta> conflitos = consultaRepository.findConflitoHorarioProfissional(
                profissionalId, inicioJanela, fimJanela);

        if (!conflitos.isEmpty()) {
            throw new ChoqueHorarioException(
                    "O profissional de saúde já possui uma consulta agendada próxima a esse horário (" + dataHora + ")."
            );
        }
    }
}
