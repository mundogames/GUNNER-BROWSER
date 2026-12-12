# Assinatura das atualizações GUNNER BROWSER

O Android só permite atualizar uma instalação existente quando o APK novo usa a mesma chave de assinatura do APK instalado.

Antes da primeira publicação assinada:
1. Criar uma chave Android de lançamento (JKS) e guardar uma cópia de segurança segura.
2. Em GitHub > Settings > Secrets and variables > Actions, criar estes secrets:
   - GUNNER_KEYSTORE_BASE64: conteúdo Base64 do ficheiro JKS.
   - GUNNER_STORE_PASSWORD: senha do keystore.
   - GUNNER_KEY_ALIAS: alias da chave.
   - GUNNER_KEY_PASSWORD: senha da chave.
3. Nunca publicar o ficheiro JKS nem as senhas no repositório.

O workflow Publish GUNNER BROWSER update cria o APK assinado e publica-o em Releases com o nome GUNNER-BROWSER.apk. Não se deve perder nem substituir a chave de assinatura depois da primeira distribuição assinada.

IMPORTANTE: os APKs debug distribuídos anteriormente podem ter sido assinados com chaves temporárias diferentes. Se a chave original desses APKs não estiver disponível, o Android poderá exigir desinstalar a versão antiga antes de instalar a primeira versão assinada. Depois dessa transição, as versões seguintes poderão atualizar por cima normalmente.
