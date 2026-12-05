# Auditoria RPMont — Acompanhamento dos 23 Achados

## 1. Finalidade

Este documento centraliza o acompanhamento da auditoria dos 23 achados
originais preservados em `AUDITORIA-ACHADOS-ORIGINAIS.md`.

Os títulos e as prioridades abaixo reproduzem o inventário original. Situações
posteriores somente são registradas quando há evidência local ou informação
manual explicitamente identificada.

## 2. Estado de encerramento do Achado 05

O estado Git foi confirmado antes da criação deste documento:

- Branch: `main`.
- HEAD: `3b3c9f3c3b11505699d3f0762fc163e12f46707a`.
- `main` local e `origin/main`: sincronizadas.
- Divergência: `0 0`.
- Working tree: limpa.
- Pull Request: nº 5, integrado e encerrado.

O Achado 05 foi integrado em 05/12/2026:

- Homologação: 04/12/2026.
- Commit de homologação: `c8fd0bf`.
- Commit do merge: `3b3c9f3`.
- Pull Request: nº 5.
- Testes distintos aprovados: 538.
- Falhas: 0.
- Erros: 0.
- Ignorados: 0.
- Arquivos integrados no PR: 9.
- Linhas adicionadas: 2.755.
- Regressão dos Achados 01 a 04: aprovada conforme evidências manuais e
  relatórios disponíveis.
- Sete tabelas de homologação: verificadas manualmente com zero registros.
- Rollback transacional: comprovado no cenário controlado do teste MySQL.

Esses últimos resultados de homologação e limpeza são evidências manuais
fornecidas pelo responsável; não foram novas execuções realizadas pelo Codex
durante a criação deste documento.

## 3. Controle dos achados

| Nº | Título original | Prioridade original | Situação atual | Evidências disponíveis | PR | Pendências |
|---:|---|---|---|---|---|---|
| 01 | IDOR e ausência de isolamento nas movimentações patrimoniais | ALTA | Integrado à `main`; regressão aprovada | Testes unitários, controller, HTTP e MySQL patrimonial | #2 | Nenhuma pendência de integração registrada; manter regressão |
| 02 | Limite de tentativas de recuperação de senha é revertido pela transação | ALTA | Integrado à `main`; regressão aprovada | Testes unitários, transacionais e integração MySQL | #2 | Nenhuma pendência de integração registrada; manter regressão |
| 03 | Administrador bloqueado continua autorizado com JWT existente | ALTA | Integrado à `main`; regressão aprovada | Testes de filtro, HTTP e integração MySQL JWT | #3 | Nenhuma pendência de integração registrada; manter regressão |
| 04 | Troca de senha não revoga sessões existentes | ALTA | Integrado à `main`; regressão aprovada | Testes de serviço, JWT HTTP e integração MySQL de versão de credencial | #4 | Nenhuma pendência de integração registrada; manter regressão |
| 05 | Saídas de feno/ração ignoram restrições de setor | ALTA | Encerrado tecnicamente e integrado à `main` | 538 testes distintos; 11 testes MySQL do Achado 05; PR #5; rollback controlado; limpeza manual das sete tabelas | #5 | Homologação geral e implantação em produção permanecem pendentes |
| 06 | Atualizações de estoque sem controle explícito de concorrência | ALTA | Próximo achado; não iniciado | Registro histórico classificado como Risco | — | Definir escopo, testes e autorização específica; não iniciar nesta etapa |
| 07 | Comandos de estoque sem idempotência | ALTA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Análise e implementação próprias, mediante autorização |
| 08 | Aprovação de transferência contradiz o mapeamento JPA | ALTA | Pendente; execução histórica pendente | Registro histórico classificado como Comprovado; execução pendente | — | Reproduzir e revisar o fluxo de transferência |
| 09 | Edição genérica contorna controles de conferência e histórico de transferência | ALTA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Análise e testes específicos |
| 10 | Edição de usuário permite alterar unidade sem validar o destino | ALTA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Análise e testes específicos |
| 11 | Política de senhas fraca e inconsistente | ALTA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Análise e testes específicos |
| 12 | JWT persistido em armazenamento acessível ao JavaScript | MÉDIA | Pendente; sem encerramento | Registro histórico classificado como Risco | — | Revisar arquitetura do cliente e política de sessão |
| 13 | Transporte HTTP permitido e configurado no cliente local | ALTA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Revisar configuração de transporte e implantação |
| 14 | Perfil local ativo por padrão e segredos literais no arquivo local | ALTA | Pendente; exposição não demonstrada no registro original | Registro histórico classificado como Comprovado; exposição não demonstrada | — | Verificar configuração e histórico de exposição |
| 15 | Inicialização registra parte da credencial SMTP | ALTA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Revisar logs e tratamento de credenciais |
| 16 | Conexão JDBC exige criptografia sem exigir identidade do servidor | MÉDIA | Pendente; sem encerramento | Registro histórico classificado como Risco | — | Revisar configuração TLS/JDBC |
| 17 | DTOs de usuários não refletem as restrições das entidades | MÉDIA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Revisar validação de entrada e testes |
| 18 | Unicidade de usuários e lotes depende de verificações prévias | MÉDIA | Pendente; sem encerramento | Registro histórico classificado como Risco | — | Avaliar restrições e concorrência; não antecipar Achado 06 |
| 19 | Listagens e relatórios sem limites de volume | MÉDIA | Pendente; sem encerramento | Registro histórico classificado como Risco | — | Avaliar limites, paginação e impacto operacional |
| 20 | Interface mantém sessão e permissões antigas após expiração ou alteração administrativa | MÉDIA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Revisar ciclo de sessão no cliente |
| 21 | Configuração de backup Android não exclui explicitamente dados de sessão | MÉDIA | Pendente; sem encerramento | Registro histórico classificado como Risco | — | Revisar configuração Android e política de armazenamento |
| 22 | Cobertura automatizada insuficiente para os fluxos críticos | MÉDIA | Parcialmente atendido pelos testes dos Achados 01 a 05; não encerrado | Regressões e integrações registradas para os achados tratados | — | Avaliar cobertura dos Achados 06 a 23 |
| 23 | Regras de autorização duplicadas e identificadores organizacionais inconsistentes | BAIXA | Pendente; sem encerramento | Registro histórico classificado como Comprovado | — | Revisar centralização e normalização das regras |

