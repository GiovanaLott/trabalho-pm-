package com.hospital.servicos;

import com.hospital.dtos.AtendimentoResumoDTO;
import com.hospital.dtos.ConsultaDTO;
import com.hospital.dtos.ConsultasPorPeriodoDTO;
import com.hospital.dtos.IndicadorModalidadeDTO;
import com.hospital.dtos.IndicadorProfissionalDTO;
import com.hospital.dtos.IndicadorQuartosDTO;
import com.hospital.dtos.PainelIndicadoresDTO;
import com.hospital.dtos.QuartoDTO;
import com.hospital.entidades.Atendimento;
import com.hospital.entidades.Consulta;
import com.hospital.entidades.ModalidadeAtendimento;
import com.hospital.entidades.ProcedimentoCirurgico;
import com.hospital.entidades.ProfissionalSaude;
import com.hospital.entidades.Quarto;
import com.hospital.entidades.SituacaoConsulta;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.funcional.FiltrosAtendimento;
import com.hospital.funcional.FiltrosQuarto;
import com.hospital.funcional.OrdenadoresAtendimento;
import com.hospital.funcional.ProcessadorDados;
import com.hospital.repositorios.ConsultaRepository;
import com.hospital.repositorios.ProcedimentoCirurgicoRepository;
import com.hospital.repositorios.ProfissionalSaudeRepository;
import com.hospital.repositorios.QuartoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Serviço de consultas avançadas, filtros flexíveis, ordenação de emergências por prioridade
 * e indicadores gerenciais do hospital.
 *
 * <p>Todas as operações de filtragem, ordenação, contagem e agrupamento utilizam interfaces
 * funcionais ({@link Predicate}, {@link Comparator} e {@link Function}) via {@link ProcessadorDados},
 * permitindo combinar critérios sem duplicação de métodos.
 */
@Service
@Transactional(readOnly = true)
public class IndicadoresService {

    private final ConsultaRepository consultaRepository;
    private final ProcedimentoCirurgicoRepository procedimentoRepository;
    private final QuartoRepository quartoRepository;
    private final ProfissionalSaudeRepository profissionalRepository;

    public IndicadoresService(ConsultaRepository consultaRepository,
                              ProcedimentoCirurgicoRepository procedimentoRepository,
                              QuartoRepository quartoRepository,
                              ProfissionalSaudeRepository profissionalRepository) {
        this.consultaRepository = consultaRepository;
        this.procedimentoRepository = procedimentoRepository;
        this.quartoRepository = quartoRepository;
        this.profissionalRepository = profissionalRepository;
    }

    // ------------------------------------------------------------------
    // Consultas e filtros unificados de atendimentos (Predicate + Comparator)
    // ------------------------------------------------------------------

    /**
     * Consulta todos os atendimentos (consultas e procedimentos cirúrgicos) aplicando
     * critério funcional ({@link Predicate}) e ordenação ({@link Comparator}).
     */
    public List<AtendimentoResumoDTO> consultarAtendimentos(Predicate<Atendimento> criterio,
                                                            Comparator<Atendimento> ordenacao) {
        Comparator<Atendimento> ordemEfetiva = ordenacao != null
                ? ordenacao
                : OrdenadoresAtendimento.atendimentoPorInicioDesc();

        return ProcessadorDados.filtrarEOrdenar(carregarTodosAtendimentos(), criterio, ordemEfetiva)
                .stream()
                .map(AtendimentoResumoDTO::de)
                .toList();
    }

    /** Consulta atendimentos de determinado paciente. */
    public List<AtendimentoResumoDTO> buscarAtendimentosPorPaciente(Long pacienteId) {
        if (pacienteId == null) {
            throw new RegraNegocioException("O identificador do paciente é obrigatório para consulta.");
        }
        return consultarAtendimentos(
                FiltrosAtendimento.porPaciente(pacienteId),
                OrdenadoresAtendimento.atendimentoPorInicioDesc());
    }

    /** Filtra atendimentos por profissional responsável. */
    public List<AtendimentoResumoDTO> filtrarAtendimentosPorProfissional(Long profissionalId) {
        if (profissionalId == null) {
            throw new RegraNegocioException("O identificador do profissional é obrigatório para filtragem.");
        }
        return consultarAtendimentos(
                FiltrosAtendimento.porProfissional(profissionalId),
                OrdenadoresAtendimento.atendimentoPorInicioDesc());
    }

    /** Filtra atendimentos por situação (aceita situações de consulta e de cirurgia). */
    public List<AtendimentoResumoDTO> filtrarAtendimentosPorSituacao(String situacao) {
        if (situacao == null || situacao.isBlank()) {
            throw new RegraNegocioException("A situação é obrigatória para filtragem de atendimentos.");
        }
        return consultarAtendimentos(
                FiltrosAtendimento.porSituacao(situacao),
                OrdenadoresAtendimento.atendimentoPorInicioDesc());
    }

