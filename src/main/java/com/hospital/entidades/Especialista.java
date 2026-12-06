package com.hospital.entidades;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** Médico especialista: realiza consultas de rotina, de emergência e especializadas na sua especialidade. */
@Entity
@DiscriminatorValue("ESPECIALISTA")
public class Especialista extends ProfissionalEspecializado {

    public Especialista() {
        super();
    }

    public Especialista(Long id, String nome, String registroProfissional, String especialidade,
                        String telefone, String email) {
        this(id, nome, registroProfissional, especialidade, null, telefone, email);
    }

    public Especialista(Long id, String nome, String registroProfissional, String especialidade,
                        String rqe, String telefone, String email) {
        super(id, nome, registroProfissional, especialidade, rqe, telefone, email);
    }

    @Override
    public CategoriaProfissional getCategoria() {
        return CategoriaProfissional.ESPECIALISTA;
    }
}