Os status “Integrado” dos Achados 01 a 04 e 05 são baseados no histórico Git
local e nas evidências documentadas. Eles não significam certificação de
produção.

## 4. Escopo original do Achado 06

Título: **Atualizações de estoque sem controle explícito de concorrência**.

Prioridade original: **ALTA**.

Classificação original: **Risco**.

O registro original descreve fluxos que leem o saldo, calculam o novo valor em
memória e gravam o resultado sem `@Version`, `@Lock` ou atualização condicional
de saldo nos caminhos apontados. O Achado 06 não foi iniciado, implementado ou
alterado por este documento.

## 5. Progresso geral

- Achados integrados: 5 de 23.
- Percentual: 21,74%.
- Achados restantes: 18.
- Próximo achado: 06.

## 6. Continuidade da auditoria

- A auditoria será conduzida exclusivamente neste notebook até sua conclusão.
- Cada achado terá uma branch específica.
- Evidências e decisões deverão ser versionadas.
- Testes de regressão deverão ser realizados antes das integrações.
- Nenhum merge ocorrerá sem autorização explícita.
- A homologação geral permanece pendente.
- A implantação em produção permanece pendente.
- O Achado 06 somente poderá começar após o encerramento formal do Achado 05
  e autorização própria.

## 7. Ocorrências resolvidas em 05/12/2026

Conforme informação manual fornecida pelo responsável:

- Problema de permissão SSH da conta secundária.
- Configuração da conta principal do GitHub.
- Push aprovado.
- Merge do Pull Request nº 5 aprovado.
- Colagem acidental no Git Bash.
- Identificação e remoção individual de arquivo vazio não rastreado.
- Verificação posterior do Git sem alterações pendentes.
- Verificação posterior do MySQL com sete tabelas vazias.

Nenhuma credencial, e-mail pessoal, token ou conteúdo de chave SSH é registrado
neste documento.

## 8. Limitações

- As evidências de homologação e limpeza do Achado 05 foram fornecidas pelo
  responsável e são distinguidas das operações realizadas pelo Codex.
- Os status dos Achados 06 a 23 permanecem pendentes, mesmo quando o registro
  histórico os classifica como comprovados ou riscos.
- A integração à `main` não equivale à implantação em produção.
- A cobertura de 538 testes não constitui cobertura completa dos 23 achados.
- O rollback comprovado cobre o cenário controlado documentado, não todos os
  modos de falha possíveis.

## 9. Próximas etapas

1. Iniciar somente a preparação autorizada do Achado 06.
2. Criar branch específica para o Achado 06.
3. Definir testes e evidências antes de alterar código.
4. Executar regressão antes de qualquer integração.
5. Revisar o pull request correspondente.
6. Integrar somente mediante autorização explícita.
