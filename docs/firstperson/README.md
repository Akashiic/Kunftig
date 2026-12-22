# Primeira pessoa do Minecraft 1.21.1

A câmera, a mão e os itens na mão como no Minecraft atual, no lugar dos do 1.7.10. A referência é o código do **1.21.1**
(`Camera`, `GameRenderer`, `ItemInHandRenderer`, `MouseHandler`, `FishingHookRenderer` e os modelos dos itens), lido no
jar oficial, e as imagens do próprio 1.21.1 nas mesmas poses.

![Espada, golpe, arco puxado e linha da vara](itens.png)

## A mão

* **Itens**: posição, tamanho e o caminho do golpe. As ferramentas do Tinkers acompanham.
* **Arco puxado**, **comer e beber**, e a **vara**, com a linha saindo da ponta dela.
* **Espada bloqueando**: o 1.21.1 não tem; a pose é a que o jogo atual (26.4.1) dá a uma espada que bloqueia.
* **Blocos**: mostram o lado que o 1.21.1 mostra (abóbora e fornalha de frente, escadas e portões girados), e os finos
  (tapete, placa de pressão, alçapão, neve) ficam mais altos.
* **Mapa**: o papel vem para perto com o golpe em vez de cair de lado.
* **Usar também balança a mão**: jogar bola de neve, ovo ou poção, encher um balde, vestir armadura, interagir com um
  animal ou aldeão. Só na tela de quem joga: no 1.7.10 o pacote do braço é o do ataque, e os plugins veriam um clique
  esquerdo.
* **Segunda mão do Backhand**: sai como a mão esquerda do 1.21.1.

![Escada, portão, tapete, placa e abóbora](blocos.png)
![Mapa](mapa.png)

O que já era igual no 1.7.10 ficou como estava: o braço vazio, o atraso da mão ao virar a câmera, a duração do golpe. A
mão que desce com a recarga é a do [indicador de ataque](../combat/README.md).

## A câmera

* **Agachar** desce os olhos 0,35 de bloco (1,62 para 1,27), suave. O 1.7.10 desce 0,08, de uma vez.
* **Andar e pular**: sem o cabeceio do 1.7.10 a cada pulo e queda, e a câmera nos olhos, não 0,1 atrás deles.
* **Dano**: a tela inclina conforme o lado de onde veio o golpe. O 1.7.10 inclina sempre para o mesmo lado, porque o
  servidor nunca conta ao cliente.
* **Lava** estreita o campo de visão como a água, e a textura da água na tela é bem mais fraca.
* **Câmera cinematográfica** (F8): filtrada a cada quadro, não a cada tick.

![O mesmo golpe](dano.png)

## O que depende do servidor

Tudo pelo canal `kunftig:combat` (`CombatWire`); num servidor sem Kunftig o resto funciona igual.

* **Agachar 0,35**: o alcance e a mira são calculados nos dois lados, então os dois precisam baixar os olhos. O servidor
  avisa que baixa (`RULE_SNEAK_EYES`), o cliente responde (`SNEAK_EYES`), e só então o servidor baixa os daquele jogador.
  Sem isso, o cliente desce os 0,08 de antes, mas suave.
* **O lado do dano** (`HURT`).

## Opções (`config/kunftig.cfg`, `firstPerson`)

| Chave | Onde | Padrão |
|---|---|---|
| `camera` | cliente | ligada |
| `hand` | cliente | ligada |
| `damageTilt` | cliente | 1 (0 tira a inclinação do dano, a opção de acessibilidade do 1.21.1) |
| `flatItemRenderers` | cliente | `tconstruct.client.FlexibleToolRenderer` |
| `sneakEyeHeight` | servidor | ligada |

`-Dkunftig.firstPerson.disable=true` tira tudo, no cliente ou no servidor. `-Dkunftig.combat.disable=true` tira também o
canal, e com ele o que depende do servidor.

## Itens de mods

Um item sem desenho próprio é um item comum e segue o 1.21.1. Um com `IItemRenderer` (armas 3D, varas 3D, lâminas) foi
posto à mão pelo autor para o 1.7.10 e fica onde estava, a menos que a classe esteja em `flatItemRenderers`: é para os
que só desenham o ícone, no lugar em que o jogo o desenharia.

## Como funciona

O jogo desenha como sempre, com uma transformação a mais logo antes do item (`HandTransform`): desfaz a do 1.7.10 e
aplica a do 1.21.1. Assim os mods que se penduram nesse código continuam valendo. Os mixins não são obrigatórios
(`require = 0`): se outro mod mexer no mesmo lugar, aquela parte fica como era em vez de derrubar o jogo.
`-Dmixin.debug.countInjections=true` faz qualquer um que não se aplique derrubar o cliente, para conferir.

## O que não é igual

* As **texturas** são as do 1.7.10 (pedra, tapete, pele), e o desenho do topo da fornalha, do dispensador e da abóbora
  sai virado meia volta; o das escadas e dos portões, um quarto de volta.
* **Mapa com a segunda mão ocupada**: o 1.21.1 o segura com uma mão só; aqui continua com as duas.
* A segunda camada da pele (manga) não existe nas peles do 1.7.10.
* A mão não desce de novo quando só o NBT do item muda: há itens de mods que o mudam a cada tick.

## Verificação

* `HandTransformTest`, `CameraMathTest`, `CombatWireTest`.
* `mao` no arquivo `kunftig-rod-harness` (`mao antes` com a mão e a câmera do 1.7.10): 40 e poucas capturas, os olhos nos
  dois lados ao agachar, o lado do dano, a lava, a câmera cinematográfica e o golpe da bola de neve. Conferido contra o
  1.21.1 aberto nas mesmas poses, no cliente de desenvolvimento e no **ofuscado** (`runObfClient`) com Angelica 2.2.59,
  Backhand 1.4.1 e Tinkers' Construct 1.15.10.
* O servidor dedicado abre com os mixins.
* **A verificar:** no Crucible com os plugins, atrás do Velocity, com shaders do Angelica, e no cliente do TEOF com todos os
  mods.
