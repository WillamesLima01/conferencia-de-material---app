package br.com.rpmont.conferencia;

import br.com.rpmont.conferencia.dtos.RegistrarSaidaFenoRacaoRequestDTO;
import br.com.rpmont.conferencia.enums.SituacaoLoteFenoRacao;
import br.com.rpmont.conferencia.enums.SituacaoMovimentacaoFenoRacao;
import br.com.rpmont.conferencia.enums.SituacaoProdutoFenoRacao;
import br.com.rpmont.conferencia.enums.TipoMovimentacaoFenoRacao;
import br.com.rpmont.conferencia.enums.TipoProdutoFenoRacao;
import br.com.rpmont.conferencia.enums.UnidadeControleFenoRacao;
import br.com.rpmont.conferencia.exception.ConflictException;
import br.com.rpmont.conferencia.exception.ForbiddenException;
import br.com.rpmont.conferencia.exception.ResourceNotFoundException;
import br.com.rpmont.conferencia.model.LoteFenoRacao;
import br.com.rpmont.conferencia.model.MovimentacaoFenoRacao;
import br.com.rpmont.conferencia.model.ProdutoFenoRacao;
import br.com.rpmont.conferencia.model.Usuario;
import br.com.rpmont.conferencia.repository.LoteFenoRacaoRepository;
import br.com.rpmont.conferencia.repository.MovimentacaoFenoRacaoRepository;
import br.com.rpmont.conferencia.repository.NotificacaoFenoRacaoRepository;
import br.com.rpmont.conferencia.repository.UsuarioRepository;
import br.com.rpmont.conferencia.service.MovimentacaoFenoRacaoServiceImpl;
import br.com.rpmont.conferencia.service.NotificacaoFenoRacaoService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.AbstractDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Teste com escrita, desabilitado por padrao. Habilitacao: propriedade de sistema
 * rpmont.saida.mysql.habilitado=true. Credenciais exclusivas de homologacao devem
 * ser fornecidas em RPMONT_SAIDA_MYSQL_USUARIO e RPMONT_SAIDA_MYSQL_SENHA.
 * Nao carrega application*.properties, perfis Boot ou configuracoes do Aiven.
 * Uma colisao UNIQUE aborta a preparacao: nunca reutilizar produtos existentes.
 */
@EnabledIfSystemProperty(named = "rpmont.saida.mysql.habilitado", matches = "true")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(
        classes = FenoRacaoSaidaMySqlIntegracaoTest.Configuracao.class,
        initializers = FenoRacaoSaidaMySqlIntegracaoTest.DestinoLocal.class
)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:mysql://127.0.0.1:3307/rpmont_homologacao",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.generate-ddl=false",
        "spring.sql.init.mode=never"
})
class FenoRacaoSaidaMySqlIntegracaoTest {
    private static final String URL = "jdbc:mysql://127.0.0.1:3307/rpmont_homologacao";
    private static final String CATALOGO = "rpmont_homologacao";
    private static final String HABILITACAO = "rpmont.saida.mysql.habilitado";
    private static final Map<String, String> PROPRIEDADES_PERMITIDAS = Map.of(
            "springdatasourceurl", URL,
            "springjpahibernateddlauto", "validate",
            "springjpagenerateddl", "false",
            "springsqlinitmode", "never"
    );
    private final List<Cenario> cenarios = new ArrayList<>();
    private boolean preparacaoIniciada;
    private boolean limpezaEmAndamento;
    private List<String> registrosLocalizados = List.of();

    private static final class Cenario {
        private final String marca;
        private final String matricula;
        private final String email;
        private final String nomeProduto;
        private final String codigoLote;
        private final String documento;
        private final BigDecimal pesoUnidade;
        private final String unidade;
        private final int nivel;
        private final String setor;
        private final int quantidadeInicial;
        private Long usuarioId;
        private Integer produtoId;
        private Integer loteId;

        private Cenario(String unidade, int nivel, String setor, int quantidadeInicial) {
            this.marca = UUID.randomUUID().toString().replace("-", "");
            this.matricula = "SAIDA-IT-" + marca;
            this.email = "t" + marca + "@example.invalid";
            this.nomeProduto = "Feno de teste " + marca;
            this.codigoLote = "LOTE-" + marca;
            this.documento = "DOC-" + marca;
            this.pesoUnidade = new BigDecimal(
                    new BigInteger(marca, 16).mod(BigInteger.valueOf(900_000_000L))
                            .add(BigInteger.valueOf(100_000_000L)), 2);
            this.unidade = unidade;
            this.nivel = nivel;
            this.setor = setor;
            this.quantidadeInicial = quantidadeInicial;
        }
    }

