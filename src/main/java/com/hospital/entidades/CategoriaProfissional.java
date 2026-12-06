package com.hospital.entidades;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Categorias de profissional e a matriz de compatibilidade com os atendimentos do hospital.
 *
 * <pre>
 *                  Rotina  Especializada  Emergência  Cirurgia
 *  Clínico geral     sim       não           sim        não
 *  Especialista      sim       sim*          sim        não
 *  Cirurgião         sim       não           sim        sim*
 * </pre>
 * (*) exige habilitação: especialidade compatível e RQE cadastrado.
 */
public enum CategoriaProfissional {

    CLINICO_GERAL("Clínico geral",
            EnumSet.of(ModalidadeAtendimento.ROTINA, ModalidadeAtendimento.EMERGENCIA), false, false),
    ESPECIALISTA("Especialista",
            EnumSet.of(ModalidadeAtendimento.ROTINA, ModalidadeAtendimento.ESPECIALIZADA,
                    ModalidadeAtendimento.EMERGENCIA), false, true),
    CIRURGIAO("Cirurgião",
            EnumSet.of(ModalidadeAtendimento.ROTINA, ModalidadeAtendimento.EMERGENCIA), true, true);

    private final String descricao;
    private final Set<ModalidadeAtendimento> modalidadesPermitidas;
    private final boolean realizaCirurgias;
    private final boolean exigeRqe;

    CategoriaProfissional(String descricao, Set<ModalidadeAtendimento> modalidadesPermitidas,
                          boolean realizaCirurgias, boolean exigeRqe) {
        this.descricao = descricao;
        this.modalidadesPermitidas = Collections.unmodifiableSet(modalidadesPermitidas);
        this.realizaCirurgias = realizaCirurgias;
        this.exigeRqe = exigeRqe;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Modalidades de consulta que a categoria pode realizar. */
    public Set<ModalidadeAtendimento> getModalidadesPermitidas() {
        return modalidadesPermitidas;
    }

    public boolean podeRealizar(ModalidadeAtendimento modalidade) {
        return modalidade != null && modalidadesPermitidas.contains(modalidade);
    }

    public boolean isRealizaCirurgias() {
        return realizaCirurgias;
    }

    /** Especialistas e cirurgiões precisam do RQE (Registro de Qualificação de Especialista). */
    public boolean isExigeRqe() {
        return exigeRqe;
    }

    /** Categorias que podem realizar a modalidade informada. */
    public static List<CategoriaProfissional> quePodemRealizar(ModalidadeAtendimento modalidade) {
        return Arrays.stream(values()).filter(c -> c.podeRealizar(modalidade)).toList();
    }
}
