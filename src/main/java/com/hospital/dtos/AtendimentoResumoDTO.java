package com.hospital.dtos;

import com.hospital.entidades.Atendimento;
import com.hospital.entidades.AtendimentoEmergencia;
import com.hospital.entidades.Consulta;
import com.hospital.entidades.ConsultaEspecializada;
import com.hospital.entidades.PrioridadeAtendimento;
import com.hospital.entidades.ProcedimentoCirurgico;
import com.hospital.funcional.FiltrosAtendimento;

import java.time.LocalDateTime;

/**
 * Representação unificada de qualquer {@link Atendimento} (consulta ou procedimento cirúrgico)
 * para consultas e filtros combinados.
 */
public record AtendimentoResumoDTO(
        Long id,
        String tipoAtendimento,
        String modalidade,
        Long pacienteId,
        String pacienteNome,
        Long profissionalId,
        String profissionalNome,
        LocalDateTime inicioPrevisto,
        Integer duracaoMinutos,
        String situacao,
        String descricao,
        PrioridadeAtendimento prioridade,
        String especialidade) {

    public static AtendimentoResumoDTO de(Atendimento atendimento) {
        if (atendimento == null) {
            return null;
        }
        String tipo = atendimento instanceof ProcedimentoCirurgico ? "CIRURGIA" : "CONSULTA";
        String modalidade = FiltrosAtendimento.extrairModalidade(atendimento);
        String situacao = FiltrosAtendimento.extrairSituacao(atendimento);

        String descricao = null;
        PrioridadeAtendimento prioridade = null;
        String especialidade = null;

        if (atendimento instanceof Consulta consulta) {
            descricao = consulta.getMotivoConsulta();
            if (consulta instanceof AtendimentoEmergencia emergencia) {
                prioridade = emergencia.getPrioridade();
            } else if (consulta instanceof ConsultaEspecializada especializada) {
                especialidade = especializada.getEspecialidade();
            }
        } else if (atendimento instanceof ProcedimentoCirurgico cirurgia) {
            descricao = cirurgia.getDescricao();
        }

        return new AtendimentoResumoDTO(
                atendimento.getId(),
                tipo,
                modalidade,
                atendimento.getPaciente() != null ? atendimento.getPaciente().getId() : null,
                atendimento.getPaciente() != null ? atendimento.getPaciente().getNome() : null,
                atendimento.getProfissional() != null ? atendimento.getProfissional().getId() : null,
                atendimento.getProfissional() != null ? atendimento.getProfissional().getNome() : null,
                atendimento.getInicioPrevisto(),
                atendimento.getDuracaoMinutos(),
                situacao,
                descricao,
                prioridade,
                especialidade
        );
    }
}
