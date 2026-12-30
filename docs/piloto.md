# Sessão de homologação do Conferir imóvel

**Material fictício para o piloto** · [Plano](plano-de-implementacao.md) · [Roteiro técnico](validacao.md)

## Preparação pelo facilitador

Use aparelho de teste autorizado e uma caixa de mensagens controlada. Não peça endereço, contrato, CPF, fotos do imóvel real ou contatos do participante. Obtenha autorização para observar a tarefa e permita sair a qualquer momento. Não efetue cobrança nem envie material para uma imobiliária real.

Use o [APK de avaliação](https://github.com/dellanio/vistoria-inquilino/releases/tag/v0.1.0-teste.3). Registre aparelho, Android, versão, tema, tamanho da fonte e conectividade. Se já existir uma instalação com registros, preserve-a. O ZIP não restaura a vistoria.

Separe as duas simulações. Para cada uma, entregue **apenas o laudo** como PDF de uma página criado a partir do bloco de citação e os cartões de observação em separado. Os cartões podem ser fotografados em vez de cômodos reais. Não inclua o gabarito no laudo.

**Instrução ao participante** — “Você acabou de receber as chaves. Confira o que está descrito, prepare uma resposta para o que precisa de correção e guarde uma cópia. Ao chegar à escolha do destinatário, cancele o envio.”

## Simulação A

> Vistoria de entrada · Imóvel fictício A · Página 1  
> Cozinha — Paredes com pintura íntegra. Piso com risco leve na passagem. Janela fecha normalmente.  
> Quarto — Portas e janelas em bom estado.  
> Canal para resposta — portal de teste. Consulte o contrato para verificar o prazo.

| Cartão | Observação no imóvel |
|---|---|
| Cozinha, parede | Trinca acima da janela |
| Cozinha, piso | Risco leve na passagem |
| Cozinha, janela | A folha trava antes de fechar |
| Quarto, tomada | Espelho da tomada solto |
| Quarto, janela | Abre e fecha normalmente |

## Simulação B

> Vistoria de entrada · Imóvel fictício B · Página 1  
> Sala — Piso íntegro. Janela com desgaste leve no puxador. Tomadas com espelhos completos.  
> Banheiro — Pia e torneira em bom estado.  
> Canal para resposta — e-mail de teste. Prazo de 48 horas a partir do recebimento das chaves.

| Cartão | Observação no imóvel |
|---|---|
| Sala, piso | Peça quebrada junto à entrada |
| Sala, janela | Desgaste leve no puxador |
| Sala, tomada | Falta o espelho ao lado da porta |
| Banheiro, janela | Vidro trincado |
| Banheiro, pia | Sem danos visíveis |

## Gabarito reservado ao facilitador

| Caso | Divergências expressas | Item sem menção | Controles que não devem virar ressalvas |
|---|---|---|---|
| A | Parede e janela da cozinha | Tomada do quarto | Piso da cozinha e janela do quarto |
| B | Piso e tomada da sala | Janela do banheiro | Puxador da sala e pia do banheiro |

Em ambos os casos, esperar três ressalvas factuais. Não fornecer uma data de vencimento. No caso B falta o horário de recebimento. Não considerar omissão do laudo como prova de responsabilidade. Não supor que itens não observados estão em bom estado.

## Execução comparativa

Recrute, com consentimento, oito locatários de imobiliária e quatro de aluguel direto. Distribua dois de imobiliária e um de aluguel direto por sequência. Alterne tanto a ferramenta quanto o cenário.

| Grupo | Primeira tarefa | Segunda tarefa |
|---|---|---|
| 1 | A com câmera e mensagem | B com o MVP |
| 2 | B com câmera e mensagem | A com o MVP |
| 3 | A com o MVP | B com câmera e mensagem |
| 4 | B com o MVP | A com câmera e mensagem |

Inicie o cronômetro ao entregar os cartões. Pare quando o participante mostrar o texto e as evidências prontos para envio. Registre separadamente o tempo para guardar a cópia. Não explique a solução durante a tentativa. Registre ajuda se precisar intervir. Após a primeira tarefa, não revele o gabarito antes da segunda.

## Ficha de observação

Copie uma linha por tarefa para um arquivo privado. Use um código aleatório sem nome. Nunca adicione respostas individuais ou fotos de participantes ao repositório público.

| Código | Grupo | Caso | Ferramenta | Tempo em segundos | Acertos de 3 | Falsas ressalvas | Ajuda | Envio involuntário | Cópia conferida | Bloqueio |
|---|---|---|---|---:|---:|---:|---|---|---|---|
| | | | | | | | | | | |

Marque conclusão independente quando a resposta tiver os três pontos, nenhuma acusação indevida e puder ser encaminhada sem ajuda. Conte abandonos entre os participantes que iniciaram. Compare a mediana dos tempos pareados entre conclusões e informe quantos pares foram excluídos. Registre qual passo exigiu maior esforço e o canal real que a pessoa usaria.

**Decisão proposta.** Exigir pelo menos 10 de 12 conclusões independentes no MVP e nenhum compartilhamento involuntário. Qualquer perda de original ou envio indevido interrompe a sessão. Corrigir e repetir a tarefa afetada. Uma amostra pequena serve para descobrir obstáculos. Pagamento real exige um experimento separado.

## Verificação em aparelho físico, sem participantes

| ID | Procedimento | Critério de aceite |
|---|---|---|
| H01 | Ativar modo avião, negar a câmera, registrar texto e reabrir | Texto salvo e opção de tentar a câmera novamente |
| H02 | Conceder câmera, fotografar cartões em retrato e paisagem, alternar app e reiniciar | Mesmas fotos, horários e itens, sem inversão ou duplicação |
| H03 | Salvar PDF completo e reduzido, abrir em leitor externo | Acentos e assinaturas legíveis, fotos corretas, controles ausentes do reduzido |
| H04 | Abrir compartilhamento com WhatsApp e e-mail de teste, cancelar em ambos | Nenhum envio ou protocolo automático. Conferir anexo e texto separadamente |
| H05 | Salvar ZIP fora do app e conferir SHA256SUMS.txt após extração | Originais e histórico presentes, todos os hashes conferem |
| H06 | Usar TalkBack, fonte a 200%, tema claro e escuro | Rótulos e ordem de foco coerentes, ações alcançáveis sem corte |

Todos os casos H01–H06 aguardam execução física. Registrar por caso o resultado, aparelho, versão, data, evidência privada e eventual defeito. Nenhum teste requer apagar dados reais.
