-- Estrutura feno/racao para homologacao local MySQL 8.4.
-- Catalogo esperado: rpmont_homologacao; nenhum USE e nenhuma credencial.
-- Inclui somente as tres entidades usadas pelo teste de schema e pelo teste de saida.
-- Nao inclui transferencias, solicitacoes ou notificacoes.
-- Executar somente em cliente que pare no primeiro erro, sem --force.
-- DDL pode gerar commits implicitos; nao ha rollback conjunto.

SET @rpmont_feno_ok = COALESCE((
    BINARY DATABASE() = BINARY 'rpmont_homologacao'
    AND @@lower_case_table_names = 0
    AND @@foreign_key_checks = 1
    AND @@character_set_database = 'utf8mb4'
    AND @@collation_database = 'utf8mb4_0900_ai_ci'
    AND EXISTS (
        SELECT 1 FROM information_schema.SCHEMATA
        WHERE BINARY SCHEMA_NAME = BINARY 'rpmont_homologacao'
          AND DEFAULT_CHARACTER_SET_NAME = 'utf8mb4'
          AND DEFAULT_COLLATION_NAME = 'utf8mb4_0900_ai_ci'
    )
    AND EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND BINARY TABLE_NAME = BINARY 'usuarios_sistema'
          AND TABLE_TYPE = 'BASE TABLE'
          AND ENGINE = 'InnoDB'
          AND TABLE_COLLATION = 'utf8mb4_0900_ai_ci'
    )
    AND EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND BINARY TABLE_NAME = BINARY 'usuarios_sistema'
          AND BINARY COLUMN_NAME = BINARY 'ID'
          AND COLUMN_TYPE = 'bigint'
          AND IS_NULLABLE = 'NO'
          AND COLUMN_KEY = 'PRI'
          AND EXTRA = 'auto_increment'
    )
    AND NOT EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND LOWER(TABLE_NAME) IN (
              'tb_produto_feno_racao', 'tb_lote_feno_racao',
              'tb_movimentacao_feno_racao'
          )
    )
), 0);

SELECT IF(@rpmont_feno_ok = 1, 'PRECONDICOES_OK',
    'ABORTAR: catalogo, servidor, charset/collation, usuario base ou tabelas divergentes')
    AS diagnostico;

SET @rpmont_guard_sql = IF(@rpmont_feno_ok = 1, 'DO 0',
    'RPMONT_ABORTAR_PRECONDICOES_NAO_ATENDIDAS');
PREPARE rpmont_guard FROM @rpmont_guard_sql;
EXECUTE rpmont_guard;
DEALLOCATE PREPARE rpmont_guard;

SET @rpmont_ddl_produto = '
CREATE TABLE `rpmont_homologacao`.`TB_produto_feno_racao` (
    `ID` INT NOT NULL AUTO_INCREMENT,
    `tipoProduto` ENUM(''FENO'',''RACAO_ADULTO_PREMIUM'',''RACAO_ADULTO_MANUTENCAO'',
        ''RACAO_POTRO_PREMIUM'',''RACAO_POTRO_MANUTENCAO'') NOT NULL,
    `nomeProduto` VARCHAR(100) NOT NULL,
    `unidadeControle` ENUM(''FARDO'',''SACO'') NOT NULL,
    `pesoUnidadeKg` DECIMAL(10,2) NOT NULL,
    `descricao` VARCHAR(300) NULL,
    `situacao` ENUM(''ATIVO'',''INATIVO'') NOT NULL,
    `usuarioCadastroID` BIGINT NOT NULL,
    `dataCadastro` DATETIME(6) NOT NULL,
    `usuarioModificadorID` BIGINT NULL,
    `dataModificacao` DATETIME(6) NULL,
    PRIMARY KEY (`ID`),
    UNIQUE KEY `uk_produto_feno_racao_tipo_peso` (`tipoProduto`, `pesoUnidadeKg`)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci';

SET @rpmont_guard_sql = IF(@rpmont_feno_ok = 1
    AND NOT EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND LOWER(TABLE_NAME) = 'tb_produto_feno_racao'
    ), @rpmont_ddl_produto, 'RPMONT_ABORTAR_ANTES_DE_CRIAR_PRODUTO');
PREPARE rpmont_create_produto FROM @rpmont_guard_sql;
EXECUTE rpmont_create_produto;
DEALLOCATE PREPARE rpmont_create_produto;

SET @rpmont_ddl_lote = '
CREATE TABLE `rpmont_homologacao`.`TB_lote_feno_racao` (
    `ID` INT NOT NULL AUTO_INCREMENT,
    `produtoID` INT NOT NULL,
    `codigoLote` VARCHAR(100) NULL,
    `quantidadeInicial` INT NOT NULL,
    `quantidadeAtual` INT NOT NULL,
    `pesoTotalInicialKg` DECIMAL(14,2) NOT NULL,
    `pesoTotalAtualKg` DECIMAL(14,2) NOT NULL,
    `dataEntrada` DATE NOT NULL,
    `validade` DATE NULL,
    `fornecedor` VARCHAR(150) NULL,
    `numeroDocumento` VARCHAR(100) NULL,
    `transferenciaOrigemID` BIGINT NULL,
    `responsavelRecebimento` VARCHAR(150) NOT NULL,
    `observacao` VARCHAR(500) NULL,
    `unidade` VARCHAR(50) NOT NULL,
    `situacao` ENUM(''ATIVO'',''ESGOTADO'',''VENCIDO'',''BLOQUEADO'',''CANCELADO'') NOT NULL,
    `usuarioCadastroID` BIGINT NOT NULL,
    `dataCadastro` DATETIME(6) NOT NULL,
    `usuarioModificadorID` BIGINT NULL,
    `dataModificacao` DATETIME(6) NULL,
    PRIMARY KEY (`ID`),
    CONSTRAINT `fk_lote_feno_racao_produto` FOREIGN KEY (`produtoID`)
        REFERENCES `rpmont_homologacao`.`TB_produto_feno_racao` (`ID`)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci';

SET @rpmont_guard_sql = IF(@rpmont_feno_ok = 1
    AND EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND BINARY TABLE_NAME = BINARY 'TB_produto_feno_racao'
          AND ENGINE = 'InnoDB'
    )
    AND NOT EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND LOWER(TABLE_NAME) = 'tb_lote_feno_racao'
    ), @rpmont_ddl_lote, 'RPMONT_ABORTAR_ANTES_DE_CRIAR_LOTE');
