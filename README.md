# GUNNER BROWSER

Projeto Android inicial em Java usando WebView.

## Compilar pelo GitHub Actions
1. Envie todos os ficheiros deste ZIP para a raiz do repositório `worldIInOne/gunner-browser`.
2. Abra o separador **Actions** no GitHub.
3. Se necessário, autorize workflows para o repositório.
4. Execute **Build GUNNER BROWSER APK** com **Run workflow**, ou aguarde o build após um push.
5. Abra a execução concluída e descarregue o artefacto `GUNNER-BROWSER-debug-apk`.

## Funções incluídas
- Barra para endereço e pesquisa.
- Navegação voltar.
- Botão para limpar dados locais e atualizar a página atual.
- Botão para limpar dados locais e abrir o Google.
- Remoção de cookies, cache, histórico, dados de formulários e armazenamento WebView.

## Limitações importantes
A limpeza abrange apenas os dados locais desta aplicação/WebView. Não apaga registos guardados por sites, servidores, operadoras, routers, DNS, outras aplicações ou pelo sistema Android. A remoção de cookies pode terminar sessões iniciadas em sites.

## Nota
Este é um APK de depuração gerado pelo GitHub Actions, não uma versão assinada para publicação na Play Store.
