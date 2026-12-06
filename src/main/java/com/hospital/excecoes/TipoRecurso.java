package com.hospital.excecoes;

/**
 * Recursos da API que podem não ser encontrados. Guarda o nome e o gênero gramatical de cada
 * um para que as mensagens de "não encontrado" sigam sempre o mesmo padrão
 * (ex.: "Paciente não encontrado com ID: 5.", "Internação não encontrada com ID: 3.").
 */
public enum TipoRecurso {
    PACIENTE("Paciente", false),
    PROFISSIONAL("Profissional de saúde", false),
    CIRURGIAO("Cirurgião", false),
    QUARTO("Quarto", false),
    CONSULTA("Consulta", true),
    INTERNACAO("Internação", true),
    PROCEDIMENTO("Procedimento cirúrgico", false);

    private final String nome;
    private final boolean feminino;

    TipoRecurso(String nome, boolean feminino) {
        this.nome = nome;
        this.feminino = feminino;
    }

    public String getNome() {
        return nome;
    }

    /** Ex.: "Paciente não encontrado com ID: 5." */
    public String mensagemNaoEncontrado(String campo, Object valor) {
        return nome + (feminino ? " não encontrada" : " não encontrado") + " com " + campo + ": " + valor + ".";
    }
}
