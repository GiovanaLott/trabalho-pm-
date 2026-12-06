package com.hospital.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.hospital.entidades.CategoriaProfissional;
import com.hospital.entidades.ModalidadeAtendimento;
import com.hospital.entidades.ProfissionalSaude;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.List;

public class ProfissionalSaudeDTO {

    private Long id;

    @NotBlank(message = "O nome é obrigatório.")
    private String nome;

    @NotBlank(message = "O registro profissional é obrigatório.")
    private String registroProfissional;

    @NotNull(message = "A categoria profissional é obrigatória.")
    private CategoriaProfissional categoria;

    private String especialidade;

    /** Registro de Qualificação de Especialista: obrigatório para especialistas e cirurgiões. */
    @Pattern(regexp = "^\\s*\\d{1,10}\\s*$", message = "O RQE deve conter apenas números (até 10 dígitos).")
    private String rqe;

    private String telefone;

    @Email(message = "E-mail inválido.")
    private String email;

    /** Modalidades de consulta que o profissional pode realizar (calculado). */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private List<ModalidadeAtendimento> modalidadesPermitidas;

    /** Indica se o profissional está habilitado a realizar cirurgias (calculado). */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean habilitadoParaCirurgias;

    /**
     * Indica especialista ou cirurgião sem especialidade ou sem RQE (ex.: cadastrado antes da Sprint 3):
     * ele não consegue realizar consultas especializadas ou cirurgias até ter o cadastro completado.
     */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean habilitacaoPendente;

    public ProfissionalSaudeDTO() {
    }

    public ProfissionalSaudeDTO(Long id, String nome, String registroProfissional, String especialidade, String telefone, String email) {
        this.id = id;
        this.nome = nome;
        this.registroProfissional = registroProfissional;
        this.especialidade = especialidade;
        this.telefone = telefone;
        this.email = email;
    }
    public ProfissionalSaudeDTO(ProfissionalSaude profissional) {
        if (profissional != null) {
            this.id = profissional.getId();
            this.nome = profissional.getNome();
            this.registroProfissional = profissional.getRegistroProfissional();
            this.categoria = profissional.getCategoria();
            this.especialidade = profissional.getEspecialidade();
            this.rqe = profissional.getRqe();
            this.telefone = profissional.getTelefone();
            this.email = profissional.getEmail();
            this.modalidadesPermitidas = List.copyOf(profissional.getModalidadesPermitidas());
            this.habilitadoParaCirurgias = profissional.getCategoria().isRealizaCirurgias()
                    && profissional.possuiEspecialidade() && profissional.possuiRqe();
            this.habilitacaoPendente = profissional.getCategoria().isExigeRqe()
                    && (!profissional.possuiEspecialidade() || !profissional.possuiRqe());
        }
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

    public CategoriaProfissional getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaProfissional categoria) {
        this.categoria = categoria;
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

    public String getRqe() {
        return rqe;
    }

    public void setRqe(String rqe) {
        this.rqe = rqe;
    }

    public List<ModalidadeAtendimento> getModalidadesPermitidas() {
        return modalidadesPermitidas;
    }

    public Boolean getHabilitadoParaCirurgias() {
        return habilitadoParaCirurgias;
    }

    public Boolean getHabilitacaoPendente() {
        return habilitacaoPendente;
    }
}
