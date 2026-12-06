package com.hospital.excecoes;

public class AtendimentoIndisponivelException extends RegraNegocioException {
    public AtendimentoIndisponivelException(String message) {
        super(message);
    }
}
