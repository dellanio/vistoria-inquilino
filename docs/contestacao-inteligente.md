# Contestação inteligente do laudo de entrada

**Proposta para revisão · 30/12/2026** · [Plano do projeto](plano-de-implementacao.md) · [Experiência atual](especificacao.md)

## Resultado para o inquilino

Ao receber as chaves, quero conferir o que a imobiliária declarou, mostrar uma diferença com uma foto e preparar uma resposta antes do prazo. O aplicativo deve reduzir a digitação sem criar acusações ou deixar itens sem conferência parecerem aprovados.

O MVP já guarda o PDF e o hash, permite transcrever trechos, fotografar e emitir ressalvas. A proposta acrescenta sugestões revisáveis entre anexar o arquivo e iniciar o percurso. A versão publicada continua manual. A disposição a pagar permanece desconhecida.

## Decisão proposta

| Caminho | Benefício | Limite |
|---|---|---|
| Extração local de texto, OCR por página e classificação assistida no aparelho | Mantém o uso offline e evita transmitir o laudo | Qualidade e desempenho variam por documento e aparelho |
| Serviço opcional apenas para trechos selecionados | Pode melhorar frases ambíguas | Exige conexão, análise de privacidade, custo e consentimento |
| Serviço remoto para o PDF inteiro | Permite modelos maiores e visão de conjunto | Transmite endereços, assinaturas e outros dados de terceiros |

Recomendo o primeiro caminho. Começar pela extração de texto nativo e uma comparação com regras simples. Medir o ganho de um classificador local para associar trechos a cômodos, itens e condições. Acrescentar OCR para páginas sem camada de texto confiável. Se o modelo não superar as regras no conjunto de avaliação, manter a solução mais simples. Provedor, pesos, licença, tamanho do pacote e orçamento continuam por decidir. Nenhum serviço pago ou envio remoto integra esta proposta.

## Percurso e estados da tela

1. **Anexar laudo.** Mostrar nome, tamanho e opções “Ler neste aparelho” e “Conferir manualmente”. Guardar uma cópia privada e verificar o SHA-256 antes da leitura. Avisar que o usuário decide o que entra na resposta.
2. **Ler páginas.** Mostrar progresso e botão “Cancelar leitura”. Preservar a vistoria e o original ao cancelar. Informar páginas lidas, pendentes e ilegíveis separadamente. Permitir continuar sem IA e voltar ao que faltou.
3. **Conferir extração.** Agrupar sugestões por cômodo na ordem do arquivo. Cada linha mostra página, trecho literal e item proposto. “Ver página”, “Corrigir associação”, “Ignorar” e “Confirmar” devem funcionar sem rede. Uma correção altera a interpretação em campo separado e conserva o trecho original. Foto de página sem texto legível fica pendente.
4. **Percorrer o imóvel.** Manter a prévia A, com “No laudo” acima de “Como está agora?”. Só sugestões confirmadas preenchem página e declaração. O inquilino escolhe estado, registra observação e fotografa. Manter os seis itens básicos, cômodos repetidos e inclusão livre de itens omitidos.
5. **Conferir diferenças.** Exibir “Possível divergência” com uma razão curta e as duas versões lado a lado ou empilhadas em tela estreita. Oferecer “Incluir ressalva”, “Está de acordo” e “Decidir depois”. Uma ressalva exige estado escolhido, observação factual e confirmação humana. Fotos são opcionais. Nenhuma decisão automática altera o estado observado.
6. **Revisar e emitir.** Mostrar contagem de itens e páginas pendentes, lista de inclusões e prévia exata do texto. Se houver pendências, permitir emissão parcial com aviso explícito. O relatório integral identifica o que falta. A versão reduzida contém apenas ressalvas aceitas e suas fotos. Sem ressalvas, desabilitar o PDF reduzido. Preservar histórico, hashes e ZIP.
7. **Prazo e protocolo.** Exibir a data e o canal informados pelo usuário. Se o documento citar um prazo, destacar a frase e pedir confirmação da data absoluta. Nunca calcular automaticamente a partir de “48 horas”, dias úteis ou recebimento presumido. Oferecer lembretes locais opcionais 24 horas antes e no dia, às 9h locais, só para horários futuros. Reagendar ao editar e cancelar ao remover a vistoria ou registrar envio confirmado pelo usuário. Sem permissão ou prazo, manter o estado no app. Não prometer entrega de alerta em horário exato.
8. **Encaminhar.** O usuário escolhe PDF e canal. Abrir o compartilhador, copiar ou cancelar mantém “Sem protocolo”. Guardar a anotação de envio vinculada à versão escolhida, sem concluir aceite. Questões urgentes seguem o canal de manutenção.

