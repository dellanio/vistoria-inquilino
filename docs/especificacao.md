# Conferência de entrada para inquilinos

Especificação de 28 de dezembro de 2026 · Android · versão de avaliação 0.1.0

## Resultado esperado

Ao receber as chaves, uma pessoa com celular Android, internet instável e pouco tempo deve conseguir descrever uma divergência, guardar o original e levar o texto e as fotos ao canal exigido pela imobiliária. Quem alugou direto deve fazer o mesmo percurso sem laudo prévio. Um pequeno proprietário pode acompanhar e assinar no papel. O aplicativo mantém os registros no aparelho.

Exemplo fictício para testar o fluxo

> Cozinha · Paredes · pág. 3  
> O laudo menciona “pintura em bom estado”.  
> Encontrei uma trinca ao lado da janela.  
> Solicito o registro desta ressalva na vistoria de entrada.

Não afirmar que o locatário causou o dano, que a imobiliária é responsável, que uma contestação foi aceita ou que o material tem validade probatória garantida.

## Alternativas e decisão

1. Só checklist e PDF. Menor esforço. Atende locação direta, com várias opções gratuitas equivalentes no mercado.
2. **Percurso guiado e ressalvas manuais.** Inclui o checklist. Acrescenta transcrição do trecho, referência, observação, fotos e texto copiável. Funciona com qualquer canal e permite testar se as pessoas conseguem contestar. Exige algum trabalho de digitação. É a decisão inicial proposta.
3. Extração e confronto automáticos. Valor potencial para laudos extensos. Exige corpus autorizado, tratamento de PDF escaneado, medição de omissões e consentimento para qualquer transmissão. Depende da validação da etapa anterior.

Nome técnico `vistoria-inquilino`. Nome de trabalho visível **Conferir imóvel**. Há produto de nome semelhante na loja. Prévia A aprovada, conferência guiada com texto primeiro e foto junto à observação. A escolha de marca e a pesquisa no INPI antecedem o lançamento. Nenhum dado de locação real nos exemplos.

## Percurso funcional

- **Início.** Criar ou retomar vistorias locais. Informar um identificador livre do imóvel. Evitar pedir CPF, telefone e dados bancários. Permitir apagar uma vistoria e o respectivo acervo interno com confirmação. Avisar que a desinstalação apaga os registros privados.
- **Referência opcional.** Anexar um PDF pelo seletor do sistema, manter cópia privada e resumo SHA-256. Limite de 25 MiB e verificação inicial do cabeçalho. Nenhuma inferência sobre o conteúdo. Para leitura, o usuário pode abrir sua via no leitor escolhido. Permitir conferência por texto sem arquivo. Anotar data limite local e canal quando conhecidos. Campo vazio significa prazo desconhecido. Mostrar vencido sem impedir exportação.
- **Percurso.** Criar e nomear cômodos, inclusive mais de um quarto. Sugerir paredes, pisos, tomadas, janelas, louças e eletrodomésticos. Permitir itens livres, por exemplo chaves, hidrômetro e rodapés. Cada item começa pendente. Escolha explícita entre bom, desgaste, avaria, não se aplica. Um item pendente deve aparecer como não conferido. Não marcar o restante como bom por conveniência.
- **Registro.** Por item, texto declarado e página opcionais, estado observado, nota e fotos. Distinguir uma avaria de uma divergência. Permitir omissões do laudo. Uma ressalva requer observação factual. Uma avaria não gera automaticamente uma acusação. Salvar localmente a cada confirmação e ao incorporar fotos. Voltar sem salvar alterações textuais pede confirmação. Ao reabrir, manter os registros confirmados.
- **Câmera.** Solicitar acesso no ato de fotografar. Manter a vistoria por texto se houver recusa. Preservar JPEG original, data e hora com fuso do aparelho, vínculo com o item e SHA-256. Exibir miniaturas na orientação correta. Armazenar várias imagens por item. Permitir excluir enganos com confirmação.
- **Revisão.** Exibir progresso e pendências. Distinguir relatório integral e PDF somente de ressalvas. Copiar texto por item para portais. Preparar mensagem para e-mail e WhatsApp por meio do compartilhamento do Android, com destinatário e confirmação sob controle do usuário. O app não promete que o destinatário externo aceitará os dois tipos de conteúdo.
- **Saída.** PDF paginado com identificação informada, data de emissão, situação e observações por item, fotos legendadas, referências de integridade e espaços de assinatura de duas partes. Destacar pendências. Exportar opcionalmente um ZIP com PDF, originais e relação de hashes, sob aviso de que o arquivo contém dados pessoais. Garantir edição posterior sem alterar cópias já exportadas.
- **Acompanhamento.** Guardar cópia local imutável de cada PDF emitido, vinculada ao hash e horário de geração. Para cada versão aceitar uma nota manual com data, canal e protocolo ou referência ao comprovante. Não regenerar PDF antigo a partir dos dados atuais. Avisar que compartilhar não confirma entrega. Comunicações urgentes de manutenção seguem o canal de reparos sem esperar o relatório.

