package com.hospital.funcional;

import com.hospital.entidades.Quarto;
import com.hospital.entidades.StatusQuarto;
import com.hospital.entidades.TipoQuarto;

import java.util.Comparator;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Fábrica de critérios ({@link Predicate}) e ordenações ({@link Comparator}) para quartos hospitalares.
 */
public final class FiltrosQuarto {

    private FiltrosQuarto() {
    }

    public static Predicate<Quarto> disponiveisParaInternacao() {
        return Quarto::temVagaDisponivel;
    }

    public static Predicate<Quarto> ocupados() {
        return q -> q.getSituacao() == StatusQuarto.OCUPADO;
    }

    public static Predicate<Quarto> emManutencao() {
        return q -> q.getSituacao() == StatusQuarto.EM_MANUTENCAO;
    }

    public static Predicate<Quarto> comPacientesInternados() {
        return q -> q.getOcupacaoAtual() != null && q.getOcupacaoAtual() > 0;
    }

    public static Predicate<Quarto> porTipo(TipoQuarto tipo) {
        if (tipo == null) {
            return q -> true;
        }
        return q -> q.getTipo() == tipo;
    }

    public static Predicate<Quarto> porAndar(Integer andar) {
        if (andar == null) {
            return q -> true;
        }
        return q -> Objects.equals(q.getAndar(), andar);
    }

    public static Predicate<Quarto> porSituacao(StatusQuarto situacao) {
        if (situacao == null) {
            return q -> true;
        }
        return q -> q.getSituacao() == situacao;
    }

    public static Comparator<Quarto> porAndarENumero() {
        return Comparator
                .comparing(Quarto::getAndar, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Quarto::getNumeroIdentificacao, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    public static Comparator<Quarto> porMaisVagasDisponiveis() {
        return Comparator
                .comparingInt(Quarto::getLeitosDisponiveis).reversed()
                .thenComparing(porAndarENumero());
    }
}
