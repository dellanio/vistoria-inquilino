# Contribuição

Use dados sintéticos. Abra uma branch e um PR por etapa. Descreva o que mudou para o inquilino, os testes executados e as limitações conhecidas. Em telas, inclua capturas reais em tema claro e escuro. Não inclua ferramentas privadas ou configurações pessoais.

Execute os comandos do README, revise o manifesto mesclado e confira `git status --short --ignored`. Use e-mail de commit noreply do GitHub. Evite adicionar arquivos com seleção ampla. Examine o diff antes do commit. Verifique o repositório com scanner de segredos em ambiente isolado. A falha do scanner não é uma aprovação.

A integração contínua compila o projeto e verifica o lint em PRs e na main. Na branch `feat/vistoria-android` e na execução manual do fluxo Android, testa a interface e o armazenamento em emuladores Android 8 e 17. Cada emulador também instala o APK de avaliação, abre o app e captura os temas claro e escuro. O PR dessa branch aproveita as verificações do push.

Uma tag autorizada no formato `vX.Y.Z-teste.N` aciona o pré-lançamento. O fluxo compila, testa as regras e valida o pacote e a assinatura. Os dois emuladores executam a suíte instrumentada, verificam a aparência da janela ao recriar a tela e conferem o SHA-256 antes de instalar o mesmo APK que será anexado ao GitHub Releases. A publicação exige que o relógio tenha contraste de pelo menos 4,5 para 1 em todas as capturas. Exija a verificação completa do commit antes de criar uma tag. Nenhum build é publicado na Play.