## Limites da primeira entrega

Sem cobrança, publicidade, login, sincronização, envio automático, armazenamento em servidor, localização, análise de imagens, OCR, gestão de aluguel, vídeo, assinatura eletrônica certificada ou parecer jurídico. Sem envio à loja. Exibir o prazo no app. Notificações agendadas, comprovantes anexados, importação de backup, saída com comparação orientada e carimbo de tempo independente ficam para evolução.

## Dados, privacidade e arquitetura

Kotlin, Jetpack Compose e Material 3. Android 8.0+ (API 26) por decisão do projeto. Compilação e alvo em API 37. Aplicação de uma atividade com estado mantido por ViewModel. Separar regras e geração de textos da câmera, persistência e composição do PDF. Identificadores internos aleatórios. Dados por vistoria em armazenamento privado, gravação atômica versionada e serializada. Salvar imagens como arquivos, nunca como bitmaps na navegação. Fazer leitura, hash e exportação fora da thread principal. Excluir backups automáticos e migração de dados sensíveis.

Conferir o hash dos anexos antes de exportar. Se o arquivo sumir ou mudar, informar qual anexo impediu a operação. A hora pode estar errada. Um hash conhecido permite verificar alterações nos bytes. Não autentica a pessoa ou a data da captura. Não incluir o hash final do PDF no próprio PDF. Relacioná-lo no manifesto externo. URLs temporárias com leitura limitada ao PDF escolhido, sem expor o diretório privado. Excluir temporários obsoletos. Arquivos salvos ou enviados para fora do app permanecem sob controle do destinatário.

## Critérios de aceite e testes

| Etapa | Cenário de aceite |
|---|---|
| Pesquisa e definição | Fontes e hipóteses separadas. Verificar que o caso de aluguel direto e o de imobiliária têm saída utilizável. |
| Base Android e regras | Testes de estado inicial, data limite local, observação obrigatória, omissão de item, integridade e texto por item. Compilar no alvo declarado. |
| Percurso e câmera | Em modo avião, criar cozinha, registrar uma trinca com foto e uma tomada boa. Reabrir, conferir a foto e a pendência dos demais itens. Negar câmera mantém edição por texto. |
| Relatório e canal | Conferir PDF longo e ZIP, recalcular hashes, confirmar ausência de perda de texto e de imagens invertidas. Texto de ressalvas sem a tomada. Cancelar o compartilhamento não cria protocolo. |
| Qualidade | Testar tema claro e escuro, fonte ampliada, largura de 320–412 dp, rotação, processo recriado, espaço insuficiente e documento inválido. Lint de release e capturas reais. Não contar uma prévia como captura. |

## Critério de produto

Separar uso de disposição a pagar. Antes de investir em IA, observar locatários encontrando divergências em um laudo de teste. Depois comparar conclusão e envio com o processo atual. Medir pagamentos reais em piloto autorizado. Hipóteses, amostra e critérios de interrupção estão no [estudo de mercado](mercado.md).

## Segunda etapa condicionada a evidências

Manter o fluxo manual como alternativa. Testar extração local de texto nativo e depois OCR com limite de páginas e tamanho. Preservar página e trecho de origem. Sugerir cômodos e itens para confirmação. Marcar campos incertos. Não preencher automaticamente estado, prazo ou aceite. Depois comparar fotos de entrada e saída repetindo o enquadramento, adicionar lembretes opcionais e estudar carimbo de tempo independente. IA remota depende de autorização e análise de custo, retenção, base legal e fornecedores.