PREPARE rpmont_create_lote FROM @rpmont_guard_sql;
EXECUTE rpmont_create_lote;
DEALLOCATE PREPARE rpmont_create_lote;

SET @rpmont_ddl_movimentacao = '
CREATE TABLE `rpmont_homologacao`.`TB_movimentacao_feno_racao` (
    `ID` BIGINT NOT NULL AUTO_INCREMENT,
    `produtoID` INT NOT NULL,
    `loteID` INT NOT NULL,
    `tipoMovimentacao` ENUM(''ENTRADA'',''SAIDA'',''EXTRAVIO'',
        ''TRANSFERENCIA_SAIDA'',''TRANSFERENCIA_ENTRADA'',''AJUSTE_ENTRADA'',
        ''AJUSTE_SAIDA'',''AJUSTE_EXTRAVIO'',''CANCELAMENTO_SAIDA'',
        ''CANCELAMENTO_ENTRADA'',''CANCELAMENTO_EXTRAVIO'') NOT NULL,
    `quantidadeUnidades` INT NOT NULL,
    `pesoUnidadeKg` DECIMAL(10,2) NOT NULL,
    `quantidadeSolicitadaKg` DECIMAL(14,2) NULL,
    `pesoMovimentadoKg` DECIMAL(14,2) NOT NULL,
    `sobraCalculadaKg` DECIMAL(14,2) NULL,
    `saldoAnterior` INT NOT NULL,
    `saldoPosterior` INT NOT NULL,
    `unidadeOrigem` VARCHAR(50) NULL,
    `unidadeDestino` VARCHAR(50) NULL,
    `dataOperacao` DATE NOT NULL,
    `servico` VARCHAR(150) NULL,
    `motivo` VARCHAR(250) NULL,
    `observacao` VARCHAR(500) NULL,
    `numeroDocumento` VARCHAR(100) NULL,
    `responsavel` VARCHAR(150) NULL,
    `usuarioID` BIGINT NOT NULL,
    `usuarioSetor` VARCHAR(100) NULL,
    `situacao` ENUM(''ATIVA'',''CANCELADA'') NOT NULL,
    `situacaoAnaliseExtravio` ENUM(''PENDENTE_ANALISE'',''CONFIRMADO'',''AJUSTADO'',''CANCELADO'') NULL,
    `quantidadeConfirmada` INT NULL,
    `quantidadeDevolvida` INT NULL,
    `usuarioAnaliseID` BIGINT NULL,
    `dataAnalise` DATETIME(6) NULL,
    `motivoAnalise` VARCHAR(500) NULL,
    `movimentacaoOrigemID` BIGINT NULL,
    `transferenciaID` BIGINT NULL,
    `dataCadastro` DATETIME(6) NOT NULL,
    `usuarioModificadorID` BIGINT NULL,
    `dataModificacao` DATETIME(6) NULL,
    PRIMARY KEY (`ID`),
    CONSTRAINT `fk_mov_feno_racao_produto` FOREIGN KEY (`produtoID`)
        REFERENCES `rpmont_homologacao`.`TB_produto_feno_racao` (`ID`),
    CONSTRAINT `fk_mov_feno_racao_lote` FOREIGN KEY (`loteID`)
        REFERENCES `rpmont_homologacao`.`TB_lote_feno_racao` (`ID`),
    CONSTRAINT `fk_mov_feno_racao_origem` FOREIGN KEY (`movimentacaoOrigemID`)
        REFERENCES `rpmont_homologacao`.`TB_movimentacao_feno_racao` (`ID`)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci';

SET @rpmont_guard_sql = IF(@rpmont_feno_ok = 1
    AND EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND BINARY TABLE_NAME = BINARY 'TB_produto_feno_racao' AND ENGINE = 'InnoDB'
    )
    AND EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND BINARY TABLE_NAME = BINARY 'TB_lote_feno_racao' AND ENGINE = 'InnoDB'
    )
    AND NOT EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND LOWER(TABLE_NAME) = 'tb_movimentacao_feno_racao'
    ), @rpmont_ddl_movimentacao, 'RPMONT_ABORTAR_ANTES_DE_CRIAR_MOVIMENTACAO');
PREPARE rpmont_create_movimentacao FROM @rpmont_guard_sql;
EXECUTE rpmont_create_movimentacao;
DEALLOCATE PREPARE rpmont_create_movimentacao;

SELECT TABLE_NAME, ENGINE, TABLE_COLLATION
FROM information_schema.TABLES
WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
  AND LOWER(TABLE_NAME) IN (
      'tb_produto_feno_racao', 'tb_lote_feno_racao', 'tb_movimentacao_feno_racao'
  )
ORDER BY TABLE_NAME;

-- Limitacoes: as guardas nao desfazem DDL ja confirmado se o cliente continuar
-- apos erro. Pare no primeiro erro, inspecione os metadados em nova conexao e
-- nao repita automaticamente o arquivo. Nenhuma FK de usuario foi adicionada:
-- esses campos sao Long escalares no JPA, sem relacionamento @ManyToOne.
