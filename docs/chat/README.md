# Sugestões do chat (o autocomplete do 1.13+)

O chat do 1.7.10 com as sugestões do Minecraft atual. A referência é o código do **26.4.1** (`CommandSuggestions`,
`ChatScreen`, `EditBox`, `ServerCommandSuggestionsProvider`), lido no jar oficial: posições, cores, ordem e teclas são
as de lá.

![No cliente de desenvolvimento](sugestoes.png)

## O que faz

* **A lista** abre sozinha ao digitar um comando: até 10 linhas logo acima do campo, sob a palavra que está sendo
  completada, a selecionada em amarelo; uma linha pontilhada avisa que há mais acima ou abaixo.
* **O resto da sugestão** aparece em cinza depois do cursor.
* **Teclas:** Tab aceita a selecionada e, de novo, passa às outras (Shift+Tab volta); as setas escolhem; Esc fecha a
  lista (e, de novo, o chat); com a lista fechada, as setas são o histórico e Tab abre a lista. **Mouse:** passar por
  cima seleciona, clicar aceita, a roda rola a lista.
* **As cores do comando:** cinza no comando, cada argumento numa cor (ciano, amarelo, verde, rosa, dourado), vermelho
  no que não se entende.
* **A linha de uso** (`<player> <item> [<amount>]`) e os erros ("Comando desconhecido ou incompleto...") quando não há
  lista.
* **Mensagens:** Tab completa nomes de jogadores (ali a lista não abre sozinha, como no original).
* **A opção** "Sugerir comandos" nas configurações de chat. Desligada, a lista só abre com Tab.

O que parece estranho e é do original: a barra (`/`) que abre o chat não abre a lista (Tab abre); um comando que veio
do histórico também não; mover o cursor não atualiza a lista.

## De onde vêm as sugestões

O 1.13+ recebe do servidor a árvore de comandos. O 1.7.10 não tem isso, então:

| Servidor | Nomes dos comandos | Argumentos | Uso e cores |
|---|---|---|---|
| Com Kunftig | canal `kunftig:suggest` | canal, uma resposta por tick, como o 1.13+ | completos |
| Sem Kunftig, e comandos do proxy | o Tab do vanilla para `/` | o Tab do vanilla | `[<args>]` |
| Comandos do cliente (Forge) | no próprio cliente | no próprio cliente | pelo texto de uso |

* A árvore é montada com o **Brigadier** de verdade (a biblioteca da Mojang, MIT), embutido em
  `com.akashic.kunftig.shadow.brigadier`: a análise, as cores, o uso e os erros são os dele.
* Os comandos do vanilla 1.7.10 estão escritos como árvore em `VanillaUsages`; o de um mod sai do texto de uso dele,
  quando é uma lista simples de `<a>` e `[b]`; **o de um plugin aparece como `[<args>]`**, que é o que o Bukkit faz com
  ele no 1.13+.
* As respostas vêm de `MinecraftServer#getPossibleCompletions`, o mesmo método do Tab: permissões, `TabCompleter` e
  `PlayerChatTabCompleteEvent` valem.
* O Tab do vanilla não tem número de pedido (as respostas são casadas pela ordem) e o Spigot expulsa quem manda
  demais, num contador que é o mesmo do chat (10 por Tab, 20 por mensagem, limite 200 ao enviar uma): o cliente para
  em 100 e espera.
* Com o Kunftig no servidor, o pedido não passa pelo pacote de Tab: um plugin que esconde comandos interceptando esse
  pacote (ProtocolLib) não vê o canal. Permissões e o `commands.tab-complete` do `spigot.yml` continuam valendo; com
  ele em `false`, os comandos de plugins ficam fora da lista e aparecem em vermelho, mas funcionam.

## Diferenças que ficaram

* O chat do 1.7.10 aceita 100 caracteres, não 256: é o limite do servidor.
* Sem o cursor em forma de mão sobre a lista e sem narrador, que o 1.7.10 não tem.
* Balão de ajuda numa sugestão: desenhado e com lugar no protocolo, mas nada no 1.7.10 o preenche ainda.

## Desligar

`-Dkunftig.suggestions.disable=true` (o cliente volta ao Tab do vanilla; no servidor, o canal não responde). A opção do
jogo fica em `config/kunftig.cfg`, `chat.autoSuggestions`.

## Verificação

* Testes: `ChatSuggestionsTest`, `CommandTreeTest`, `SuggestWireTest`.
* No cliente de desenvolvimento, mundo local: `chat` (com o canal) e `chat vanilla` (sem ele) no arquivo
  `kunftig-rod-harness`; `chat <host> <porta>` faz o mesmo num servidor, e as linhas seguintes do arquivo, se houver,
  são os textos a digitar (`<tab>` no fim aperta Tab). Com o lwjgl3ify essa digitação simulada não chega ao campo: ele
  só aceita o texto do teclado de verdade.
* **No servidor do TEOF** (cópia do backup de 22/12/2026, Crucible 1.7.10-staging-67b53034, 64 plugins, sem BungeeGuard,
  DiscordSRV e CastleOfStone), com um cliente de produção com os mods desse servidor e um teclado virtual: a lista, o
  fantasma, as cores e o uso de comandos do LuckPerms, Essentials, WorldEdit e WorldGuard, sem op e com op; Tab, setas,
  Esc, histórico e o envio de um comando completado.
  Também sem o canal no servidor (`-Dkunftig.suggestions.disable=true`): o Tab do vanilla responde, e digitar rápido sem
  op e mandar um comando em seguida não expulsou o jogador.
* **A verificar:** atrás do Velocity, e no cliente do modpack distribuído (o do teste tinha os mods do servidor, sem os
  que são só de cliente).
