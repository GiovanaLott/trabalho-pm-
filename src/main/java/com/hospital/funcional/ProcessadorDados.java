package com.hospital.funcional;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Operações genéricas de filtragem, ordenação, contagem e agrupamento baseadas nas
 * interfaces funcionais da biblioteca padrão ({@link Predicate}, {@link Comparator} e
 * {@link Function}).
 *
 * <p>Permite parametrizar comportamentos sob demanda, evitando métodos duplicados para
 * cada combinação de critério de consulta ou indicador gerencial.
 */
public final class ProcessadorDados {

    private ProcessadorDados() {
    }

    /** Filtra uma coleção utilizando o {@link Predicate} informado (ou mantém tudo se nulo). */
    public static <T> List<T> filtrar(Collection<T> itens, Predicate<T> criterio) {
        return filtrarEOrdenar(itens, criterio, null);
    }

    /** Filtra e ordena uma coleção utilizando {@link Predicate} e {@link Comparator}. */
    public static <T> List<T> filtrarEOrdenar(Collection<T> itens,
                                              Predicate<T> criterio,
                                              Comparator<T> ordenacao) {
        if (itens == null || itens.isEmpty()) {
            return Collections.emptyList();
        }
        Predicate<T> filtroEfetivo = criterio != null ? criterio : item -> true;
        Stream<T> stream = itens.stream()
                .filter(Objects::nonNull)
                .filter(filtroEfetivo);
        if (ordenacao != null) {
            stream = stream.sorted(ordenacao);
        }
        return stream.toList();
    }

    /** Conta quantos elementos atendem ao {@link Predicate} informado. */
    public static <T> long contar(Collection<T> itens, Predicate<T> criterio) {
        if (itens == null || itens.isEmpty()) {
            return 0L;
        }
        Predicate<T> filtroEfetivo = criterio != null ? criterio : item -> true;
        return itens.stream()
                .filter(Objects::nonNull)
                .filter(filtroEfetivo)
                .count();
    }

    /**
     * Filtra os elementos pelo {@link Predicate} e agrupa a contagem pela chave extraída
     * via {@link Function}, preservando a ordem de inserção.
     */
    public static <T, K> Map<K, Long> agruparEContar(Collection<T> itens,
                                                     Predicate<T> criterio,
                                                     Function<T, K> classificador) {
        Objects.requireNonNull(classificador, "O classificador de agrupamento é obrigatório.");
        if (itens == null || itens.isEmpty()) {
            return Collections.emptyMap();
        }
        Predicate<T> filtroEfetivo = criterio != null ? criterio : item -> true;
        return itens.stream()
                .filter(Objects::nonNull)
                .filter(filtroEfetivo)
                .collect(Collectors.groupingBy(
                        classificador,
                        LinkedHashMap::new,
                        Collectors.counting()));
    }

    /** Agrupa e conta todos os elementos não nulos pela chave extraída via {@link Function}. */
    public static <T, K> Map<K, Long> agruparEContar(Collection<T> itens,
                                                     Function<T, K> classificador) {
        return agruparEContar(itens, null, classificador);
    }

    /**
     * Combina múltiplos {@link Predicate}s com operação lógica E ({@code and}),
     * ignorando critérios nulos para facilitar filtros opcionais.
     */
    @SafeVarargs
    public static <T> Predicate<T> combinar(Predicate<T>... criterios) {
        Predicate<T> composto = item -> true;
        if (criterios == null) {
            return composto;
        }
        for (Predicate<T> criterio : criterios) {
            if (criterio != null) {
                composto = composto.and(criterio);
            }
        }
        return composto;
    }
}
