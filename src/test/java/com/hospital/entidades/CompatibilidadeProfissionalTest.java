package com.hospital.entidades;

import com.hospital.excecoes.ProfissionalIncompativelException;
import com.hospital.excecoes.RegraNegocioException;
import com.hospital.excecoes.TipoErro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CompatibilidadeProfissionalTest {

    private final ClinicoGeral clinico = new ClinicoGeral(1L, "Dra. Ana", "CRM-1", null, null);
    private final Especialista cardiologista =
            new Especialista(2L, "Dr. Bruno", "CRM-2", "Cardiologia", "12345", null, null);
    private final Cirurgiao cirurgiao =
            new Cirurgiao(3L, "Dra. Carla", "CRM-3", "Cirurgia Geral", "54321", null, null);

    private final Paciente paciente = new Paciente(1L, "Maria", "529.982.247-25",
            LocalDate.of(1990, 1, 1), null, null, null);
    private final LocalDateTime amanha = LocalDateTime.now().plusDays(1).withSecond(0).withNano(0);

    private ProfissionalSaude profissionalDa(CategoriaProfissional categoria) {
        return switch (categoria) {
            case CLINICO_GERAL -> clinico;
            case ESPECIALISTA -> cardiologista;
            case CIRURGIAO -> cirurgiao;
        };
    }

    @Nested
    @DisplayName("Matriz de compatibilidade entre categoria e modalidade")
    class Matriz {

        @ParameterizedTest(name = "{0} em {1}: {2}")
        @CsvSource({
                "CLINICO_GERAL, ROTINA,        true",
                "CLINICO_GERAL, ESPECIALIZADA, false",
                "CLINICO_GERAL, EMERGENCIA,    true",
                "ESPECIALISTA,  ROTINA,        true",
                "ESPECIALISTA,  ESPECIALIZADA, true",
                "ESPECIALISTA,  EMERGENCIA,    true",
                "CIRURGIAO,     ROTINA,        true",
                "CIRURGIAO,     ESPECIALIZADA, false",
                "CIRURGIAO,     EMERGENCIA,    true"
        })
        void respeitaAMatriz(CategoriaProfissional categoria, ModalidadeAtendimento modalidade, boolean permitido) {
            ProfissionalSaude profissional = profissionalDa(categoria);

            assertEquals(permitido, profissional.podeRealizar(modalidade));
            assertEquals(permitido, CompatibilidadeProfissional.avaliarModalidade(profissional, modalidade).isEmpty());
            if (permitido) {
                assertDoesNotThrow(() -> CompatibilidadeProfissional.verificarModalidade(profissional, modalidade));
            } else {
                assertThrows(ProfissionalIncompativelException.class,
                        () -> CompatibilidadeProfissional.verificarModalidade(profissional, modalidade));
            }
        }

        @Test
        @DisplayName("Somente o cirurgião realiza cirurgias")
        void somenteCirurgiaoRealizaCirurgias() {
            assertTrue(CategoriaProfissional.CIRURGIAO.isRealizaCirurgias());
            assertFalse(CategoriaProfissional.CLINICO_GERAL.isRealizaCirurgias());
            assertFalse(CategoriaProfissional.ESPECIALISTA.isRealizaCirurgias());
        }

        @Test
        @DisplayName("Informa quais categorias podem realizar cada modalidade")
        void categoriasQuePodemRealizar() {
            assertEquals(List.of(CategoriaProfissional.ESPECIALISTA),
                    CategoriaProfissional.quePodemRealizar(ModalidadeAtendimento.ESPECIALIZADA));
            assertEquals(3, CategoriaProfissional.quePodemRealizar(ModalidadeAtendimento.EMERGENCIA).size());
        }

        @Test
        @DisplayName("A mensagem indica a categoria exigida e a categoria do profissional")
        void mensagemDeModalidadeIncompativel() {
            ProfissionalIncompativelException erro = assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarModalidade(clinico, ModalidadeAtendimento.ESPECIALIZADA));

            assertEquals("Consulta especializada exige um profissional da categoria Especialista. "
                    + "O profissional Dra. Ana é da categoria Clínico geral.", erro.getMessage());
            assertEquals(TipoErro.PROFISSIONAL_INCOMPATIVEL, erro.getTipoErro());
        }

        @Test
        @DisplayName("Profissional ausente é erro de regra de negócio, não de compatibilidade")
        void profissionalAusente() {
            RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                    () -> CompatibilidadeProfissional.verificarModalidade(null, ModalidadeAtendimento.ROTINA));
            assertFalse(erro instanceof ProfissionalIncompativelException);
        }
    }

    @Nested
    @DisplayName("Habilitação para consulta especializada")
    class HabilitacaoEspecializada {

        @Test
        @DisplayName("Especialista com especialidade compatível e RQE está habilitado")
        void especialistaHabilitado() {
            assertTrue(CompatibilidadeProfissional.avaliarConsultaEspecializada(cardiologista, " CARDIOLOGIA ").isEmpty());
            assertDoesNotThrow(() -> CompatibilidadeProfissional.verificarConsultaEspecializada(cardiologista, "Cardiologia"));
        }

        @Test
        @DisplayName("Especialista sem RQE não está habilitado")
        void especialistaSemRqe() {
            Especialista semRqe = new Especialista(4L, "Dr. Davi", "CRM-4", "Cardiologia", null, null);

            ProfissionalIncompativelException erro = assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarConsultaEspecializada(semRqe, "Cardiologia"));
            assertTrue(erro.getMessage().contains("não possui RQE"));
        }

        @Test
        @DisplayName("Especialista de outra especialidade não está habilitado")
        void especialidadeDiferente() {
            ProfissionalIncompativelException erro = assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarConsultaEspecializada(cardiologista, "Ortopedia"));
            assertTrue(erro.getMessage().contains("não possui especialidade compatível"));
        }

        @Test
        @DisplayName("Clínico geral e cirurgião não realizam consulta especializada")
        void outrasCategorias() {
            assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarConsultaEspecializada(clinico, "Cardiologia"));
            assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarConsultaEspecializada(cirurgiao, "Cirurgia Geral"));
        }

        @Test
        @DisplayName("Sem especialidade requerida, verifica apenas a categoria")
        void consultaSemEspecialidadeRequerida() {
            assertDoesNotThrow(() -> CompatibilidadeProfissional.verificarConsulta(
                    cardiologista, ModalidadeAtendimento.ESPECIALIZADA, " "));
            assertThrows(ProfissionalIncompativelException.class, () -> CompatibilidadeProfissional.verificarConsulta(
                    clinico, ModalidadeAtendimento.ESPECIALIZADA, null));
            assertThrows(ProfissionalIncompativelException.class, () -> CompatibilidadeProfissional.verificarConsulta(
                    cardiologista, ModalidadeAtendimento.ESPECIALIZADA, "Neurologia"));
        }
    }

    @Nested
    @DisplayName("Habilitação para procedimentos cirúrgicos")
    class HabilitacaoCirurgica {

        @Test
        @DisplayName("Cirurgião com especialidade e RQE está habilitado")
        void cirurgiaoHabilitado() {
            assertTrue(CompatibilidadeProfissional.avaliarCirurgia(cirurgiao).isEmpty());
        }

        @Test
        @DisplayName("Cirurgião sem RQE ou sem especialidade não está habilitado")
        void cirurgiaoSemHabilitacao() {
            Cirurgiao semRqe = new Cirurgiao(5L, "Dr. Eduardo", "CRM-5", "Ortopedia", null, null);
            Cirurgiao semEspecialidade = new Cirurgiao(6L, "Dra. Fernanda", "CRM-6", null, "777", null, null);

            assertTrue(assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarCirurgia(semRqe)).getMessage().contains("não possui RQE"));
            assertTrue(assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarCirurgia(semEspecialidade)).getMessage()
                    .contains("especialidade cirúrgica"));
        }

        @Test
        @DisplayName("Clínico geral e especialista não realizam cirurgias")
        void outrasCategorias() {
            ProfissionalIncompativelException erro = assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarCirurgia(cardiologista));
            assertTrue(erro.getMessage().contains("categoria Cirurgião"));
            assertThrows(ProfissionalIncompativelException.class,
                    () -> CompatibilidadeProfissional.verificarCirurgia(clinico));
        }
    }

    @Nested
    @DisplayName("Validação dentro dos atendimentos")
    class Atendimentos {

        @Test
        @DisplayName("Consulta de rotina e emergência aceitam qualquer categoria")
        void rotinaEEmergencia() {
            ConsultaRotina rotina = new ConsultaRotina(null, paciente, cirurgiao, amanha,
                    "Retorno pós-operatório", null, SituacaoConsulta.AGENDADA);
            AtendimentoEmergencia emergencia = new AtendimentoEmergencia(null, paciente, clinico, amanha,
                    "Dor torácica", null, SituacaoConsulta.AGENDADA, PrioridadeAtendimento.ALTA);

            assertDoesNotThrow(rotina::validarCondicoesAtendimento);
            assertDoesNotThrow(emergencia::validarCondicoesAtendimento);
        }

        @Test
        @DisplayName("Consulta especializada com clínico geral lança ProfissionalIncompativelException")
        void especializadaComClinico() {
            ConsultaEspecializada consulta = new ConsultaEspecializada(null, paciente, clinico, amanha,
                    "Avaliação", null, SituacaoConsulta.AGENDADA, "Cardiologia");

            assertThrows(ProfissionalIncompativelException.class, consulta::validarCondicoesAtendimento);
        }

        @Test
        @DisplayName("Cirurgia com especialista lança ProfissionalIncompativelException")
        void cirurgiaComEspecialista() {
            ProcedimentoCirurgico procedimento = new ProcedimentoCirurgico(null, "Angioplastia", paciente,
                    cardiologista, amanha.toLocalDate(), LocalTime.of(9, 0), null, null, null, StatusCirurgia.AGENDADA);
            procedimento.setTipo("Cirurgia cardíaca");

            assertThrows(ProfissionalIncompativelException.class, procedimento::validarCondicoesAtendimento);
        }
    }
}