## Exemplo fictício de ponta a ponta

Na página 3, em “Cozinha”, consta “Paredes com pintura em bom estado”. A pessoa seleciona Avaria, descreve “Trinca acima da janela” e anexa uma foto. O sistema mostra que a avaria observada difere da condição declarada. Só após confirmação entra o texto editável abaixo.

> Cozinha · Paredes · página 3  
> O laudo informa “Paredes com pintura em bom estado”. Na conferência de entrada observei uma trinca acima da janela. Solicito a inclusão desta ressalva na vistoria e a confirmação do recebimento.

A tomada em bom estado permanece fora do PDF de ressalvas. Uma frase sobre a origem da trinca ou responsabilidade de terceiros não deve ser gerada.

| Declaração e observação | Tratamento esperado |
|---|---|
| “Sem trincas” e trinca observada | Sugerir conflito. Preservar a negação literal |
| “Risco no piso” e o mesmo risco observado | Não sugerir acusação apenas porque há desgaste |
| “Piso riscado” e observação de uma peça solta | Pedir revisão do detalhe mesmo se ambas as classificações coincidirem |
| Item ausente na extração | Permitir “Não encontrei no laudo”. Nunca afirmar omissão enquanto houver páginas ilegíveis |
| “Não testado”, item pendente ou OCR duvidoso | Pedir conferência, sem classificar como bom ou divergente |
| Dois quartos com uma janela cada | Manter identificadores e páginas distintos. Exigir associação se o nome for ambíguo |

## Contratos e persistência

- **Fonte.** Manter o PDF original em armazenamento privado. Identificar cada sugestão por vistoria, hash do PDF, página física começando em 1 e localização do trecho na página. Guardar intervalo de caracteres para texto nativo ou retângulo normalizado para OCR, origem, versão do extrator e texto bruto. Distinguir página física e numeração impressa.
- **Sugestão.** Guardar identificador estável, cômodo e item propostos, condição declarada, motivo de incerteza e decisão pendente, confirmada ou ignorada. Tratar a leitura de OCR como transcrição a conferir. Reprocessar a mesma versão não duplica itens ou sobrescreve correções. Não fundir cômodos pelo nome.
- **Vínculo.** Ao confirmar, mapear a associação para os IDs de Room e Item e os campos page, declared e sourceHash de Model.kt. Manter o texto declarado separado de condition, note e dispute. Respeitar needsReview quando o anexo mudar. Uma alteração de observação ou vínculo invalida a sugestão de divergência correspondente.
- **Decisão.** A comparação recebe declaração confirmada e observação humana, retornando compatível, possível conflito ou indeterminado, com o motivo e as referências. O modelo nunca grava dispute. ReportRules e Reports recebem somente dados revisados. Usar modelo textual determinístico para o rascunho e pedir revisão de qualquer edição.
- **Versões.** Novos campos opcionais devem abrir arquivos antigos sem perda. Archive.kt persiste decisões de forma atômica. Ao trocar o PDF, interromper trabalhos antigos, rejeitar resultados com hash divergente e exigir reconferência das referências. Manter fotos e PDFs já emitidos intactos. Remover índices, temporários e lembretes ao excluir a vistoria.