    private record EstadoLote(Integer quantidadeAtual, BigDecimal pesoAtual,
                              SituacaoLoteFenoRacao situacao, long movimentos) {
    }

    private static final class FalhaControladaRollback extends RuntimeException {
    }

    private static void exigirHabilitacao() {
        if (!"true".equals(System.getProperty(HABILITACAO))) {
            throw new IllegalStateException("Teste MySQL desabilitado; exige " + HABILITACAO + "=true.");
        }
    }

    private static void validarConfiguracao(ConfigurableEnvironment env) {
        exigirHabilitacao();
        // Hibernate tambem pode carregar este recurso sem passar pelo Spring.
        // Verifica apenas a existencia; nao abre nem exibe seu conteudo.
        if (Configuracao.class.getClassLoader().getResource("hibernate.properties") != null) {
            throw new IllegalStateException("hibernate.properties externo presente; inicializacao impedida.");
        }
        if (env.getActiveProfiles().length != 0) {
            throw new IllegalStateException("Perfis externos nao sao permitidos neste teste.");
        }
        for (String alternativa : List.of("spring.datasource.hikari.jdbc-url",
                "spring.datasource.jndi-name", "spring.datasource.type",
                "spring.datasource.driver-class-name", "spring.config.import",
                "spring.config.location", "spring.config.additional-location")) {
            if (env.containsProperty(alternativa)) {
                throw new IllegalStateException("Redirecionamento/configuracao externa nao permitido; valores omitidos.");
            }
        }
        // Inspeciona nomes e valores seguros de configuracao, nunca credenciais.
        // A normalizacao tambem cobre SPRING_DATASOURCE_HIKARI_JDBC_URL.
        for (var fonte : env.getPropertySources()) {
            if (!(fonte instanceof EnumerablePropertySource<?> enumeravel)) continue;
            for (String nome : enumeravel.getPropertyNames()) {
                String chave = nome.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);
                boolean restrita = chave.startsWith("springdatasource")
                        || chave.startsWith("springjpa") || chave.startsWith("springsql")
                        || chave.startsWith("springconfig") || chave.startsWith("springprofiles")
                        || chave.startsWith("springflyway") || chave.startsWith("springliquibase")
                        || chave.startsWith("springjta") || chave.startsWith("hibernate")
                        || chave.startsWith("jakartapersistence") || chave.startsWith("javaxpersistence");
                if (restrita) {
                    String esperado = PROPRIEDADES_PERMITIDAS.get(chave);
                    if (esperado == null || !esperado.equals(Objects.toString(fonte.getProperty(nome), ""))) {
                        throw new IllegalStateException("Configuracao externa de banco/JPA nao permitida; valores omitidos.");
                    }
                }
            }
        }
        if (!URL.equals(env.getProperty("spring.datasource.url"))
                || !"validate".equals(env.getProperty("spring.jpa.hibernate.ddl-auto"))
                || !"false".equals(env.getProperty("spring.jpa.generate-ddl"))
                || !"never".equals(env.getProperty("spring.sql.init.mode"))) {
            throw new IllegalStateException("Configuracao fixa de homologacao divergente.");
        }
    }

    static class DestinoLocal implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            validarConfiguracao(context.getEnvironment());
        }
    }

    // Contexto Spring explicito: sem SpringBootTest, ConfigData, component scan
    // geral ou EnableAutoConfiguration. Nao existem inicializadores SQL/DDL Boot.
    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement(proxyTargetClass = true)
    @EnableJpaRepositories(
            basePackages = "br.com.rpmont.conferencia.repository",
            includeFilters = @ComponentScan.Filter(
                    type = FilterType.ASSIGNABLE_TYPE,
                    classes = {UsuarioRepository.class, LoteFenoRacaoRepository.class,
                            MovimentacaoFenoRacaoRepository.class}
            )
    )
    static class Configuracao {
        @Bean
        DataSource dataSource(ConfigurableEnvironment env) throws ClassNotFoundException {
            validarConfiguracao(env);
            Class.forName("com.mysql.cj.jdbc.Driver");
            // Leitura apenas em execucao explicitamente habilitada. Sem arquivos,
            // fallback para credenciais de producao ou vinculacao ConfigurationProperties.
            String usuario = System.getenv("RPMONT_SAIDA_MYSQL_USUARIO");
            String senha = System.getenv("RPMONT_SAIDA_MYSQL_SENHA");
            if (usuario == null || usuario.isBlank() || senha == null || senha.isBlank()) {
                throw new IllegalStateException("Credenciais exclusivas do teste MySQL nao fornecidas.");
            }
            return new AbstractDataSource() {
                @Override
                public Connection getConnection() throws SQLException {
                    validarConfiguracao(env); // Tambem antes de cada conexao do Hibernate.
                    Properties propriedades = new Properties();
                    propriedades.setProperty("user", usuario);
                    propriedades.setProperty("password", senha);
                    propriedades.setProperty("connectTimeout", "5000");
                    propriedades.setProperty("socketTimeout", "10000");
                    return DriverManager.getConnection(URL, propriedades);
                }

                @Override
                public Connection getConnection(String usuarioAlternativo, String senhaAlternativa)
                        throws SQLException {
                    throw new SQLFeatureNotSupportedException("Credenciais alternativas nao permitidas.");
                }
            };
        }

        @Bean
        PersistenceManagedTypes tipos() {
            return PersistenceManagedTypes.of(Usuario.class.getName(), ProdutoFenoRacao.class.getName(),
                    LoteFenoRacao.class.getName(), MovimentacaoFenoRacao.class.getName());
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource,
                                                                     PersistenceManagedTypes tipos) {
            var adapter = new HibernateJpaVendorAdapter();
            adapter.setGenerateDdl(false);
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setPersistenceUnitName("saida-mysql-it");
            String descritorAusente = "META-INF/rpmont-saida-it-sem-descritor.xml";
            if (Configuracao.class.getClassLoader().getResource(descritorAusente) != null) {
                throw new IllegalStateException("Descritor JPA externo inesperado; inicializacao impedida.");
            }
            factory.setPersistenceXmlLocation("classpath*:" + descritorAusente);
            factory.setMappingResources(new String[0]);
            factory.setDataSource(dataSource);
            factory.setManagedTypes(tipos);
            factory.setJpaVendorAdapter(adapter);
            // Mapa fechado: nao vincular propriedades JPA externas. Nao definir
            // database.action=none, pois isso pode suprimir hbm2ddl.auto=validate.
            factory.setJpaPropertyMap(Map.of(
                    "hibernate.hbm2ddl.auto", "validate",
                    "jakarta.persistence.schema-generation.scripts.action", "none",
                    "hibernate.cache.use_second_level_cache", false,
                    "hibernate.cache.use_query_cache", false
            ));
            return factory;
        }

        @Bean
        PlatformTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }

        @Bean
        NotificacaoFenoRacaoRepository notificacoesSimuladas() {
            return mock(NotificacaoFenoRacaoRepository.class);
        }

        @Bean
        NotificacaoFenoRacaoService notificacaoServiceSimulado() {
            return mock(NotificacaoFenoRacaoService.class);
        }

        @Bean
        MovimentacaoFenoRacaoServiceImpl servicoReal(
                MovimentacaoFenoRacaoRepository movimentos, LoteFenoRacaoRepository lotes,
                UsuarioRepository usuarios, NotificacaoFenoRacaoRepository notificacoes,
                EntityManager entityManager, NotificacaoFenoRacaoService notificacaoService) {
            return new MovimentacaoFenoRacaoServiceImpl(
                    movimentos, lotes, usuarios, notificacoes, entityManager, notificacaoService);
        }
    }

    @Autowired private DataSource dataSource;
    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private MovimentacaoFenoRacaoServiceImpl service;
    @PersistenceContext private EntityManager em;

    private TransactionTemplate transacao() {
        var template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return template;
    }

    private void verificarDestinoEUnicidade() throws SQLException {
        exigirHabilitacao();
        try (var conexao = dataSource.getConnection()) {
            var metadata = conexao.getMetaData();
            assertEquals(URL, metadata.getURL(), "JDBC inesperado");
            assertEquals(CATALOGO, conexao.getCatalog(), "Catalogo inesperado");
            assertEquals("MySQL", metadata.getDatabaseProductName(), "Banco inesperado");
            // Rollback de falha parcial exige tabelas transacionais. A consulta
            // sera feita somente na futura execucao habilitada, antes de gravar.
            Set<String> tabelas = Set.of("usuarios_sistema", "TB_produto_feno_racao",
                    "TB_lote_feno_racao", "TB_movimentacao_feno_racao");
            Set<String> transacionais = new HashSet<>();
            try (var consulta = conexao.prepareStatement(
                    "select TABLE_NAME, ENGINE from information_schema.TABLES where TABLE_SCHEMA = ?")) {
                consulta.setString(1, CATALOGO);
                try (var resultado = consulta.executeQuery()) {
                    while (resultado.next()) {
                        String tabela = resultado.getString("TABLE_NAME");
                        if (tabelas.contains(tabela) && "InnoDB".equalsIgnoreCase(resultado.getString("ENGINE"))) {
                            transacionais.add(tabela);
                        }
                    }
                }
            }
            assertEquals(tabelas, transacionais,
                    "Isolamento nao garantido: todas as tabelas do teste devem usar InnoDB; preparacao impedida");
            // Impede que a limpeza dispare exclusoes/alteracoes em outras linhas
            // por acoes referenciais automaticas, mesmo fora das quatro entidades.
            for (String tabela : tabelas) {
                try (var referencias = metadata.getExportedKeys(CATALOGO, null, tabela)) {
                    while (referencias.next()) {
                        int regra = referencias.getShort("DELETE_RULE");
                        assertTrue(regra == java.sql.DatabaseMetaData.importedKeyRestrict
                                        || regra == java.sql.DatabaseMetaData.importedKeyNoAction,
                                "Acao referencial de DELETE nao segura em " + tabela + "; preparacao impedida");
                    }
                }
            }
            Map<String, Set<String>> indices = new HashMap<>();
            try (var resultado = metadata.getIndexInfo(CATALOGO, null, "TB_produto_feno_racao", true, false)) {
                while (resultado.next()) {
                    String indice = resultado.getString("INDEX_NAME");
                    String coluna = resultado.getString("COLUMN_NAME");
                    if (indice != null && coluna != null && !resultado.getBoolean("NON_UNIQUE")) {
                        indices.computeIfAbsent(indice, ignorado -> new HashSet<>())
                                .add(coluna.toLowerCase(Locale.ROOT));
                    }
                }
            }
            assertTrue(indices.values().stream().anyMatch(
                            colunas -> colunas.equals(Set.of("tipoproduto", "pesounidadekg"))),
                    "Sem UNIQUE fisica de tipo/peso: isolamento nao garantido; nenhuma preparacao autorizada.");
        }
    }

    private void verificarProxyTransacional() throws NoSuchMethodException {
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive(), "Transacao externa inesperada");
        assertTrue(AopUtils.isAopProxy(service), "Servico deve passar pelo proxy Spring");
        assertInstanceOf(Advised.class, service);
        var metodo = MovimentacaoFenoRacaoServiceImpl.class.getMethod(
                "registrarSaida", RegistrarSaidaFenoRacaoRequestDTO.class, String.class);
        assertTrue(Arrays.stream(((Advised) service).getAdvisors()).anyMatch(advisor ->
                        advisor.getAdvice() instanceof TransactionInterceptor interceptor
                                && interceptor.getTransactionAttributeSource() != null
                                && interceptor.getTransactionAttributeSource()
                                .getTransactionAttribute(metodo, AopUtils.getTargetClass(service)) != null),
                "registrarSaida deve possuir interceptor transacional aplicavel");
    }

    @Test
    void registrarSaidaAutorizadaPersisteSaldoEMovimentacao() throws Exception {
        verificarProxyTransacional();
        verificarDestinoEUnicidade();
        Cenario cenario = criarCenario("RPMont", 3, "Baia", 10);
        BigDecimal solicitada = cenario.pesoUnidade.add(BigDecimal.ONE);
        var resposta = service.registrarSaida(requisicao(cenario, solicitada), cenario.matricula);
        assertNotNull(resposta);
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive(), "Servico nao encerrou a transacao");

        // Outra transacao, sem caches de segundo nivel e sem entidades da preparacao.
        transacao().executeWithoutResult(status -> {
            em.clear();
            LoteFenoRacao lote = em.find(LoteFenoRacao.class, cenario.loteId);
            assertNotNull(lote);
            assertEquals(8, lote.getQuantidadeAtual());
            assertDecimal(cenario.pesoUnidade.multiply(BigDecimal.valueOf(8)), lote.getPesoTotalAtualKg());
            assertEquals(SituacaoLoteFenoRacao.ATIVO, lote.getSituacao());
            List<MovimentacaoFenoRacao> movimentos = movimentosDoLote(cenario.loteId);
            assertEquals(1, movimentos.size(), "Deve existir exatamente uma movimentacao do lote sintetico");
            MovimentacaoFenoRacao movimento = movimentos.getFirst();
            assertEquals(resposta.id(), movimento.getId());
            assertEquals(TipoMovimentacaoFenoRacao.SAIDA, movimento.getTipoMovimentacao());
            assertEquals(SituacaoMovimentacaoFenoRacao.ATIVA, movimento.getSituacao());
            assertEquals(cenario.produtoId, movimento.getProduto().getId());
            assertEquals(cenario.usuarioId, movimento.getUsuarioId());
            assertEquals(cenario.loteId, movimento.getLote().getId());
            assertEquals(10, movimento.getSaldoAnterior());
            assertEquals(8, movimento.getSaldoPosterior());
            assertEquals(2, movimento.getQuantidadeUnidades());
            assertDecimal(cenario.pesoUnidade, movimento.getPesoUnidadeKg());
            assertDecimal(solicitada, movimento.getQuantidadeSolicitadaKg());
            assertDecimal(cenario.pesoUnidade.multiply(BigDecimal.valueOf(2)), movimento.getPesoMovimentadoKg());
            assertDecimal(cenario.pesoUnidade.subtract(BigDecimal.ONE), movimento.getSobraCalculadaKg());
            assertEquals(cenario.documento, movimento.getNumeroDocumento());
        });
    }

    @Test
    void usuarioComumDeSetorNaoAutorizadoNaoAlteraLote() {
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("RPMont", 3, "ALMOXARIFADO", 10);
        EstadoLote antes = estado(cenario);

        assertThrows(ForbiddenException.class,
                () -> service.registrarSaida(requisicao(cenario, cenario.pesoUnidade), cenario.matricula));

        assertEstado(cenario, antes);
    }

    @Test
    void adminNaoPodeRegistrarSaidaComUnidadeInvalida() {
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("UNIDADE INVALIDA", 2, "BAIA", 10);
        EstadoLote antes = estado(cenario);

        assertThrows(ForbiddenException.class,
                () -> service.registrarSaida(requisicao(cenario, cenario.pesoUnidade), cenario.matricula));

        assertEstado(cenario, antes);
    }

    @Test
    void adminMasterNaoPodeRegistrarSaidaComUnidadeInvalida() {
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("UNIDADE INVALIDA", 1, "BAIA", 10);
        EstadoLote antes = estado(cenario);

        assertThrows(ForbiddenException.class,
                () -> service.registrarSaida(requisicao(cenario, cenario.pesoUnidade), cenario.matricula));

        assertEstado(cenario, antes);
    }

    @Test
    void usuarioNaoConsegueRetirarDeOutraUnidade() {
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("3º EPMONT", 3, "BAIA", 10);
        Cenario usuarioDeOutraUnidade = criarCenario("RPMont", 3, "BAIA", 10);
        EstadoLote antes = estado(cenario);

        assertThrows(ResourceNotFoundException.class,
                () -> service.registrarSaida(requisicao(cenario, cenario.pesoUnidade),
                        usuarioDeOutraUnidade.matricula));

        assertEstado(cenario, antes);
    }

    @Test
    void adminMasterTambemFicaRestritoAUnidadeDoLote() {
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("3º EPMONT", 3, "BAIA", 10);
        Cenario adminMasterDeOutraUnidade = criarCenario("RPMont", 1, "BAIA", 10);
        EstadoLote antes = estado(cenario);

        assertThrows(ResourceNotFoundException.class,
                () -> service.registrarSaida(requisicao(cenario, cenario.pesoUnidade),
                        adminMasterDeOutraUnidade.matricula));

        assertEstado(cenario, antes);
    }

    @Test
    void usuarioBloqueadoNaoAlteraLote() {
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("RPMont", 3, "BAIA", 10);
        alterarEstadoUsuario(cenario, "BLOQUEADO", true);
        EstadoLote antes = estado(cenario);

        assertThrows(ForbiddenException.class,
                () -> service.registrarSaida(requisicao(cenario, cenario.pesoUnidade), cenario.matricula));

        assertEstado(cenario, antes);
    }

    @Test
    void usuarioInativoNaoAlteraLote() {
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("RPMont", 3, "BAIA", 10);
        alterarEstadoUsuario(cenario, "LIBERADO", false);
        EstadoLote antes = estado(cenario);

        assertThrows(ForbiddenException.class,
                () -> service.registrarSaida(requisicao(cenario, cenario.pesoUnidade), cenario.matricula));

        assertEstado(cenario, antes);
    }

    @Test
    void saldoInsuficienteNaoAlteraLote() {
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("RPMont", 3, "BAIA", 2);
        EstadoLote antes = estado(cenario);

        assertThrows(ConflictException.class,
                () -> service.registrarSaida(requisicao(cenario,
                        cenario.pesoUnidade.multiply(BigDecimal.valueOf(3))), cenario.matricula));

        assertEstado(cenario, antes);
    }

    @Test
    void perfisEUnidadesLegitimosConseguemRegistrarSaida() {
        verificarDestinoEUnicidadeSilenciosa();
        List<Cenario> autorizados = List.of(
                criarCenario("RPMont", 1, "SETOR SEM RELEVANCIA", 10),
                criarCenario("3º EPMONT", 2, "SETOR SEM RELEVANCIA", 10),
                criarCenario("RPMont", 3, "BAIA", 10),
                criarCenario("3EPMONT", 3, "BAIAS", 10),
                criarCenario("RPMont", 3, "FISCAL DE DIA", 10),
                criarCenario("3º EPMONT", 3, "FISCAL_DE_DIA", 10));

        for (Cenario cenario : autorizados) {
            var resposta = service.registrarSaida(requisicao(cenario, cenario.pesoUnidade), cenario.matricula);
            assertNotNull(resposta);
            assertEquals(1, estado(cenario).movimentos());
        }
    }

    @Test
    void falhaControladaReverteEscritaRealDoServico() throws NoSuchMethodException {
        verificarProxyTransacional();
        verificarDestinoEUnicidadeSilenciosa();
        Cenario cenario = criarCenario("RPMont", 3, "BAIA", 10);
        EstadoLote antes = estado(cenario);

        assertThrows(FalhaControladaRollback.class, () -> transacao().executeWithoutResult(status -> {
            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            var resposta = service.registrarSaida(requisicao(cenario, cenario.pesoUnidade), cenario.matricula);
            assertNotNull(resposta);
            em.flush();
            EstadoLote durante = estadoNaTransacao(cenario);
            assertEquals(9, durante.quantidadeAtual());
            assertDecimal(cenario.pesoUnidade.multiply(BigDecimal.valueOf(9)), durante.pesoAtual());
            assertEquals(1, durante.movimentos(), "A escrita deve existir antes da falha controlada");
            throw new FalhaControladaRollback();
        }));

        assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
        EstadoLote depois = estado(cenario);
        assertEquals(antes.quantidadeAtual(), depois.quantidadeAtual());
        assertDecimal(antes.pesoAtual(), depois.pesoAtual());
        assertEquals(antes.situacao(), depois.situacao());
        assertEquals(0, depois.movimentos(), "Nenhuma movimentacao pode sobreviver ao rollback");
    }

    private Cenario criarCenario(String unidade, int nivel, String setor, int quantidadeInicial) {
        Cenario cenario = new Cenario(unidade, nivel, setor, quantidadeInicial);
        cenarios.add(cenario);
        preparacaoIniciada = true;
        transacao().executeWithoutResult(status -> {
            assertTrue(usuariosDoCenario(cenario).isEmpty()
                            && produtosDoCenario(cenario).isEmpty()
                            && lotesDoCenario(cenario).isEmpty(),
                    "Identificador sintetico ja ocupado; preparacao impedida");
            Long existentes = em.createQuery(
                    "select count(p) from ProdutoFenoRacao p where p.tipoProduto = :tipo and p.pesoUnidadeKg = :peso",
                    Long.class).setParameter("tipo", TipoProdutoFenoRacao.FENO)
                    .setParameter("peso", cenario.pesoUnidade).getSingleResult();
            assertEquals(0L, existentes,
                    "Peso sintetico ocupado: execucao impedida, sem reutilizar produto preexistente");

            Usuario usuario = new Usuario();
            usuario.setMatricula(cenario.matricula);
            usuario.setNome("Teste Sintetico");
            usuario.setSenha("hash-ficticio-sem-login");
            usuario.setEmail(cenario.email);
            usuario.setNivel(cenario.nivel);
            usuario.setSetor(cenario.setor);
            usuario.setNomeCompleto("Usuario de teste de homologacao");
            usuario.setUnidade(cenario.unidade);
            usuario.setStatusAcesso("LIBERADO");
            usuario.setAtivo(true);
            usuario.setDataCadastro(LocalDate.now());
            usuario.setDataModificacao(LocalDateTime.now());
            em.persist(usuario);
            em.flush();
            cenario.usuarioId = usuario.getId();

            ProdutoFenoRacao produto = new ProdutoFenoRacao();
            produto.setTipoProduto(TipoProdutoFenoRacao.FENO);
            produto.setNomeProduto(cenario.nomeProduto);
            produto.setUnidadeControle(UnidadeControleFenoRacao.FARDO);
            produto.setPesoUnidadeKg(cenario.pesoUnidade);
            produto.setSituacao(SituacaoProdutoFenoRacao.ATIVO);
            produto.setUsuarioCadastroId(cenario.usuarioId);
            produto.setDataCadastro(LocalDateTime.now());
            em.persist(produto);
            em.flush();
            cenario.produtoId = produto.getId();

            LoteFenoRacao lote = new LoteFenoRacao();
            lote.setProduto(produto);
            lote.setCodigoLote(cenario.codigoLote);
            lote.setQuantidadeInicial(cenario.quantidadeInicial);
            lote.setQuantidadeAtual(cenario.quantidadeInicial);
            lote.setPesoTotalInicialKg(cenario.pesoUnidade.multiply(BigDecimal.valueOf(cenario.quantidadeInicial)));
            lote.setPesoTotalAtualKg(cenario.pesoUnidade.multiply(BigDecimal.valueOf(cenario.quantidadeInicial)));
            lote.setDataEntrada(LocalDate.now());
            lote.setResponsavelRecebimento("Recebimento sintetico");
            lote.setUnidade(cenario.unidade);
            lote.setSituacao(SituacaoLoteFenoRacao.ATIVO);
            lote.setUsuarioCadastroId(cenario.usuarioId);
            lote.setDataCadastro(LocalDateTime.now());
            em.persist(lote);
            em.flush();
            cenario.loteId = lote.getId();
        });
        return cenario;
    }

    private RegistrarSaidaFenoRacaoRequestDTO requisicao(Cenario cenario, BigDecimal quantidade) {
        return new RegistrarSaidaFenoRacaoRequestDTO(
                cenario.loteId, quantidade, LocalDate.now(), "Servico sintetico",
                "Responsavel sintetico", cenario.documento, "Teste de homologacao");
    }

    private void alterarEstadoUsuario(Cenario cenario, String status, boolean ativo) {
        transacao().executeWithoutResult(statusTransacao -> {
            Usuario usuario = em.find(Usuario.class, cenario.usuarioId);
            assertNotNull(usuario);
            usuario.setStatusAcesso(status);
            usuario.setAtivo(ativo);
            em.flush();
        });
    }

    private EstadoLote estado(Cenario cenario) {
        return transacao().execute(status -> estadoNaTransacao(cenario));
    }

    private EstadoLote estadoNaTransacao(Cenario cenario) {
        em.clear();
        LoteFenoRacao lote = em.find(LoteFenoRacao.class, cenario.loteId);
        assertNotNull(lote);
        Long movimentos = em.createQuery(
                        "select count(m) from MovimentacaoFenoRacao m where m.lote.id = :loteId", Long.class)
                .setParameter("loteId", cenario.loteId).getSingleResult();
        return new EstadoLote(lote.getQuantidadeAtual(), lote.getPesoTotalAtualKg(), lote.getSituacao(), movimentos);
    }

    private void assertEstado(Cenario cenario, EstadoLote esperado) {
        EstadoLote atual = estado(cenario);
        assertEquals(esperado.quantidadeAtual(), atual.quantidadeAtual());
        assertDecimal(esperado.pesoAtual(), atual.pesoAtual());
        assertEquals(esperado.situacao(), atual.situacao());
        assertEquals(esperado.movimentos(), atual.movimentos());
    }

    private void verificarDestinoEUnicidadeSilenciosa() {
        try {
            verificarDestinoEUnicidade();
        } catch (SQLException e) {
            throw new IllegalStateException("Falha na verificacao do destino MySQL", e);
        }
    }

    private static void assertDecimal(BigDecimal esperado, BigDecimal atual) {
        assertNotNull(atual);
        assertEquals(0, esperado.compareTo(atual));
    }

    private List<MovimentacaoFenoRacao> movimentosDoLote(Integer id) {
        return em.createQuery("select m from MovimentacaoFenoRacao m where m.lote.id = :id",
                MovimentacaoFenoRacao.class).setParameter("id", id)
                .setLockMode(limpezaEmAndamento ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE)
                .getResultList();
    }

    private List<Usuario> usuariosDoCenario(Cenario cenario) {
        return em.createQuery("select u from Usuario u where u.matricula = :matricula or u.email = :email",
                Usuario.class).setParameter("matricula", cenario.matricula).setParameter("email", cenario.email)
                .setLockMode(limpezaEmAndamento ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE)
                .getResultList();
    }

    private List<ProdutoFenoRacao> produtosDoCenario(Cenario cenario) {
        return em.createQuery("select p from ProdutoFenoRacao p where p.nomeProduto = :nome",
                ProdutoFenoRacao.class).setParameter("nome", cenario.nomeProduto)
                .setLockMode(limpezaEmAndamento ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE)
                .getResultList();
    }

    private List<LoteFenoRacao> lotesDoCenario(Cenario cenario) {
        return em.createQuery("select l from LoteFenoRacao l where l.codigoLote = :codigo",
                LoteFenoRacao.class).setParameter("codigo", cenario.codigoLote)
                .setLockMode(limpezaEmAndamento ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE)
                .getResultList();
    }

    private static void exigirPropriedade(boolean comprovada) {
        if (!comprovada) {
            throw new IllegalStateException("Propriedade sintetica nao comprovada; limpeza abortada sem exclusoes.");
        }
    }

    private List<String> identificarRegistros() {
        List<String> encontrados = new ArrayList<>();
        for (Cenario cenario : cenarios) {
            for (var u : usuariosDoCenario(cenario)) encontrados.add("usuario=" + u.getId());
            for (var p : produtosDoCenario(cenario)) encontrados.add("produto=" + p.getId());
            for (var l : lotesDoCenario(cenario)) {
                encontrados.add("lote=" + l.getId());
                for (var m : movimentosDoLote(l.getId())) encontrados.add("movimentacao=" + m.getId());
            }
            if (cenario.loteId != null) {
                for (var m : movimentosDoLote(cenario.loteId)) {
                    encontrados.add("movimentacaoDoLoteConhecido=" + m.getId());
                }
            }
            if (cenario.usuarioId != null && em.find(Usuario.class, cenario.usuarioId) != null) {
                encontrados.add("usuarioConhecido=" + cenario.usuarioId);
            }
            if (cenario.produtoId != null && em.find(ProdutoFenoRacao.class, cenario.produtoId) != null) {
                encontrados.add("produtoConhecido=" + cenario.produtoId);
            }
            if (cenario.loteId != null && em.find(LoteFenoRacao.class, cenario.loteId) != null) {
                encontrados.add("loteConhecido=" + cenario.loteId);
            }
        }
        return encontrados;
    }

    @AfterEach
    void removerSomenteRegistrosCriadosPeloTeste() {
        if (!preparacaoIniciada) return;
        limpezaEmAndamento = true;
        try {
            transacao().executeWithoutResult(status -> {
                em.clear();
                registrosLocalizados = identificarRegistros();
                for (Cenario cenario : cenarios) {
                    var usuarios = usuariosDoCenario(cenario);
                    var produtos = produtosDoCenario(cenario);
                    var lotes = lotesDoCenario(cenario);
                    exigirPropriedade(usuarios.size() <= 1 && produtos.size() <= 1 && lotes.size() <= 1);
                    for (var u : usuarios) {
                        exigirPropriedade(Objects.equals(cenario.usuarioId, u.getId())
                                && cenario.matricula.equals(u.getMatricula())
                                && cenario.email.equals(u.getEmail()));
                    }
                    for (var p : produtos) {
                        exigirPropriedade(Objects.equals(cenario.produtoId, p.getId())
                                && cenario.nomeProduto.equals(p.getNomeProduto())
                                && Objects.equals(cenario.usuarioId, p.getUsuarioCadastroId())
                                && p.getTipoProduto() == TipoProdutoFenoRacao.FENO
                                && p.getPesoUnidadeKg() != null
                                && cenario.pesoUnidade.compareTo(p.getPesoUnidadeKg()) == 0
                                && usuarios.size() == 1);
                    }
                    List<MovimentacaoFenoRacao> movimentos = new ArrayList<>();
                    for (var l : lotes) {
                        exigirPropriedade(Objects.equals(cenario.loteId, l.getId())
                                && cenario.codigoLote.equals(l.getCodigoLote())
                                && Objects.equals(cenario.produtoId, l.getProduto().getId())
                                && Objects.equals(cenario.usuarioId, l.getUsuarioCadastroId())
                                && produtos.size() == 1);
                        movimentos.addAll(movimentosDoLote(l.getId()));
                    }
                    for (var m : movimentos) {
                        exigirPropriedade(cenario.documento.equals(m.getNumeroDocumento())
                                && Objects.equals(cenario.usuarioId, m.getUsuarioId())
                                && Objects.equals(cenario.produtoId, m.getProduto().getId())
                                && Objects.equals(cenario.loteId, m.getLote().getId())
                                && m.getTipoMovimentacao() == TipoMovimentacaoFenoRacao.SAIDA);
                    }
                    movimentos.forEach(em::remove);
                    em.flush();
                    lotes.forEach(em::remove);
                    em.flush();
                    produtos.forEach(em::remove);
                    em.flush();
                    usuarios.forEach(em::remove);
                    em.flush();
                }
            });
            limpezaEmAndamento = false;
            registrosLocalizados = transacao().execute(status -> {
                em.clear();
                return identificarRegistros();
            });
            if (registrosLocalizados == null || !registrosLocalizados.isEmpty()) {
                throw new IllegalStateException("Verificacao encontrou residuos apos a limpeza.");
            }
        } catch (RuntimeException | AssertionError falha) {
            limpezaEmAndamento = false;
            String diagnostico;
            try {
                registrosLocalizados = transacao().execute(status -> {
                    em.clear();
                    return identificarRegistros();
                });
                diagnostico = "Registros ainda presentes=" + registrosLocalizados;
            } catch (RuntimeException | AssertionError falhaDiagnostico) {
                falha.addSuppressed(falhaDiagnostico);
                diagnostico = "Nao foi possivel confirmar residuos; ultimos localizados=" + registrosLocalizados;
            }
            throw new IllegalStateException("Limpeza incompleta da execucao; cenarios=" + cenarios.size()
                    + ". " + diagnostico + ". Nenhuma exclusao ampla foi autorizada.", falha);
        }
    }
}
