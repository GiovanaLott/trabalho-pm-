package com.hospital.excecoes;

/** Violação de uma regra de negócio (400). Base das exceções de regra mais específicas. */
public class RegraNegocioException extends HospitalException {

    public RegraNegocioException(String message) {
        super(message);
    }

    @Override
    public TipoErro getTipoErro() {
        return TipoErro.REGRA_NEGOCIO;
    }
}
