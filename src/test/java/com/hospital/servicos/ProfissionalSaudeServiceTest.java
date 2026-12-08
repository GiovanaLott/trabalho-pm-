package com.hospital.servicos;

import com.hospital.dtos.ProfissionalSaudeDTO;
import com.hospital.entidades.CategoriaProfissional;
import com.hospital.entidades.Cirurgiao;
import com.hospital.entidades.ClinicoGeral;
import com.hospital.entidades.ConsultaEspecializada;
import com.hospital.entidades.Especialista;
import com.hospital.entidades.ModalidadeAtendimento;
import com.hospital.entidades.Paciente;
import com.hospital.entidades.ProfissionalSaude;
import com.hospital.entidades.SituacaoConsulta;
import com.hospital.excecoes.ProfissionalIncompativelException;
import com.hospital.excecoes.RecursoNaoEncontradoException;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.repositorios.ConsultaRepository;
import com.hospital.repositorios.InternacaoRepository;
import com.hospital.repositorios.ProcedimentoCirurgicoRepository;
import com.hospital.repositorios.ProfissionalSaudeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProfissionalSaudeServiceTest {

    @Mock
    private ProfissionalSaudeRepository profissionalRepository;

    @Mock
    private ConsultaRepository consultaRepository;

    @Mock
    private InternacaoRepository internacaoRepository;

    @Mock
    private ProcedimentoCirurgicoRepository procedimentoRepository;

    @InjectMocks
    private ProfissionalSaudeService profissionalService;

    private ProfissionalSaude profissional;
    private ProfissionalSaudeDTO profissionalDTO;

    @BeforeEach
    void setUp() {
        profissional = new Especialista(1L, "Dra. Maria Santos", "CRM12345", "Cardiologia", "12345", "31988887777", "maria@hospital.com");
        profissionalDTO = new ProfissionalSaudeDTO(profissional);
    }

    @Test
    void listarAptos_DeveExigirModalidade() {
        assertThrows(RegraNegocioException.class, () -> profissionalService.listarAptos(null, null));
        verifyNoInteractions(profissionalRepository);
    }

    @Test
    void cadastrar_DeveExigirDados() {
        assertThrows(RegraNegocioException.class, () -> profissionalService.cadastrar(null));
        verifyNoInteractions(profissionalRepository, consultaRepository, internacaoRepository, procedimentoRepository);
    }

    @Test
    void cadastrar_ComSucesso() {
        when(profissionalRepository.existsByRegistroProfissional(profissionalDTO.getRegistroProfissional())).thenReturn(false);
        when(profissionalRepository.save(any(ProfissionalSaude.class))).thenReturn(profissional);

        ProfissionalSaudeDTO resultado = profissionalService.cadastrar(profissionalDTO);

        assertNotNull(resultado);
        assertEquals(profissional.getNome(), resultado.getNome());
        assertEquals(profissional.getRegistroProfissional(), resultado.getRegistroProfissional());
        verify(profissionalRepository, times(1)).save(any(ProfissionalSaude.class));
    }

    @Test
    void cadastrar_DeveCriarACategoriaInformada() {
        ProfissionalSaudeDTO dto = new ProfissionalSaudeDTO();
        dto.setNome("Dr. Roberto");
        dto.setRegistroProfissional("CRM-CIR-1");
        dto.setCategoria(CategoriaProfissional.CIRURGIAO);
        dto.setEspecialidade("Cirurgia Geral");
        dto.setRqe("54321");

        when(profissionalRepository.existsByRegistroProfissional("CRM-CIR-1")).thenReturn(false);
        when(profissionalRepository.save(any(ProfissionalSaude.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        ProfissionalSaudeDTO resultado = profissionalService.cadastrar(dto);

        assertEquals(CategoriaProfissional.CIRURGIAO, resultado.getCategoria());
        verify(profissionalRepository).save(isA(Cirurgiao.class));
    }

    @Test
    void cadastrar_DeveExigirEspecialidadeSomenteParaEspecialista() {
        ProfissionalSaudeDTO dto = new ProfissionalSaudeDTO();
        dto.setNome("Dra. Ana");
        dto.setRegistroProfissional("CRM-ESP-1");
        dto.setCategoria(CategoriaProfissional.ESPECIALISTA);

        when(profissionalRepository.existsByRegistroProfissional("CRM-ESP-1")).thenReturn(false);

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> profissionalService.cadastrar(dto));

        assertTrue(erro.getMessage().contains("especialidade"));
        verify(profissionalRepository, never()).save(any());
    }

    @Test
    void cadastrar_DeveLancarExcecao_QuandoRegistroJaExiste() {
        when(profissionalRepository.existsByRegistroProfissional(profissionalDTO.getRegistroProfissional())).thenReturn(true);

        assertThrows(RegraNegocioException.class, () -> profissionalService.cadastrar(profissionalDTO));
        verify(profissionalRepository, never()).save(any(ProfissionalSaude.class));
    }

    @Test
    void listarTodos_ComSucesso() {
        when(profissionalRepository.findAll()).thenReturn(List.of(profissional));

        List<ProfissionalSaudeDTO> resultado = profissionalService.listarTodos();

        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(profissional.getNome(), resultado.get(0).getNome());
        verify(profissionalRepository, times(1)).findAll();
    }

    @Test
    void buscarPorId_ComSucesso() {
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));

        ProfissionalSaudeDTO resultado = profissionalService.buscarPorId(1L);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals(profissional.getNome(), resultado.getNome());
    }

    @Test
    void buscarPorId_DeveLancarExcecao_QuandoNaoEncontrado() {
        when(profissionalRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> profissionalService.buscarPorId(99L));
    }

    private ProfissionalSaudeDTO dto(CategoriaProfissional categoria, String especialidade, String rqe) {
        ProfissionalSaudeDTO dto = new ProfissionalSaudeDTO();
        dto.setNome("Dr. Teste");
        dto.setRegistroProfissional("CRM-T-1");
        dto.setCategoria(categoria);
        dto.setEspecialidade(especialidade);
        dto.setRqe(rqe);
        return dto;
    }

    @Test
    void cadastrar_DeveExigirRqeDeEspecialistasECirurgioes() {
        when(profissionalRepository.existsByRegistroProfissional("CRM-T-1")).thenReturn(false);

        RegraNegocioException especialista = assertThrows(RegraNegocioException.class,
                () -> profissionalService.cadastrar(dto(CategoriaProfissional.ESPECIALISTA, "Cardiologia", null)));
        RegraNegocioException cirurgiao = assertThrows(RegraNegocioException.class,
                () -> profissionalService.cadastrar(dto(CategoriaProfissional.CIRURGIAO, "Ortopedia", " ")));

        assertTrue(especialista.getMessage().contains("RQE"));
        assertTrue(cirurgiao.getMessage().contains("RQE"));
        verify(profissionalRepository, never()).save(any());
    }

    @Test
    void cadastrar_DeveExigirEspecialidadeCirurgicaDoCirurgiao() {
        when(profissionalRepository.existsByRegistroProfissional("CRM-T-1")).thenReturn(false);

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> profissionalService.cadastrar(dto(CategoriaProfissional.CIRURGIAO, null, "123")));

        assertTrue(erro.getMessage().contains("especialidade cirúrgica"));
    }

    @Test
    void cadastrar_ClinicoGeralNaoPrecisaDeRqe() {
        when(profissionalRepository.existsByRegistroProfissional("CRM-T-1")).thenReturn(false);
        when(profissionalRepository.save(any(ProfissionalSaude.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfissionalSaudeDTO resultado = profissionalService.cadastrar(dto(CategoriaProfissional.CLINICO_GERAL, null, null));

        assertEquals(CategoriaProfissional.CLINICO_GERAL, resultado.getCategoria());
        assertNull(resultado.getRqe());
        assertFalse(resultado.getHabilitadoParaCirurgias());
        assertEquals(List.of(ModalidadeAtendimento.ROTINA, ModalidadeAtendimento.EMERGENCIA),
                resultado.getModalidadesPermitidas());
    }

    @Test
    void cadastrar_CirurgiaoHabilitadoExpoeAHabilitacao() {
        when(profissionalRepository.existsByRegistroProfissional("CRM-T-1")).thenReturn(false);
        when(profissionalRepository.save(any(ProfissionalSaude.class))).thenAnswer(inv -> inv.getArgument(0));

        ProfissionalSaudeDTO resultado = profissionalService.cadastrar(dto(CategoriaProfissional.CIRURGIAO, "Ortopedia", " 987 "));

        assertEquals("987", resultado.getRqe());
        assertTrue(resultado.getHabilitadoParaCirurgias());
    }

    @Test
    void atualizar_DeveManterAExigenciaDeRqe() {
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(profissionalRepository.existsByRegistroProfissionalAndIdNot("CRM-T-1", 1L)).thenReturn(false);

        assertThrows(RegraNegocioException.class, () -> profissionalService.atualizar(1L,
                dto(CategoriaProfissional.ESPECIALISTA, "Cardiologia", null)));
        verify(profissionalRepository, never()).save(any());
    }

    @Test
    void listarAptos_DeveFiltrarPelaMatrizDeCompatibilidade() {
        ProfissionalSaude clinico = new ClinicoGeral(10L, "Dra. Ana", "CRM-10", null, null);
        ProfissionalSaude ortopedista = new Especialista(11L, "Dr. Caio", "CRM-11", "Ortopedia", "111", null, null);
        ProfissionalSaude semRqe = new Especialista(12L, "Dr. Davi", "CRM-12", "Cardiologia", null, null);
        ProfissionalSaude cirurgiao = new Cirurgiao(13L, "Dra. Bia", "CRM-13", "Cirurgia Geral", "222", null, null);
        when(profissionalRepository.findAll()).thenReturn(List.of(clinico, profissional, ortopedista, semRqe, cirurgiao));

        assertEquals(5, profissionalService.listarAptos(ModalidadeAtendimento.ROTINA, null).size());
        assertEquals(List.of("Dra. Maria Santos"), profissionalService
                .listarAptos(ModalidadeAtendimento.ESPECIALIZADA, "cardiologia").stream()
                .map(ProfissionalSaudeDTO::getNome).toList());
        assertEquals(List.of("Dr. Caio", "Dra. Maria Santos"), profissionalService
                .listarAptos(ModalidadeAtendimento.ESPECIALIZADA, null).stream()
                .map(ProfissionalSaudeDTO::getNome).toList());
        assertEquals(List.of("Dra. Bia"), profissionalService.listarHabilitadosParaCirurgia().stream()
                .map(ProfissionalSaudeDTO::getNome).toList());
    }

    @Test
    void listarAptos_DeveExigirAModalidade() {
        assertThrows(RegraNegocioException.class, () -> profissionalService.listarAptos(null, null));
    }

    private ConsultaEspecializada consultaDeCardiologia(SituacaoConsulta situacao) {
        Paciente paciente = new Paciente(7L, "Rui", "529.982.247-25", LocalDate.of(1980, 1, 1), null, null, null);
        return new ConsultaEspecializada(30L, paciente, profissional, LocalDateTime.now().plusDays(5),
                "Avaliação", null, situacao, "Cardiologia");
    }

    @Test
    void atualizar_NaoDeveTrocarEspecialidadeComConsultasEspecializadasPendentes() {
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(profissionalRepository.existsByRegistroProfissionalAndIdNot("CRM-T-1", 1L)).thenReturn(false);
        when(consultaRepository.findByProfissionalId(1L))
                .thenReturn(List.of(consultaDeCardiologia(SituacaoConsulta.CONFIRMADA)));

        ProfissionalIncompativelException erro = assertThrows(ProfissionalIncompativelException.class,
                () -> profissionalService.atualizar(1L, dto(CategoriaProfissional.ESPECIALISTA, "Ortopedia", "12345")));

        assertTrue(erro.getMessage().contains("1 consulta(s) especializada(s) pendente(s)"));
        verify(profissionalRepository, never()).save(any());
    }

    @Test
    void atualizar_PermiteTrocarEspecialidadeQuandoConsultasJaForamEncerradas() {
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(profissionalRepository.existsByRegistroProfissionalAndIdNot("CRM-T-1", 1L)).thenReturn(false);
        when(consultaRepository.findByProfissionalId(1L)).thenReturn(List.of(
                consultaDeCardiologia(SituacaoConsulta.CONCLUIDA), consultaDeCardiologia(SituacaoConsulta.CANCELADA)));
        when(profissionalRepository.save(profissional)).thenReturn(profissional);

        ProfissionalSaudeDTO resultado = profissionalService.atualizar(1L,
                dto(CategoriaProfissional.ESPECIALISTA, "Ortopedia", "12345"));

        assertEquals("Ortopedia", resultado.getEspecialidade());
    }

    @Test
    void atualizar_MesmaEspecialidadeComOutraGrafiaNaoAfetaConsultasPendentes() {
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(profissionalRepository.existsByRegistroProfissionalAndIdNot("CRM-T-1", 1L)).thenReturn(false);
        lenient().when(consultaRepository.findByProfissionalId(1L))
                .thenReturn(List.of(consultaDeCardiologia(SituacaoConsulta.AGENDADA)));
        when(profissionalRepository.save(profissional)).thenReturn(profissional);

        assertDoesNotThrow(() -> profissionalService.atualizar(1L,
                dto(CategoriaProfissional.ESPECIALISTA, " CARDIOLOGIA ", "12345")));
    }

    @Test
    void atualizar_SemTrocarEspecialidadeNaoEBloqueadoPorConsultasAntigasDivergentes() {
        Paciente paciente = new Paciente(7L, "Rui", "529.982.247-25", LocalDate.of(1980, 1, 1), null, null, null);
        ConsultaEspecializada antiga = new ConsultaEspecializada(31L, paciente, profissional,
                LocalDateTime.now().plusDays(5), "Avaliação", null, SituacaoConsulta.AGENDADA, "Neurologia");
        when(profissionalRepository.findById(1L)).thenReturn(Optional.of(profissional));
        when(profissionalRepository.existsByRegistroProfissionalAndIdNot("CRM-T-1", 1L)).thenReturn(false);
        lenient().when(consultaRepository.findByProfissionalId(1L)).thenReturn(List.of(antiga));
        when(profissionalRepository.save(profissional)).thenReturn(profissional);

        assertDoesNotThrow(() -> profissionalService.atualizar(1L,
                dto(CategoriaProfissional.ESPECIALISTA, "Cardiologia", "12345")));
    }

    @Test
    void dto_SinalizaHabilitacaoPendenteDeProfissionaisAntigosSemRqe() {
        ProfissionalSaudeDTO antigo = new ProfissionalSaudeDTO(
                new Especialista(20L, "Dr. Antigo", "CRM-20", "Neurologia", null, null));
        ProfissionalSaudeDTO cirurgiaoSemEspecialidade = new ProfissionalSaudeDTO(
                new Cirurgiao(21L, "Dra. Antiga", "CRM-21", null, "999", null, null));
        ProfissionalSaudeDTO clinico = new ProfissionalSaudeDTO(new ClinicoGeral(22L, "Dr. Clínico", "CRM-22", null, null));

        assertTrue(antigo.getHabilitacaoPendente());
        assertTrue(cirurgiaoSemEspecialidade.getHabilitacaoPendente());
        assertFalse(clinico.getHabilitacaoPendente());
        assertFalse(profissionalDTO.getHabilitacaoPendente());
    }
}
