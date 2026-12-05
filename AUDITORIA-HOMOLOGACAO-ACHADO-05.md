# Auditoria RPMont — Homologação do Achado 05

## 1. Objetivo e escopo

Este documento consolida a implementação, a homologação e a regressão do
Achado 05 — autorização de saídas de feno/ração — realizadas em 04/12/2026.

O documento registra apenas evidências de testes, configuração e procedimentos
de homologação. Não encerra os Achados 06 a 23 e não substitui a revisão do
pull request ou a autorização de integração à `main`.

O arquivo original da auditoria permanece preservado em
`AUDITORIA-ACHADOS-ORIGINAIS.md`.

## 2. Estado Git da homologação

Estado confirmado durante a criação deste documento:

- Branch: `fix/autorizacao-saidas-feno-racao`.
- HEAD: `91035ce030dcc4278cc0a8a439a3349b557f35a0`.
- `main`: `05a148108d577018cc74771a3162ab8b409ceada`.
- Um arquivo Java de teste modificado.
- Dois scripts SQL novos e não rastreados.
- Este documento Markdown novo.
- Nenhuma alteração inesperada identificada.

Arquivos autorizados no estado de homologação:

- `conferencia-api/src/test/java/br/com/rpmont/conferencia/FenoRacaoSaidaMySqlIntegracaoTest.java`
- `conferencia-api/scripts/homologacao/000_criar_estrutura_base_homologacao.sql`
- `conferencia-api/scripts/homologacao/003_criar_feno_racao_homologacao.sql`

## 3. Evidências Surefire

Os arquivos locais em `conferencia-api/target/surefire-reports` foram
consultados sem imprimir propriedades sensíveis, credenciais, tokens ou
segredos. Os relatórios TXT e XML disponíveis registram os seguintes grupos:

| Grupo | Testes | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|
| Testes unitários dos Achados 01 a 05 | 257 | 0 | 0 | 0 |
| Testes HTTP e controllers | 169 | 0 | 0 | 0 |
| `FenoRacaoEsquemaMySqlTest` | 1 | 0 | 0 | 0 |
| `FenoRacaoSaidaMySqlIntegracaoTest` | 11 | 0 | 0 | 0 |
| `MovimentacaoMaterialMySqlIntegracaoTest` | 17 | 0 | 0 | 0 |
| `PatrimonioHttpSegurancaIntegracaoTest` | 26 | 0 | 0 | 0 |
| `RecuperacaoSenhaTransacaoTest` | 4 | 0 | 0 | 0 |
| `RecuperacaoSenhaIntegracaoTest` | 32 | 0 | 0 | 0 |
| `JwtBloqueioMySqlIntegracaoTest` | 12 | 0 | 0 | 0 |
| `JwtCredencialVersaoMySqlIntegracaoTest` | 9 | 0 | 0 | 0 |
| **Total** | **538** | **0** | **0** | **0** |

Os relatórios individuais locais também confirmam:

| Relatório Surefire | Testes |
|---|---:|
| `AuthServiceImplTest` | 3 |
| `JwtAuthenticationFilterTest` | 41 |
| `JwtCredencialVersaoHttpTest` | 10 |
| `JwtHttpSegurancaTest` | 68 |
| `JwtServiceTest` | 19 |
| `MovimentacaoFenoRacaoServiceImplTest` | 141 |
| `MovimentacaoFenoRacaoSaidaHttpTest` | 87 |
| `MovimentacaoMaterialControllerIsolamentoTest` | 4 |
| `MovimentacaoMaterialIsolamentoTest` | 13 |
| `MovimentacaoMaterialSpecificationIsolamentoTest` | 5 |
| `RecuperacaoSenhaServiceImplTest` | 26 |
| `UsuarioServiceImplTest` | 9 |

Os quantitativos e horários abaixo foram informados pelos logs manuais do
responsável pelo projeto. Eles não são inferidos exclusivamente pelo conteúdo
dos relatórios locais:

| Horário UTC-03:00 | Execução | Resultado informado |
|---|---|---:|
| 21:23:33 | Integração MySQL ampliada | 11 aprovados |
| 21:33:13 | Regressão unitária | 257 aprovados |
| 21:34:59 | Regressão HTTP | 169 aprovados |
| 21:39:12 | Integração MySQL patrimonial | 17 aprovados |
| 21:42:09 | Integração HTTP patrimonial | 26 aprovados |
| 21:45:34 | Configuração transacional da recuperação | 4 aprovados |
| 21:46:47 | Integração MySQL da recuperação | 32 aprovados |
| 21:49:42 | Integração MySQL do bloqueio JWT | 12 aprovados |
| 21:52:05 | Integração MySQL da revogação JWT | 9 aprovados |
| 21:53:38 | Revalidação final do schema | 1 aprovado |
| 21:54:10 | Revalidação final da saída MySQL | 11 aprovados |

Os testes reexecutados na revalidação final não devem ser somados novamente.

## 4. Ambiente de homologação

Ambiente utilizado conforme os relatórios e os registros manuais:

