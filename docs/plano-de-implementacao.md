# Plano de implementação do Conferir imóvel

**Objetivo** — do imóvel vazio ao registro revisável, com câmera, ressalvas e relatórios offline.

**Arquitetura** — atividade Compose e ViewModel. Arquivos privados por vistoria. Operações de disco serializadas. Regras sem dependência do Android e gerador de relatórios separado.

**Pilha** — Kotlin, Compose, Material 3, CameraX, Kotlinx Serialization, interoperabilidade Java para regras verificáveis em JVM, JUnit 4 e AndroidX Test.

**Especificação** — [Conferência de entrada](especificacao.md).

## Restrições

API mínima 26, alvo 37. PT-BR. Sem permissões de rede, galeria ou localização. Sem cobrança. Fonte principal 18 sp, alvos de 48 dp, contraste mínimo 4,5 para texto. Código em `app/src/main/java/br/com/conferirimovel/`, testes no mesmo pacote sob `app/src/test/java/` e `app/src/androidTest/java/`. Nunca incluir originais reais nos testes.

## Pontos de revisão

1. Uma data inválida ou desconhecida não pode virar um vencimento inventado.
2. Um item sem resposta nunca vira bom. Uma ressalva sem descrição precisa de correção.
3. Um PDF recebido não deve entrar no documento de ressalvas ou ser enviado por engano.
4. Texto longo, fotos em retrato e arquivos modificados exigem testes de exportação.
5. Cancelar o compartilhamento não pode registrar envio. Editar um item não altera uma versão já emitida.

## Etapas de execução

### 1. Regras e base de compilação

- [ ] Escrever `ReportRulesTest.java` para datas inclusive 29/02, ressalva vazia, integridade, seleção de itens e mensagem. Confirmar falha antes de implementar.
- [x] Criar `ReportRules.java` com validação de prazo, seleção por tipo de documento, descrição de ressalva e hash de fluxo. Montar projeto Gradle com versões fixas.
- [x] Executar `./gradlew :app:testDebugUnitTest`. Aceitar somente com todos os testes verdes. Revisar arquivos privados antes de abrir o PR.

### 2. Acervo e integridade

- [x] Escrever testes instrumentados em `InspectionTest.kt` para item pendente, reabertura, original alterado, PDF recebido e exclusão.
- [x] Implementar `Model.kt` e `Archive.kt`. Cada inspeção tem ID gerado internamente, anexos e edições de relatório. Validar tamanho antes de armazenar, preservar dados anteriores se uma cópia falhar.
- [ ] Exercitar em API 26 e 37. Conferir que não há perda de originais ao pausar e reabrir.

### 3. Relatórios e interface A

- [x] Testar que somente divergências entram no documento reduzido e que o arquivo emitido continua verificável após edição.
- [x] Criar `Reports.kt` com PDF paginado, assinaturas, histórico e ZIP. `InspectionViewModel.kt` coordena a gravação e os efeitos. `MainActivity.kt`, `Screens.kt` e `Camera.kt` implementam o percurso aprovado.
- [ ] Conferir negativa de câmera, anexos, navegação de volta, tela estreita, rótulos, tema escuro e compartilhamento cancelado. Nenhum desses eventos declara recebimento.

### 4. Verificação para piloto

- [ ] Executar `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintRelease` e `./gradlew :app:connectedDebugAndroidTest` em emulador. Conferir manualmente o ZIP e o PDF com fotos em orientação variada. Guardar capturas reais de dados fictícios.
- [ ] Conferir permissões do manifesto mesclado, dependências, scanner de segredos e `git status --short --ignored`. Chaves e credenciais ficam fora. Um PR por fase. Não publicar binários ou ativar faturamento sem aprovação.