    /** Filtra atendimentos combinando múltiplos critérios opcionais via composição de {@link Predicate}. */
    public List<AtendimentoResumoDTO> filtrarAtendimentos(Long pacienteId,
                                                          Long profissionalId,
                                                          String situacao,
                                                          String modalidade,
                                                          LocalDateTime inicio,
                                                          LocalDateTime fim) {
        validarPeriodoOpcional(inicio, fim);
        Predicate<Atendimento> criterio = ProcessadorDados.combinar(
                FiltrosAtendimento.porPaciente(pacienteId),
                FiltrosAtendimento.porProfissional(profissionalId),
                FiltrosAtendimento.porSituacao(situacao),
                FiltrosAtendimento.porModalidade(modalidade),
                (inicio != null || fim != null) ? FiltrosAtendimento.noPeriodo(inicio, fim) : null
        );
        return consultarAtendimentos(criterio, OrdenadoresAtendimento.atendimentoPorInicioDesc());
    }

    /** Ordena os atendimentos de emergência conforme sua classificação de prioridade. */
    public List<ConsultaDTO> listarEmergenciasOrdenadasPorPrioridade(boolean apenasAguardando) {
        Predicate<Consulta> filtro = apenasAguardando
                ? FiltrosAtendimento.emergenciaAguardandoAvaliacao()
                : FiltrosAtendimento.apenasEmergencias();

        return ProcessadorDados.filtrarEOrdenar(
                        consultaRepository.findAll(),
                        filtro,
                        OrdenadoresAtendimento.consultaPorPrioridadeEmergencia())
                .stream()
                .map(ConsultaDTO::new)
                .toList();
    }

    /** Consulta quartos disponíveis para internação com critério adicional opcional e ordenação funcional. */
    public List<QuartoDTO> consultarQuartosDisponiveis(Predicate<Quarto> criterioAdicional,
                                                       Comparator<Quarto> ordenacao) {
        Predicate<Quarto> filtro = ProcessadorDados.combinar(
                FiltrosQuarto.disponiveisParaInternacao(),
                criterioAdicional);
        Comparator<Quarto> ordem = ordenacao != null ? ordenacao : FiltrosQuarto.porMaisVagasDisponiveis();

        return ProcessadorDados.filtrarEOrdenar(quartoRepository.findAll(), filtro, ordem)
                .stream()
                .map(QuartoDTO::new)
                .toList();
    }

    // ------------------------------------------------------------------
    // Indicadores gerenciais (Predicate + Function + Comparator)
    // ------------------------------------------------------------------

    /**
     * Indicador 1: Quantidade de consultas em determinado período (opcionalmente filtrando apenas concluídas).
     */
    public ConsultasPorPeriodoDTO consultarQuantidadeConsultasPorPeriodo(LocalDateTime inicio,
                                                                         LocalDateTime fim,
                                                                         boolean apenasConcluidas) {
        if (inicio == null || fim == null) {
            throw new RegraNegocioException("As datas de início e fim do período são obrigatórias.");
        }
        if (fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data final do período não pode ser anterior à data inicial.");
        }

        Predicate<Consulta> criterio = ProcessadorDados.combinar(
                FiltrosAtendimento.consultaNoPeriodo(inicio, fim),
                apenasConcluidas ? FiltrosAtendimento.consultaConcluida() : null);

        List<Consulta> consultas = consultaRepository.findAll();
        long total = ProcessadorDados.contar(consultas, criterio);
        Map<SituacaoConsulta, Long> contagemPorSituacao = ProcessadorDados.agruparEContar(
                consultas,
                criterio,
                Consulta::getSituacao);

        Map<SituacaoConsulta, Long> detalhamento = new LinkedHashMap<>();
        for (SituacaoConsulta situacao : SituacaoConsulta.values()) {
            detalhamento.put(situacao, contagemPorSituacao.getOrDefault(situacao, 0L));
        }

        return new ConsultasPorPeriodoDTO(inicio, fim, apenasConcluidas, total, detalhamento);
    }

    /**
     * Indicador 2: Quantidade de atendimentos por modalidade (ROTINA, ESPECIALIZADA, EMERGENCIA e CIRURGIA).
     */
    public List<IndicadorModalidadeDTO> consultarAtendimentosPorModalidade(Predicate<Atendimento> filtroOpcional) {
        List<Atendimento> atendimentos = carregarTodosAtendimentos();
        Map<String, Long> contagem = ProcessadorDados.agruparEContar(
                atendimentos,
                filtroOpcional,
                FiltrosAtendimento::extrairModalidade);

        List<IndicadorModalidadeDTO> resultado = new ArrayList<>();
        for (ModalidadeAtendimento modalidade : ModalidadeAtendimento.values()) {
            resultado.add(new IndicadorModalidadeDTO(
                    modalidade.name(),
                    modalidade.getDescricao(),
                    contagem.getOrDefault(modalidade.name(), 0L)));
        }
        resultado.add(new IndicadorModalidadeDTO(
                "CIRURGIA",
                "Procedimento cirúrgico",
                contagem.getOrDefault("CIRURGIA", 0L)));

        return resultado;
    }

