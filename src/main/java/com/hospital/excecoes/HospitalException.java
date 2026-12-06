package com.hospital.excecoes;

/**
 * Base de todas as exceções personalizadas do sistema. Cada subclasse informa o seu
 * {@link TipoErro}, e o {@link GlobalExceptionHandler} usa essa informação para montar a
 * resposta HTTP padronizada, sem precisar de um tratador para cada exceção.
 */
public abstract class HospitalException extends RuntimeException {

    protected HospitalException(String message) {
        super(message);
    }

    public abstract TipoErro getTipoErro();
}
