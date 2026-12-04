package com.hospital.excecoes;

/**
 * Exceção lançada ao tentar internar um paciente em um quarto sem vagas disponíveis
 * ou que já atingiu sua capacidade máxima de leitos.
 */
public class QuartoSemVagasException extends QuartoLotadoException {

    public QuartoSemVagasException(String message) {
        super(message);
    }

    public QuartoSemVagasException(String numeroIdentificacao, Integer capacidadeMaxima) {
        super("O quarto " + numeroIdentificacao
                + " não possui vagas disponíveis (capacidade máxima: " + capacidadeMaxima + " leito(s)).");
    }
}
