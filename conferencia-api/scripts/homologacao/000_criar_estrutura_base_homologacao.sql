-- Estrutura base exclusiva de homologacao local MySQL 8.4.
-- Catalogo esperado: rpmont_homologacao.
-- Este arquivo nao seleciona catalogo, nao insere dados e nao contem credenciais.
-- Executar somente com o catalogo ja selecionado, em cliente que pare no primeiro erro.
-- Nao usar --force. DDL pode gerar commits implicitos; nao ha rollback conjunto.
-- As colunas credencialVersao e versaoRegistro pertencem exclusivamente ao script 002.

SET @rpmont_base_ok = COALESCE((
    BINARY DATABASE() = BINARY 'rpmont_homologacao'
    AND @@lower_case_table_names = 0
    AND @@foreign_key_checks = 1
    AND @@character_set_database = 'utf8mb4'
    AND @@collation_database = 'utf8mb4_0900_ai_ci'
    AND EXISTS (
        SELECT 1
        FROM information_schema.SCHEMATA
        WHERE BINARY SCHEMA_NAME = BINARY 'rpmont_homologacao'
          AND DEFAULT_CHARACTER_SET_NAME = 'utf8mb4'
          AND DEFAULT_COLLATION_NAME = 'utf8mb4_0900_ai_ci'
    )
    AND NOT EXISTS (
        SELECT 1
        FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND LOWER(TABLE_NAME) IN ('usuarios_sistema', 'recuperacao_senha')
    )
), 0);

SELECT IF(@rpmont_base_ok = 1, 'PRECONDICOES_OK',
    'ABORTAR: catalogo, lower_case_table_names, charset/collation, FK checks ou tabelas divergentes')
    AS diagnostico;

-- Fora de uma rotina, SIGNAL/IF nao controlam DDL. PREPARE de SQL invalido
-- produz erro no cliente; cada DDL abaixo tambem possui uma guarda propria para
-- reduzir o risco se o cliente, apesar da recomendacao, continuar apos o erro.
SET @rpmont_guard_sql = IF(@rpmont_base_ok = 1, 'DO 0',
    'RPMONT_ABORTAR_PRECONDICOES_NAO_ATENDIDAS');
PREPARE rpmont_guard FROM @rpmont_guard_sql;
EXECUTE rpmont_guard;
DEALLOCATE PREPARE rpmont_guard;

SET @rpmont_ddl_usuarios = '
CREATE TABLE `rpmont_homologacao`.`usuarios_sistema` (
    `ID` BIGINT NOT NULL AUTO_INCREMENT,
    `MATRICULA` VARCHAR(100) NOT NULL,
    `NOME` VARCHAR(100) NOT NULL,
    `SENHA` VARCHAR(100) NOT NULL,
    `EMAIL` VARCHAR(50) NOT NULL,
    `NIVEL` INT NOT NULL,
    `POSTGRAD` VARCHAR(100) NULL,
    `SETOR` VARCHAR(50) NULL,
    `NOMECOMPLETO` VARCHAR(200) NOT NULL,
    `UNIDADE` VARCHAR(50) NULL,
    `STATUSACESSO` VARCHAR(20) NOT NULL,
    `ativo` BIT(1) NOT NULL,
    `DATASOLICITACAO` DATETIME(6) NULL,
    `DATALIBERACAO` DATETIME(6) NULL,
    `LIBERADOPOR` BIGINT NULL,
    `DATACADASTRO` DATE NOT NULL,
    `DATAMODIFICACAO` DATETIME(6) NOT NULL,
    `userModificador` BIGINT NULL,
    PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci';

SET @rpmont_guard_sql = IF(@rpmont_base_ok = 1
    AND NOT EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND LOWER(TABLE_NAME) = 'usuarios_sistema'
    ), @rpmont_ddl_usuarios, 'RPMONT_ABORTAR_ANTES_DE_CRIAR_USUARIOS');
PREPARE rpmont_create_usuarios FROM @rpmont_guard_sql;
EXECUTE rpmont_create_usuarios;
DEALLOCATE PREPARE rpmont_create_usuarios;

SET @rpmont_ddl_recuperacao = '
CREATE TABLE `rpmont_homologacao`.`recuperacao_senha` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `usuario_id` BIGINT NOT NULL,
    `codigo_hash` VARCHAR(100) NOT NULL,
    `data_expiracao` DATETIME(6) NOT NULL,
    `utilizado` BIT(1) NOT NULL,
    `tentativas` INT NOT NULL,
    `data_criacao` DATETIME(6) NOT NULL,
    PRIMARY KEY (`id`),
    CONSTRAINT `fk_recuperacao_senha_usuario` FOREIGN KEY (`usuario_id`)
        REFERENCES `rpmont_homologacao`.`usuarios_sistema` (`ID`)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci';

SET @rpmont_guard_sql = IF(@rpmont_base_ok = 1
    AND EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND BINARY TABLE_NAME = BINARY 'usuarios_sistema'
          AND TABLE_TYPE = 'BASE TABLE' AND ENGINE = 'InnoDB'
    )
    AND NOT EXISTS (
        SELECT 1 FROM information_schema.TABLES
        WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
          AND LOWER(TABLE_NAME) = 'recuperacao_senha'
    ), @rpmont_ddl_recuperacao, 'RPMONT_ABORTAR_ANTES_DE_CRIAR_RECUPERACAO');
PREPARE rpmont_create_recuperacao FROM @rpmont_guard_sql;
EXECUTE rpmont_create_recuperacao;
DEALLOCATE PREPARE rpmont_create_recuperacao;

-- Conferencia final somente de metadados.
SELECT TABLE_NAME, ENGINE, TABLE_COLLATION
FROM information_schema.TABLES
WHERE BINARY TABLE_SCHEMA = BINARY 'rpmont_homologacao'
  AND LOWER(TABLE_NAME) IN ('usuarios_sistema', 'recuperacao_senha')
ORDER BY TABLE_NAME;

-- Limitacoes: CREATE TABLE e PREPARE/EXECUTE nao formam transacao de migracao.
-- Se o cliente continuar apos erro, as guardas impedem alguns DDL subsequentes,
-- mas nao podem desfazer uma tabela ja confirmada. Pare, inspecione metadados em
-- nova conexao e nao repita automaticamente este arquivo.
