package com.hospital.entidades;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

/**
 * Profissional com título de especialista (especialistas e cirurgiões). Além do registro no
 * conselho (CRM), possui o RQE — Registro de Qualificação de Especialista —, que o habilita a
 * realizar consultas especializadas ou cirurgias na sua especialidade.
 */
@Entity
public abstract class ProfissionalEspecializado extends ProfissionalSaude {

    @Column(length = 10)
    private String rqe;

    protected ProfissionalEspecializado() {
        super();
    }

    protected ProfissionalEspecializado(Long id, String nome, String registroProfissional, String especialidade,
                                        String rqe, String telefone, String email) {
        super(id, nome, registroProfissional, especialidade, telefone, email);
        setRqe(rqe);
    }

    @Override
    public String getRqe() {
        return rqe;
    }

    public void setRqe(String rqe) {
        this.rqe = rqe == null || rqe.isBlank() ? null : rqe.trim();
    }
}
