package com.hospital.entidades;

import com.hospital.excecoes.ProfissionalIncompativelException;
import com.hospital.excecoes.RegraNegocioException;

import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Regras de compatibilidade entre profissionais e atendimentos, concentradas em um só lugar.
 *
 * <ul>
 *   <li><b>Modalidade:</b> a categoria do profissional precisa permitir a modalidade da consulta
 *       (ver a matriz em {@link CategoriaProfissional}).</li>
 *   <li><b>Consulta especializada:</b> além da categoria especialista, o profissional precisa ter a
 *       especialidade solicitada e o RQE cadastrado.</li>
 *   <li><b>Cirurgia:</b> somente cirurgiões com especialidade cirúrgica e RQE cadastrados.</li>
 * </ul>
 *
 * Os métodos {@code avaliar...} devolvem o motivo da incompatibilidade (ou vazio, se o profissional
 * estiver apto) e servem para consultas e filtros; os métodos {@code verificar...} lançam
 * {@link ProfissionalIncompativelException} e são usados antes de gravar um atendimento.
 */
public final class CompatibilidadeProfissional {

    private CompatibilidadeProfissional() {
    }

    // ------------------------------------------------------------------
    // Avaliação (sem exceção)
    // ------------------------------------------------------------------

    public static Optional<String> avaliarModalidade(ProfissionalSaude profissional, ModalidadeAtendimento modalidade) {
        exigirProfissional(profissional);
        if (modalidade == null || profissional.podeRealizar(modalidade)) {
            return Optional.empty();
        }
        String categoriasAptas = CategoriaProfissional.quePodemRealizar(modalidade).stream()
                .map(CategoriaProfissional::getDescricao)
                .collect(Collectors.joining(", "));
        return Optional.of(String.format(
                "%s exige um profissional da categoria %s. O profissional %s é da categoria %s.",
                modalidade.getDescricao(), categoriasAptas, profissional.getNome(),
                profissional.getCategoria().getDescricao()));
    }

    public static Optional<String> avaliarConsultaEspecializada(ProfissionalSaude profissional,
                                                                String especialidadeRequerida) {
        Optional<String> modalidade = avaliarModalidade(profissional, ModalidadeAtendimento.ESPECIALIZADA);
        if (modalidade.isPresent()) {
            return modalidade;
        }
        if (!profissional.possuiEspecialidade()) {
            return Optional.of("O profissional selecionado não possui especialidade cadastrada.");
        }
        if (!profissional.atuaNaEspecialidade(especialidadeRequerida)) {
            return Optional.of("O profissional selecionado (" + profissional.getEspecialidade().trim()
                    + ") não possui especialidade compatível com o atendimento solicitado ("
                    + especialidadeRequerida + ").");
        }
        if (!profissional.possuiRqe()) {
            return Optional.of("O profissional " + profissional.getNome()
                    + " não possui RQE (Registro de Qualificação de Especialista) cadastrado e não está"
                    + " habilitado para consultas especializadas.");
        }
        return Optional.empty();
    }

    public static Optional<String> avaliarCirurgia(ProfissionalSaude profissional) {
        exigirProfissional(profissional);
        if (!profissional.getCategoria().isRealizaCirurgias()) {
            return Optional.of("Procedimentos cirúrgicos só podem ser realizados por um profissional da categoria "
                    + CategoriaProfissional.CIRURGIAO.getDescricao() + ". O profissional " + profissional.getNome()
                    + " é da categoria " + profissional.getCategoria().getDescricao() + ".");
        }
        if (!profissional.possuiEspecialidade()) {
            return Optional.of("O cirurgião " + profissional.getNome()
                    + " não possui especialidade cirúrgica cadastrada e não está habilitado para realizar cirurgias.");
        }
        if (!profissional.possuiRqe()) {
            return Optional.of("O cirurgião " + profissional.getNome()
                    + " não possui RQE (Registro de Qualificação de Especialista) cadastrado e não está"
                    + " habilitado para realizar cirurgias.");
        }
        return Optional.empty();
    }

    // ------------------------------------------------------------------
    // Verificação (lança ProfissionalIncompativelException)
    // ------------------------------------------------------------------

    public static void verificarModalidade(ProfissionalSaude profissional, ModalidadeAtendimento modalidade) {
        lancarSeIncompativel(avaliarModalidade(profissional, modalidade));
    }

    public static void verificarConsultaEspecializada(ProfissionalSaude profissional, String especialidadeRequerida) {
        lancarSeIncompativel(avaliarConsultaEspecializada(profissional, especialidadeRequerida));
    }

    /**
     * Verifica o profissional para uma consulta: na modalidade especializada com especialidade
     * informada, exige a habilitação completa; nas demais, a compatibilidade da categoria.
     * A obrigatoriedade da própria especialidade é validada pela {@link ConsultaEspecializada}.
     */
    public static void verificarConsulta(ProfissionalSaude profissional, ModalidadeAtendimento modalidade,
                                         String especialidadeRequerida) {
        if (modalidade == ModalidadeAtendimento.ESPECIALIZADA
                && especialidadeRequerida != null && !especialidadeRequerida.isBlank()) {
            verificarConsultaEspecializada(profissional, especialidadeRequerida);
        } else {
            verificarModalidade(profissional, modalidade);
        }
    }

    public static void verificarCirurgia(ProfissionalSaude profissional) {
        lancarSeIncompativel(avaliarCirurgia(profissional));
    }

    private static void lancarSeIncompativel(Optional<String> motivo) {
        if (motivo.isPresent()) {
            throw new ProfissionalIncompativelException(motivo.get());
        }
    }

    private static void exigirProfissional(ProfissionalSaude profissional) {
        if (profissional == null) {
            throw new RegraNegocioException("Profissional de saúde é obrigatório para o atendimento.");
        }
    }
}
