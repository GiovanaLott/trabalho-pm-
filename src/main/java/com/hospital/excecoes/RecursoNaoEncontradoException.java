package com.hospital.excecoes;

/** O recurso solicitado não existe (404). */
public class RecursoNaoEncontradoException extends HospitalException {

    public RecursoNaoEncontradoException(String message) {
        super(message);
    }

    /** Mensagem padronizada: "Paciente não encontrado com ID: 5." */
    public RecursoNaoEncontradoException(TipoRecurso recurso, Object id) {
        this(recurso, "ID", id);
    }

    /** Mensagem padronizada para buscas por outro campo: "Paciente não encontrado com CPF: 000.000.000-00." */
    public RecursoNaoEncontradoException(TipoRecurso recurso, String campo, Object valor) {
        super(recurso.mensagemNaoEncontrado(campo, valor));
    }

    @Override
    public TipoErro getTipoErro() {
        return TipoErro.RECURSO_NAO_ENCONTRADO;
    }
}