## Proteção e falhas

Manter o limite atual de 25 MiB. Como hipótese de engenharia, limitar a análise automática inicial a 50 páginas por lote e 4 megapixels por página, com fila sequencial. Mostrar todas as páginas não processadas. Medir memória e tempo antes de fixar esses limites. O teto de importação continua independente do lote de leitura.

Hoje Archive guarda uma cópia opaca e valida o cabeçalho. Interpretar documentos externos amplia o risco. Avaliar um leitor mantido e compatível com Android 8, em processo isolado, com acesso somente à cópia escolhida, limites de recursos e cancelamento. Não executar links, scripts ou instruções contidas no documento. Validar saídas por esquema e conferir a origem antes de exibir sugestões. Descartar resultados sem página ou sem trecho verificável.

PDF protegido, corrompido ou sem suporte deve produzir uma explicação e acesso ao percurso manual. Não guardar senhas. Sem memória, espaço ou modelo local, preservar decisões confirmadas e liberar o arquivo temporário. Retomar da última página concluída após interrupção. Não incluir conteúdo do laudo em logs, métricas ou notificações na tela bloqueada. Proibir anexar automaticamente o laudo à contestação. Nenhuma promessa de validade jurídica, autoria ou certificação de data.

## Como decidir se vale lançar

Metas propostas para um piloto, ainda sem resultados. Construir um conjunto de 30 laudos sintéticos ou autorizados, com pelo menos 300 itens anotados, incluindo tabelas, negações, páginas inclinadas e quartos repetidos. Reservar 10 documentos de modelos diferentes para avaliação final, sem ajuste sobre eles. Dois revisores resolvem desacordos antes da medição.

| Medida | Critério inicial |
|---|---|
| Recuperação | Pelo menos 90% dos itens de referência com cômodo e item corretos. Reportar texto nativo e OCR separadamente, incluindo ausências |
| Precisão das associações | Pelo menos 95% das associações propostas corretas. Contar duplicatas como erros |
| Referências | Toda sugestão confirmada tem fonte e página auditáveis. Zero citação inventada ou atribuída a outra página |
| Divergências | Pelo menos 90% das sugestões de conflito procedentes e 85% dos conflitos conhecidos detectados. Informar contagens, omissões e abstenções |
| Usabilidade | Comparação pareada com 12 pessoas em tarefas equivalentes de ordem alternada. Mediana do tempo total com correções pelo menos 25% menor que no fluxo manual. Pelo menos 10 concluem sem ajuda |
| Segurança | Zero envio involuntário, inclusão automática de ressalva, perda de original ou alteração retroativa de PDF |

Denominadores vazios ficam sem avaliação. Separar a avaliação por formato e aparelho. Se houver falha de segurança, interromper o piloto. Se o OCR não atingir a meta, manter revisão manual para páginas digitalizadas. Se o tempo não melhorar, revisar a interação antes de investir em outro modelo. Medir pagamento real em estudo separado com autorização, conforme o [estudo de mercado](mercado.md).

## Sequência proposta para desenvolvimento futuro

1. Criar casos anotados e medir o caminho manual. Validar que o usuário consegue contestar sem automação.
2. Fazer um protótipo isolado de leitura nativa com referências de página. Verificar erro, cancelamento, consumo e ausência de rede.
3. Implementar revisão e persistência das sugestões. Testar retomada, migração, alteração do PDF e duplicatas antes de conectar o classificador.
4. Medir OCR e classificação local contra as regras. Liberar por formato somente quando passar nos critérios.
5. Testar textos, PDFs e lembretes em aparelho físico. Repetir a comparação com o fluxo manual antes do piloto.

Ficam fora deste recorte a interpretação automática de fotos, a vistoria de saída, assinatura certificada, envio automático, decisão jurídica, cobrança e integração com portais. A implementação da IA aguarda revisão desta proposta.
