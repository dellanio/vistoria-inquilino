# Conferir imóvel

Aplicativo Android para o inquilino registrar o estado do imóvel na entrada e preparar ressalvas a um laudo recebido. Versão de avaliação `0.1.0-teste.2`, em português do Brasil. Identificador de desenvolvimento `br.com.conferirimovel`.

## Teste no Android

Baixe o APK em [Releases](https://github.com/dellanio/vistoria-inquilino/releases). A variante de teste usa o pacote `br.com.conferirimovel.teste`, sem depurador habilitado, e a chave de teste do runner. Use apenas dados fictícios. Um APK de outro runner pode ter assinatura diferente. Exporte seus registros antes de desinstalar ou substituir a versão de teste. O ZIP é para consulta e não permite restaurar dados no app.

## Experiência

1. Crie uma vistoria com identificação livre do imóvel. Informe o prazo e o canal de contestação se os conhecer.
2. Guarde uma cópia opcional do laudo em PDF. O arquivo fica privado. Abra a sua via no leitor de confiança e transcreva os trechos relevantes. Não há OCR ou IA nesta versão.
3. Inclua os cômodos. Para cada item, informe condição e observação, fotografe no app e marque explicitamente o que diverge do laudo. Itens sem resposta permanecem pendentes.
4. Gere um PDF integral ou restrito às ressalvas. Há espaço para ciência das duas partes no papel. Cada versão tem sua mensagem e um campo de registro manual do protocolo.
5. Use o compartilhamento do Android ou copie cada texto para o portal exigido. WhatsApp e clientes de e-mail podem ignorar o texto ao receber um anexo. Confira o destinatário e o conteúdo. Compartilhar não comprova envio, recebimento ou aceite.
6. Guarde o ZIP em local seguro antes de desinstalar ou trocar o telefone. Inclui originais, relatório atual, versões, histórico, laudo recebido quando anexado e `SHA256SUMS.txt`. É um pacote de arquivos sem criptografia. Não há restauração automática.

## Executar

Use Android Studio com suporte ao [Android Gradle Plugin 9.2](https://developer.android.com/build/releases/agp-9-2-0-release-notes), JDK 17, Android SDK Platform 37.0 e Build Tools 36.0.0. O wrapper usa Gradle 9.4.1. Na primeira compilação, o Gradle precisa de internet para baixar dependências. O funcionamento da vistoria é local.

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleQa :app:lintRelease
./gradlew :app:connectedDebugAndroidTest
adb install -r --user 0 app/build/outputs/apk/debug/app-debug.apk
```

No Windows use `gradlew.bat`. Os testes instrumentados precisam de um emulador ou aparelho disponível. O APK de depuração é para desenvolvimento. Não use sua chave de publicação para testar. Não existe processo de envio à loja neste projeto.

[O AndroidX adota API 24 como referência](https://developer.android.com/jetpack/androidx/versions). Este projeto escolhe `minSdk 26` e [compila para API 37](https://developer.android.com/about/versions/17/setup-sdk) com o mesmo alvo. Na consulta de 28/12/2026, a [Play exigia API 36 ou superior](https://support.google.com/googleplay/android-developer/answer/11926878?hl=pt-BR) para novos apps de celular. Revisar novamente antes de publicar.

## Documentos

- [Produto](PRODUCT.md) e [decisões visuais](DESIGN.md)
- [Pesquisa e teste de pagamento](docs/mercado.md)
- [Especificação](docs/especificacao.md) e [plano técnico](docs/plano-de-implementacao.md)
- [Privacidade](docs/privacidade.md), [segurança](SECURITY.md) e [validação](docs/validacao.md)
- [Contribuições](CONTRIBUTING.md) e [licença do projeto](LICENSE)
