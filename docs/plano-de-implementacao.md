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

**30/12/2026 · Homologação parcial.** A [versão de teste .3](https://github.com/dellanio/vistoria-inquilino/releases/tag/v0.1.0-teste.3) inclui o [MVP](https://github.com/dellanio/vistoria-inquilino/pull/2) e o [ajuste de contraste](https://github.com/dellanio/vistoria-inquilino/pull/10). Esta rodada amplia testes e documentação. O aplicativo publicado continua com conferência manual.

### 1. Regras e compilação

- [x] Fixar versões no Gradle e implementar ReportRules.java e ReportRulesTest.java. Cobrir datas, ressalvas, seleção de itens, integridade e mensagem.
- [x] Compilar o APK de teste, executar testes JVM e lint de release no GitHub Actions.

### 2. Acervo e integridade

- [x] Implementar Model.kt e Archive.kt com dados privados por vistoria, originais, anexos e edições de relatório.
- [x] Exercitar reabertura, item pendente, arquivo alterado, PDF recebido e exclusão em emuladores.
- [x] Adicionar testes para reabrir dois quartos com 12 fotos sintéticas, comparar originais com o ZIP e abrir as páginas do PDF. Verificar também a preservação do anexo após recusar um PDF acima de 25 MiB e a interrupção do ZIP diante de uma foto ausente.
- [ ] Confirmar persistência com câmera real, alternância de aplicativo e reinício em modo avião (H01 e H02).

### 3. Relatórios e interface A

- [x] Implementar a conferência com o trecho do laudo em destaque, câmera e anotações em Compose. Coordenar gravação e efeitos no InspectionViewModel.
- [x] Gerar PDF completo e de ressalvas, espaços de assinatura, histórico e ZIP em Reports.kt. Testar seleção de divergências e integridade da versão emitida após edição.
- [x] Ajustar a barra de status no Android 17 e coletar capturas com dados fictícios.
- [ ] Inspecionar orientação das fotos, paginação, acentuação e assinaturas em leitor externo. Conferir cancelamento de compartilhamento e hashes após extração (H03–H05).
- [ ] Validar tela estreita, navegação de volta, TalkBack, foco, contraste e fonte ampliada nos dois temas (H06).

### 4. Verificação para piloto

| Evidência | JVM | Android 8 (API 26) | Android 17 (API 37) |
|---|---:|---:|---:|
| [Build publicado .3](https://github.com/dellanio/vistoria-inquilino/actions/runs/52420334187) | 10/10 | 17/17 | 17/17 |
| [Testes ampliados em e7e54a5](https://github.com/dellanio/vistoria-inquilino/actions/runs/52766886707) | 10/10 | 20/20 | 20/20 |

- [x] Conferir o APK público de teste contra o SHA-256 publicado, `3668525b336eb5855d5d836ab7cda508702fdf5fcd0c3b8465f81b2246279393`. Manifesto com câmera, sem internet, localização ou leitura da galeria.
- [x] Preparar [dois cenários, gabarito e ficha de observação](piloto.md). Usar apenas material fictício.
- [ ] Executar o [roteiro técnico](validacao.md) e registrar H01–H06 com aparelho, versão, evidência e defeitos. Abrir páginas no emulador não confirma a legibilidade das fotos.
- [ ] Revisar dependências, 12 avisos de lint e arquivos ignorados. Executar scanner de segredos no histórico. Manter chaves e diretórios de agentes fora do Git.
- [ ] Com o fluxo técnico aprovado, conduzir o piloto com 12 participantes. Medir conclusão sem ajuda, tempo, divergências encontradas, falsos positivos e interesse em pagar. Registrar intenção separadamente de compra efetiva.
- [ ] Decidir avanço com base nos resultados. Corrigir e repetir qualquer caso com perda de dados, envio indevido ou documento incorreto antes de ampliar o piloto. Assinatura de produção, distribuição comercial e faturamento exigem decisão própria.

### 5. Contestação inteligente

- [x] Documentar a [proposta de IA](contestacao-inteligente.md) com alternativas, riscos, critérios de aceite e sequência de implementação. A [pesquisa de mercado](mercado.md) orienta a hipótese de valor.
- [ ] Revisar o processamento local proposto e medir a linha de base manual. Separar laudos de avaliação com autorização e dados anonimizados ou fictícios.
- [ ] Prototipar extração com página e trecho verificáveis. Comparar regras, OCR e classificação local com o gabarito. Exigir confirmação humana e preservar o percurso manual.
- [ ] Aprovar privacidade, desempenho, precisão e ganho no piloto antes de disponibilizar sugestões. Vistoria de saída, comparação lado a lado, vídeos e carimbo independente seguem para fases posteriores.
