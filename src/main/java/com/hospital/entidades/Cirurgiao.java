package com.hospital.entidades;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Cirurgião: realiza procedimentos cirúrgicos (com especialidade cirúrgica e RQE cadastrados),
 * além de consultas de rotina e atendimentos de emergência.
 */
@Entity
@DiscriminatorValue("CIRURGIAO")
public class Cirurgiao extends ProfissionalEspecializado {

    public Cirurgiao() {
        super();
    }

    public Cirurgiao(Long id, String nome, String registroProfissional, String especialidade,
                     String telefone, String email) {
        this(id, nome, registroProfissional, especialidade, null, telefone, email);
    }

    public Cirurgiao(Long id, String nome, String registroProfissional, String especialidade,
                     String rqe, String telefone, String email) {
        super(id, nome, registroProfissional, especialidade, rqe, telefone, email);
    }

    @Override
    public CategoriaProfissional getCategoria() {
        return CategoriaProfissional.CIRURGIAO;
    }
}
