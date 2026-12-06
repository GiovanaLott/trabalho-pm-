package com.hospital.excecoes;

public class AtendimentoIndisponivelException extends RegraNegocioException {
    public AtendimentoIndisponivelException(String message) {
        super(message);
    }

    @Override
    public TipoErro getTipoErro() {
        return TipoErro.ATENDIMENTO_INDISPONIVEL;
    }
}
