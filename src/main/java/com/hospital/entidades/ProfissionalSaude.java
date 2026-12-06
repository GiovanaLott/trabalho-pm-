package com.hospital.entidades;

import jakarta.persistence.*;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "profissionais_saude")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "categoria", discriminatorType = DiscriminatorType.STRING, length = 30)
public abstract class ProfissionalSaude {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(name = "registro_profissional", nullable = false, unique = true, length = 30)
    private String registroProfissional;

    @Column(length = 80)
    private String especialidade;

    @Column(length = 20)
    private String telefone;

    @Column(length = 100)
    private String email;

    protected ProfissionalSaude() {
    }

    protected ProfissionalSaude(Long id, String nome, String registroProfissional, String especialidade, String telefone, String email) {
        this.id = id;
        this.nome = nome;
        this.registroProfissional = registroProfissional;
        this.especialidade = especialidade;
        this.telefone = telefone;
        this.email = email;
    }

    // ------------------------------------------------------------------
    // Categoria e habilitação
    // ------------------------------------------------------------------

    /** Categoria do profissional, definida por cada subclasse. */
    public abstract CategoriaProfissional getCategoria();

    /** Modalidades de consulta que o profissional pode realizar, de acordo com a sua categoria. */
    public Set<ModalidadeAtendimento> getModalidadesPermitidas() {
        return getCategoria().getModalidadesPermitidas();
    }

    public boolean podeRealizar(ModalidadeAtendimento modalidade) {
        return getCategoria().podeRealizar(modalidade);
    }

    /** RQE (Registro de Qualificação de Especialista). Só especialistas e cirurgiões possuem. */
    public String getRqe() {
        return null;
    }

    public boolean possuiRqe() {
        return getRqe() != null && !getRqe().isBlank();
    }

    public boolean possuiEspecialidade() {
        return especialidade != null && !especialidade.isBlank();
    }

    /** Compara a especialidade do profissional com a informada, ignorando espaços e maiúsculas. */
    public boolean atuaNaEspecialidade(String especialidadeRequerida) {
        return possuiEspecialidade() && especialidadeRequerida != null
                && especialidade.trim().equalsIgnoreCase(especialidadeRequerida.trim());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getRegistroProfissional() {
        return registroProfissional;
    }

    public void setRegistroProfissional(String registroProfissional) {
        this.registroProfissional = registroProfissional;
    }

    public String getEspecialidade() {
        return especialidade;
    }

    public void setEspecialidade(String especialidade) {
        this.especialidade = especialidade;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProfissionalSaude that = (ProfissionalSaude) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
