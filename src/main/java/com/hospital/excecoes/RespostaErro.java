package com.hospital.excecoes;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Corpo padrão (JSON) devolvido pela API em qualquer erro.
 *
 * @param timestamp momento do erro
 * @param status    código HTTP (ex.: 404)
 * @param error     título curto do erro (ex.: "Recurso não encontrado")
 * @param codigo    código estável do erro, igual a um {@link TipoErro} (ex.: "PROFISSIONAL_INCOMPATIVEL")
 * @param message   explicação para o cliente da API
 * @param path      rota que originou o erro
 * @param errors    detalhes por campo (somente em erros de validação)
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record RespostaErro(
        LocalDateTime timestamp,
        int status,
        String error,
        String codigo,
        String message,
        String path,
        Map<String, String> errors) {

    public static RespostaErro de(TipoErro tipo, String mensagem, String caminho, Map<String, String> erros) {
        return new RespostaErro(LocalDateTime.now(), tipo.getStatus().value(), tipo.getTitulo(),
                tipo.getCodigo(), mensagem, caminho, erros);
    }
}
