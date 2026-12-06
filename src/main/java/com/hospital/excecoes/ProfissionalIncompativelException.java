package com.hospital.excecoes;

/**
 * O profissional informado não pode realizar o atendimento solicitado: a sua categoria não é
 * compatível com a modalidade (ex.: clínico geral em consulta especializada) ou ele não possui a
 * habilitação exigida (especialidade compatível e RQE para consultas especializadas e cirurgias).
 * Responde 422 (Unprocessable Entity): a requisição é válida, mas o profissional não serve para ela.
 */
public class ProfissionalIncompativelException extends RegraNegocioException {

    public ProfissionalIncompativelException(String message) {
        super(message);
    }

    @Override
    public TipoErro getTipoErro() {
        return TipoErro.PROFISSIONAL_INCOMPATIVEL;
    }
}
