# GUNNER BROWSER — PC

Versão desktop para Windows, desenvolvida em Electron/Chromium. A implementação está isolada na pasta \`pc/\`; o código Android permanece intacto.

## Funcionalidades incluídas no port inicial

- Navegação por endereço ou pesquisa Google.
- Voltar e atualizar página.
- Dois painéis de navegação simultâneos (GUNNER SPLIT).
- Redimensionar os painéis arrastando a divisória.
- Trocar os websites entre o painel superior e inferior.
- Fechar o painel dividido.
- Auto Refresh nos dois painéis, com intervalo configurável de 250 ms a 24 horas.
- Atalhos de intervalo: 1, 2, 5, 10, 15, 30 e 60 segundos.
- Contador de atualizações, estado e tempo ativo.
- Limpeza automática de dados locais a cada 4 atualizações, repetidamente.
- Limpeza manual de cookies, cache, histórico de navegação da sessão e armazenamento web.
- Execução enquanto a janela está minimizada; o modo de proteção de suspensão é ativado durante o Auto Refresh.
- Opção para impedir que o ecrã entre em suspensão durante o Auto Refresh.

## Desenvolvimento

Requer Node.js 20 ou superior.

\`\`\`bash
cd pc
npm install
npm start
\`\`\`

## Criar instalador Windows

\`\`\`bash
npm install
npm run dist:win
\`\`\`

O instalador NSIS será criado em \`pc/dist/\`.

## Limites importantes

- A aplicação continua a executar quando minimizada ou escondida na bandeja durante o Auto Refresh. Se o utilizador terminar completamente o processo ou desligar o computador, a atualização para.
- A opção de manter o ecrã ligado tenta impedir a suspensão enquanto o Auto Refresh está ativo; políticas de energia/gestão do Windows podem impor limites.
- A limpeza abrange dados locais geridos pela sessão Chromium desta aplicação. Não apaga registos do website, servidor, ISP, router, DNS, outros navegadores ou outras aplicações.
- A VPN não faz parte desta primeira versão; fica planeada para uma fase futura.