    /**
     * Indicador 3: Quantidade de quartos disponíveis e ocupados (além de em manutenção e totais de leitos).
     */
    public IndicadorQuartosDTO consultarIndicadorQuartos() {
        List<Quarto> quartos = quartoRepository.findAll();

        long disponiveis = ProcessadorDados.contar(quartos, FiltrosQuarto.disponiveisParaInternacao());
        long ocupados = ProcessadorDados.contar(quartos, FiltrosQuarto.ocupados());
        long emManutencao = ProcessadorDados.contar(quartos, FiltrosQuarto.emManutencao());
        long comPacientes = ProcessadorDados.contar(quartos, FiltrosQuarto.comPacientesInternados());

        int totalLeitos = quartos.stream().mapToInt(Quarto::getCapacidadeMaxima).sum();
        int leitosOcupados = quartos.stream().mapToInt(Quarto::getOcupacaoAtual).sum();
        int leitosDisponiveis = quartos.stream().mapToInt(Quarto::getLeitosDisponiveis).sum();
        double taxa = totalLeitos == 0 ? 0.0 : Math.round(leitosOcupados * 1000.0 / totalLeitos) / 10.0;

        return new IndicadorQuartosDTO(
                quartos.size(),
                disponiveis,
                ocupados,
                emManutencao,
                comPacientes,
                totalLeitos,
                leitosOcupados,
                leitosDisponiveis,
                taxa);
    }

    /**
     * Indicador 4: Quantidade de atendimentos por profissional de saúde, ordenado do maior
     * volume de atendimentos para o menor.
     */
    public List<IndicadorProfissionalDTO> consultarAtendimentosPorProfissional(Predicate<Atendimento> filtroOpcional) {
        List<Atendimento> atendimentos = carregarTodosAtendimentos();

        Function<Atendimento, Long> porProfissionalId = a -> a.getProfissional().getId();
        Predicate<Atendimento> comProfissional = ProcessadorDados.combinar(
                a -> a.getProfissional() != null && a.getProfissional().getId() != null,
                filtroOpcional);

        Map<Long, Long> totalPorProfissional = ProcessadorDados.agruparEContar(
                atendimentos, comProfissional, porProfissionalId);
        Map<Long, Long> consultasPorProfissional = ProcessadorDados.agruparEContar(
                atendimentos,
                ProcessadorDados.combinar(comProfissional, a -> a instanceof Consulta),
                porProfissionalId);
        Map<Long, Long> cirurgiasPorProfissional = ProcessadorDados.agruparEContar(
                atendimentos,
                ProcessadorDados.combinar(comProfissional, a -> a instanceof ProcedimentoCirurgico),
                porProfissionalId);

        Map<Long, ProfissionalSaude> catalogoProfissionais = new LinkedHashMap<>();
        for (ProfissionalSaude profissional : profissionalRepository.findAll()) {
            if (profissional.getId() != null) {
                catalogoProfissionais.put(profissional.getId(), profissional);
            }
        }
        for (Atendimento atendimento : atendimentos) {
            ProfissionalSaude prof = atendimento.getProfissional();
            if (prof != null && prof.getId() != null) {
                catalogoProfissionais.putIfAbsent(prof.getId(), prof);
            }
        }

        Comparator<IndicadorProfissionalDTO> ordenacao = Comparator
                .comparingLong(IndicadorProfissionalDTO::totalAtendimentos).reversed()
                .thenComparing(IndicadorProfissionalDTO::nomeProfissional,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

        return catalogoProfissionais.values().stream()
                .map(prof -> new IndicadorProfissionalDTO(
                        prof.getId(),
                        prof.getNome(),
                        prof.getCategoria(),
                        prof.getEspecialidade(),
                        totalPorProfissional.getOrDefault(prof.getId(), 0L),
                        consultasPorProfissional.getOrDefault(prof.getId(), 0L),
                        cirurgiasPorProfissional.getOrDefault(prof.getId(), 0L)))
                .sorted(ordenacao)
                .toList();
    }

    /**
     * Gera o painel consolidado de indicadores gerenciais. Caso {@code inicio} ou {@code fim}
     * não sejam informados, utiliza por padrão os últimos 30 dias até os próximos 30 dias.
     */
    public PainelIndicadoresDTO gerarPainelIndicadores(LocalDateTime inicio,
                                                       LocalDateTime fim,
                                                       boolean apenasConcluidas) {
        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime inicioEfetivo = inicio != null ? inicio : agora.minusDays(30).withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime fimEfetivo = fim != null ? fim : agora.plusDays(30).withHour(23).withMinute(59).withSecond(59).withNano(0);

        return new PainelIndicadoresDTO(
                consultarQuantidadeConsultasPorPeriodo(inicioEfetivo, fimEfetivo, apenasConcluidas),
                consultarAtendimentosPorModalidade(null),
                consultarIndicadorQuartos(),
                consultarAtendimentosPorProfissional(null));
    }

    private List<Atendimento> carregarTodosAtendimentos() {
        List<Atendimento> todos = new ArrayList<>();
        todos.addAll(consultaRepository.findAll());
        todos.addAll(procedimentoRepository.findAll());
        return todos;
    }

    private void validarPeriodoOpcional(LocalDateTime inicio, LocalDateTime fim) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data final do período não pode ser anterior à data inicial.");
        }
    }
}
