package com.hospital.excecoes;

import org.springframework.http.HttpStatus;

/**
 * Catálogo dos erros que a API pode devolver. Cada tipo define o código HTTP, o título
 * exibido no campo {@code error} da resposta e o código estável usado no campo {@code codigo}
 * (o próprio nome da constante), que o front-end pode usar para identificar o erro sem
 * depender do texto da mensagem.
 */
public enum TipoErro {

    // Exceções de domínio
    RECURSO_NAO_ENCONTRADO(HttpStatus.NOT_FOUND, "Recurso não encontrado"),
    REGRA_NEGOCIO(HttpStatus.BAD_REQUEST, "Violação de regra de negócio"),
    PROFISSIONAL_INCOMPATIVEL(HttpStatus.UNPROCESSABLE_ENTITY, "Profissional incompatível"),
    CHOQUE_HORARIO(HttpStatus.CONFLICT, "Conflito de regra de negócio"),
    ATENDIMENTO_INDISPONIVEL(HttpStatus.CONFLICT, "Conflito de regra de negócio"),
    QUARTO_INDISPONIVEL(HttpStatus.CONFLICT, "Conflito de regra de negócio"),
    QUARTO_SEM_VAGAS(HttpStatus.CONFLICT, "Conflito de regra de negócio"),

    // Erros de requisição, persistência e infraestrutura
    DADOS_INVALIDOS(HttpStatus.BAD_REQUEST, "Erro de validação dos campos"),
    REQUISICAO_INVALIDA(HttpStatus.BAD_REQUEST, "Requisição inválida"),
    PARAMETRO_INVALIDO(HttpStatus.BAD_REQUEST, "Parâmetro inválido"),
    VIOLACAO_INTEGRIDADE(HttpStatus.CONFLICT, "Violação de integridade dos dados"),
    CONFLITO_CONCORRENCIA(HttpStatus.CONFLICT, "Conflito de concorrência"),
    ROTA_NAO_ENCONTRADA(HttpStatus.NOT_FOUND, "Recurso não encontrado"),
    METODO_NAO_PERMITIDO(HttpStatus.METHOD_NOT_ALLOWED, "Método não permitido"),
    MIDIA_NAO_SUPORTADA(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de mídia não suportado"),
    ERRO_INTERNO(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno no servidor");

    private final HttpStatus status;
    private final String titulo;

    TipoErro(HttpStatus status, String titulo) {
        this.status = status;
        this.titulo = titulo;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getTitulo() {
        return titulo;
    }

    /** Código estável do erro, enviado no campo {@code codigo} da resposta. */
    public String getCodigo() {
        return name();
    }
}
