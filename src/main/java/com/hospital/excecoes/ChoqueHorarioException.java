package com.hospital.excecoes;

public class ChoqueHorarioException extends RegraNegocioException {
    public ChoqueHorarioException(String message) {
        super(message);
    }

    @Override
    public TipoErro getTipoErro() {
        return TipoErro.CHOQUE_HORARIO;
    }
}