- Java 25.0.3.
- Spring Boot 4.1.0.
- Hibernate 7.4.1.Final.
- MySQL 8.4.13.
- Docker context: `desktop-linux`.
- Container: `rpmont-mysql-homolog`.
- Volume: `rpmont-mysql-homolog-data`.
- Host publicado exclusivamente em `127.0.0.1:3307`.
- Porta interna: `3306`.
- Banco: `rpmont_homologacao`.
- Usuário: `rpmont_teste`.
- Perfil: `homolog`.
- `ddl-auto=validate`.
- Engine: InnoDB.
- Charset: `utf8mb4`.
- Collation: `utf8mb4_0900_ai_ci`.
- `lower_case_table_names=0`.
- `foreign_key_checks=1`.

Os relatórios XML das integrações MySQL registram a URL JDBC:

```text
jdbc:mysql://127.0.0.1:3307/rpmont_homologacao
```

Nenhuma senha, chave JWT, token ou valor de variável sensível é reproduzido
neste documento.

## 5. Scripts SQL e ordem de aplicação

Os quatro scripts existentes no repositório são:

1. `conferencia-api/scripts/homologacao/000_criar_estrutura_base_homologacao.sql`
   - Cria `usuarios_sistema` e `recuperacao_senha`.
   - Não cria `credencialVersao` nem `versaoRegistro`.
2. `conferencia-api/scripts/homologacao/001_criar_patrimonio_homologacao.sql`
   - Cria `TB_inventario_MP` e `TB_movimentacao_material`.
3. `conferencia-api/scripts/homologacao/002_adicionar_versoes_usuario_homologacao.sql`
   - Adiciona `credencialVersao` e `versaoRegistro` a `usuarios_sistema`.
4. `conferencia-api/scripts/homologacao/003_criar_feno_racao_homologacao.sql`
   - Cria as três tabelas de feno/ração.

Ordem correta:

```text
000 → 001 → 002 → 003
```

Segundo os registros manuais, os quatro scripts foram executados
individualmente com código de saída zero. Essa informação é histórica e não
resulta de nova execução durante a criação deste documento.

As sete tabelas verificadas são:

- `usuarios_sistema`.
- `recuperacao_senha`.
- `TB_inventario_MP`.
- `TB_movimentacao_material`.
- `TB_produto_feno_racao`.
- `TB_lote_feno_racao`.
- `TB_movimentacao_feno_racao`.

Essa estrutura representa o ambiente mínimo de homologação dos achados
testados. Não representa o schema completo da aplicação.

## 6. Cobertura do Achado 05

A classe `FenoRacaoSaidaMySqlIntegracaoTest` teve 11 testes aprovados:

- `registrarSaidaAutorizadaPersisteSaldoEMovimentacao` — cenário positivo
  preservado, com saldo, peso e movimentação conferidos.
- `usuarioComumDeSetorNaoAutorizadoNaoAlteraLote` — rejeição por setor não
  autorizado e preservação do lote.
- `adminNaoPodeRegistrarSaidaComUnidadeInvalida` — rejeição de ADMIN.
- `adminMasterNaoPodeRegistrarSaidaComUnidadeInvalida` — rejeição de
  ADMIN_MASTER.
- `usuarioNaoConsegueRetirarDeOutraUnidade` — isolamento entre unidades.
- `adminMasterTambemFicaRestritoAUnidadeDoLote` — preservação da regra física
  preexistente que restringe ADMIN_MASTER à unidade do lote.
- `usuarioBloqueadoNaoAlteraLote` — bloqueio sem alteração persistente.
- `usuarioInativoNaoAlteraLote` — inatividade sem alteração persistente.
- `saldoInsuficienteNaoAlteraLote` — rejeição sem redução de saldo ou criação
  de movimentação.
- `perfisEUnidadesLegitimosConseguemRegistrarSaida` — seis cenários positivos
  agrupados para ADMIN_MASTER, ADMIN e usuários comuns de BAIA, BAIAS e
  FISCAL DE DIA, nas unidades RPMont e 3º EPMont/alias legítimo.
- `falhaControladaReverteEscritaRealDoServico` — rollback transacional real.

## 7. Evidência de rollback

O cenário utiliza:

- `TransactionTemplate` real.
- Proxy transacional real do serviço.
- `MovimentacaoFenoRacaoServiceImpl` real.
- Persistência real com `saveAndFlush`.
- `em.flush()` explícito no teste.
- Observação da redução intermediária do saldo.
- Observação de uma movimentação criada dentro da transação.
- Exceção controlada após a escrita.
- Rollback da transação.
- Consulta posterior em transação independente.
- Conferência do saldo, peso e situação originais.
- Conferência de ausência de movimentação persistida.

A evidência comprova a atomicidade do cenário testado. Não comprova todos os
possíveis modos de falha da aplicação. Não houve captura textual do SQL; a
confirmação foi feita pela visibilidade do estado após o `flush` e pelo estado
observado depois do rollback.

## 8. Limpeza final do banco

Após a revalidação final, o responsável informou zero registros residuais nas
sete tabelas:

| Tabela | Registros |
|---|---:|
| `usuarios_sistema` | 0 |
| `recuperacao_senha` | 0 |
| `TB_inventario_MP` | 0 |
| `TB_movimentacao_material` | 0 |
| `TB_produto_feno_racao` | 0 |
| `TB_lote_feno_racao` | 0 |
| `TB_movimentacao_feno_racao` | 0 |

Esse resultado é uma evidência manual informada após a execução e não foi
reproduzido por nova consulta nesta etapa.

## 9. Ocorrências da homologação

Ocorrências resolvidas, sem falha atualmente pendente:

- O caractere `!` foi inicialmente interpretado pelo Git Bash; a correção foi
  utilizar aspas simples nos argumentos Maven.
- Um arquivo vazio foi criado acidentalmente durante a colagem de comandos e
  posteriormente identificado e removido pelo responsável.
- O teste ampliado apresentou erro de compilação por `NoSuchMethodException`.
- A correção mínima foi declarar a exceção na assinatura do método de teste.
- A compilação e as execuções posteriores foram aprovadas segundo os logs
  manuais e os relatórios Surefire.
- Foram observados avisos de compatibilidade futura relacionados a Mockito,
  Byte Buddy e Lombok.
- O contexto de teste patrimonial exibiu aviso de senha temporária gerada pelo
  Spring Security; o valor não foi registrado neste documento.

## 10. Situação da auditoria

- Achados 01 a 04: anteriormente integrados à `main`, com regressões aprovadas
  conforme os registros disponíveis.
- Achado 05: homologação técnica aprovada no escopo testado, aguardando revisão
  final e integração à `main`.
- Achado 06: permanece fora do escopo.
- Achados 07 a 23: não são declarados concluídos sem evidência própria.

## 11. Procedimento de reprodução

Pré-condições:

- Container autorizado `rpmont-mysql-homolog` em execução.
- Publicação exclusiva em `127.0.0.1:3307`.
- Catálogo `rpmont_homologacao`.
- Scripts aplicados na ordem `000`, `001`, `002`, `003`.
- Perfil `homolog` e `ddl-auto=validate`.
- Execução sequencial das integrações MySQL.
- Nenhuma conexão de produção ou SMTP real.

Variáveis necessárias, sem registrar valores:

- `RPMONT_HOMOLOG_DB_PASSWORD`.
- `RPMONT_HOMOLOG_JWT_SECRET`.
- `RPMONT_SAIDA_MYSQL_USUARIO`.
- `RPMONT_SAIDA_MYSQL_SENHA`.

Achado 05 MySQL:

```bash
./mvnw -Dtest='FenoRacaoSaidaMySqlIntegracaoTest' \
  -Drpmont.saida.mysql.habilitado=true test
```

Schema feno/ração:

```bash
./mvnw -Dtest='FenoRacaoEsquemaMySqlTest' test
```

As aspas simples devem ser preservadas nos argumentos Maven que contenham
`!`, especialmente em seletores Surefire com exclusões.

As demais integrações MySQL devem ser executadas individualmente, verificando
o contexto de homologação antes de cada execução:

```bash
./mvnw -Dtest='MovimentacaoMaterialMySqlIntegracaoTest' test
./mvnw -Dtest='PatrimonioHttpSegurancaIntegracaoTest' test
./mvnw -Dtest='RecuperacaoSenhaIntegracaoTest' test
./mvnw -Dtest='JwtBloqueioMySqlIntegracaoTest' test
./mvnw -Dtest='JwtCredencialVersaoMySqlIntegracaoTest' test
```

Os comandos acima são documentação de reprodução. Não foram executados na
criação deste documento.

## 12. Próximas etapas

1. Revisar integralmente este documento.
2. Revisar o diff completo da branch em relação à `main`.
3. Verificar os arquivos autorizados.
4. Verificar divergências em relação a `origin/main`.
5. Realizar commit controlado, mediante autorização.
6. Realizar push da branch, mediante autorização.
7. Criar ou atualizar o pull request.
8. Revisar o pull request.
9. Integrar à `main` somente mediante autorização explícita.
10. Sincronizar os demais computadores.
11. Iniciar o Achado 06 somente após o encerramento formal do Achado 05.

## 13. Limitações e riscos

- Os horários da cronologia são provenientes dos logs manuais informados pelo
  responsável; os quantitativos e resultados sem falha foram confrontados com
  os arquivos Surefire locais.
- A limpeza final das sete tabelas foi informada manualmente e não foi
  repetida nesta etapa.
- A cobertura MySQL depende do ambiente local autorizado e não constitui
  certificação de produção.
- A estrutura SQL é mínima para os achados testados e não é uma migração geral
  da aplicação.
- O rollback testado cobre a atomicidade de uma saída física no ponto de falha
  escolhido, não todos os caminhos de exceção possíveis.
- Avisos de compatibilidade futura de bibliotecas permanecem como risco de
  manutenção, sem impacto registrado nas execuções homologadas.

## 14. Estado final desta documentação

Nenhum teste, Maven, SQL, banco, Docker, staging, commit, push, pull, merge ou
troca de branch foi realizado durante a criação deste documento.

O estado esperado após a criação é:

- Um arquivo Java de teste modificado.
- Dois scripts SQL novos preservados.
- Este documento Markdown novo.
