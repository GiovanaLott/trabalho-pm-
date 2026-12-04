package com.hospital.repositorios;

import com.hospital.entidades.Internacao;
import com.hospital.entidades.StatusInternacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface InternacaoRepository extends JpaRepository<Internacao, Long> {

    List<Internacao> findByPacienteId(Long pacienteId);

    List<Internacao> findByPacienteIdOrderByDataEntradaDesc(Long pacienteId);

    List<Internacao> findByQuartoIdOrderByDataEntradaDesc(Long quartoId);

    List<Internacao> findByQuartoIdAndStatus(Long quartoId, StatusInternacao status);

    long countByQuartoIdAndStatus(Long quartoId, StatusInternacao status);

    boolean existsByPacienteIdAndStatus(Long pacienteId, StatusInternacao status);

    List<Internacao> findByStatus(StatusInternacao status);

    List<Internacao> findByDataEntradaBetweenOrderByDataEntradaDesc(LocalDateTime inicio, LocalDateTime fim);

    boolean existsByPacienteId(Long pacienteId);

    boolean existsByQuartoId(Long quartoId);

    boolean existsByProfissionalId(Long profissionalId);
}
