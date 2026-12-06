package com.hospital.excecoes;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Garante que as mensagens de validação dos DTOs seguem o padrão das mensagens de erro da API:
 * frase completa, terminada em ponto.
 */
class PadraoMensagensValidacaoTest {

    @Test
    @DisplayName("Toda mensagem de validação dos DTOs termina em ponto")
    void mensagensDeValidacaoTerminamEmPonto() throws Exception {
        List<String> foraDoPadrao = new ArrayList<>();
        int verificadas = 0;

        Resource[] classes = new PathMatchingResourcePatternResolver()
                .getResources("classpath*:com/hospital/dtos/*.class");
        for (Resource recurso : classes) {
            String nome = "com.hospital.dtos." + recurso.getFilename().replace(".class", "");
            for (Field campo : Class.forName(nome).getDeclaredFields()) {
                for (Annotation anotacao : campo.getAnnotations()) {
                    String mensagem = mensagemDe(anotacao);
                    if (mensagem == null || mensagem.startsWith("{")) {
                        continue;
                    }
                    verificadas++;
                    if (!mensagem.endsWith(".")) {
                        foraDoPadrao.add(nome + "." + campo.getName() + ": " + mensagem);
                    }
                }
            }
        }

        assertFalse(verificadas == 0, "Nenhuma mensagem de validação foi encontrada nos DTOs");
        assertTrue(foraDoPadrao.isEmpty(), "Mensagens fora do padrão: " + foraDoPadrao);
    }

    private String mensagemDe(Annotation anotacao) {
        try {
            Method message = anotacao.annotationType().getMethod("message");
            return message.getReturnType() == String.class ? (String) message.invoke(anotacao) : null;
        } catch (NoSuchMethodException e) {
            return null;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
