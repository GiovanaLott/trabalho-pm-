package com.hospital.excecoes;

/** O recurso solicitado não existe (404). */
public class RecursoNaoEncontradoException extends HospitalException {

    public RecursoNaoEncontradoException(String message) {
        super(message);
    }

    @Override
    public TipoErro getTipoErro() {
        return TipoErro.RECURSO_NAO_ENCONTRADO;
    }
}
