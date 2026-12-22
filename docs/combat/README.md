# Indicador de ataque e recarga do golpe (1.9+)

A barra de recarga do Minecraft atual, na mira ou ao lado da hotbar, e a regra de combate que ela mostra. A referência
é o código do **26.4.1** (`Hud`, `Player`, `Minecraft`, `MultiPlayerGameMode`, `ServerGamePacketListenerImpl`), lido no
jar oficial, comparado com o do **1.21.1**, que o servidor segue onde os dois diferem (a mão, abaixo).

![No cliente de desenvolvimento](indicador.png)

## A barra

* **Na mira** (padrão): a espadinha enche abaixo da mira. Cheia, some; com um ser vivo sob a mira e uma arma mais lenta
  que a mão, aparece cheia com um `+`, "pronto para bater". Só em primeira pessoa.
* **Ao lado da hotbar**: a espada enche de baixo para cima e some quando cheia.
* **A opção** "Indicador de ataque" (Não, Mira, Barra) fica nas configurações de vídeo, como no original. O Angelica e o
  OptiFine trocam essa tela pela deles; com um deles, o botão fica na tela de Opções.
* As imagens são as do jogo atual, nos mesmos caminhos (`minecraft:textures/gui/sprites/hud/`): um pacote de texturas
  recente que as troque funciona aqui.

* **Com o F3 aberto** a barra da mira não aparece, como no 1.21.1.

## A mão

Depois de um golpe a arma desce e volta a subir junto com a carga (o cubo dela, no máximo 0,4 por tick). É assim no
1.21.1; nas versões mais novas a mão só desce ao trocar de item. Vale só para a mão principal.

![Carga cheia e 5 ticks depois do golpe](mao.png)

## O que liga a barra

Um contador de ticks desde o último golpe, dividido pelo tempo de recarga da arma (`20 / velocidade de ataque`). Volta a
zero ao acertar, ao clicar no ar, ao trocar de item e ao largar um bloco antes de quebrar. Bater num bloco não zera.

| Na mão | Golpes por segundo | Recarga |
|---|---|---|
| Nada, ou qualquer outro item | 4 | 0,25 s |
| Espada | 1,6 | 0,625 s |
| Picareta | 1,2 | 0,83 s |
| Pá | 1 | 1 s |
| Machado de madeira ou pedra / ferro / os demais | 0,8 / 0,9 / 1 | 1,25 / 1,11 / 1 s |
| Enxada de madeira ou ouro / pedra / ferro / as demais | 1 / 2 / 3 / 4 | 1 / 0,5 / 0,33 / 0,25 s |

* Pressa soma 10% por nível à velocidade, Fadiga tira 10%.
* **Itens de mods**: os que estendem as classes do jogo seguem a tabela. Dos outros, o que bloqueia com o botão direito
  (armas do Tinkers) ou soma 4 ou mais de dano conta como espada, e o resto pela classe de ferramenta. Essa parte é
  escolha do Kunftig: o original não tem de onde tirar.
* **Um item pode ter a sua**: um modificador `generic.attackSpeed` no NBT `AttributeModifiers` (ou no código do mod) vale
  no lugar da tabela, como no 1.9+: `-2.4` dá 1,6. Peças de armadura também contam.

## A regra de dano (servidor)

`combat.attackCooldown` em `config/kunftig.cfg`, **ligada por padrão**. Com `c` a carga, de 0 a 1:

* o dano da arma é multiplicado por `0,2 + 0,8 c²`, e o dos encantamentos por `c`;
* crítico e empurrão de corrida só com `c > 0,9`, e um golpe correndo não é crítico.

Desligada, o combate é o do 1.7.10 e a barra continua, só visual. O mesmo num servidor sem Kunftig.

* O cliente do 1.7.10 manda o movimento do braço **antes** do ataque (o 1.9+ manda depois), e o braço zera a carga no
  servidor: a carga que havia é guardada para o ataque que vem junto (`AttackCharge#swing`).
* A carga conta os ticks do servidor, não os pacotes do cliente.
* Uma arma que causa o próprio dano (`onLeftClickEntity`, as do Tinkers) tem esse dano multiplicado pelo mesmo fator.
* Máquinas que batem com um jogador falso batem com força total. O dano de plugins e de magias não passa por aqui.
* O servidor avisa os clientes ao entrar, no canal `kunftig:combat` (1 byte), só para prever se o golpe corta a corrida.

## O golpe do 1.21.1

![Golpe em área e corações de dano](golpe.png)

* **Golpe em área** (`combat.sweepAttack`): um golpe cheio de espada, no chão e sem correr, acerta também quem está a até
  1 bloco do alvo e 3 do jogador: 1 de dano mais o dos encantamentos, e um empurrão. Vale para as espadas que estendem a
  do jogo, e só com a recarga ligada. Passa pelos eventos normais de dano, então regiões protegidas e times valem.
* **Sons e corações** (`combat.attackEffects`): forte, fraco, crítico, em área, empurrão e sem dano, com os arquivos da
  Mojang; os corações escuros saem quando o alvo perde mais de 2 de vida. As armas do Tinkers têm o som forte ou fraco e
  os corações.
* **Dano das armas do jogo** (`combat.modernWeaponDamage`), entre parênteses o do 1.7.10:

  | | Madeira | Pedra | Ferro | Ouro | Diamante |
  |---|---|---|---|---|---|
  | Espada | 4 (5) | 5 (6) | 6 (7) | 4 (5) | 7 (8) |
  | Machado | 7 (4) | 9 (5) | 9 (6) | 7 (4) | 9 (7) |
  | Picareta | 2 (3) | 3 (4) | 4 (5) | 2 (3) | 5 (6) |
  | Pá | 2,5 (2) | 3,5 (3) | 4,5 (4) | 2,5 (2) | 5,5 (5) |

  Vale também para os monstros que as seguram. As armas de mods não mudam, nem uma do jogo que outro mod já tenha
  mudado.
* **Descrição**: "Na mão principal", o dano total e a velocidade de ataque, como no 1.21.1.

Os quatro valores ficam em `config/kunftig.cfg` no servidor, todos ligados por padrão.

## O que não veio

Os encantamentos e poções continuam os do 1.7.10: a Afiação V soma 6,25 (3 no 1.21.1) e a Força multiplica o dano em vez
de somar 3 por nível. Alcance Amplo, tridente e maça não existem no 1.7.10.

Numa janela de largura par, a mira do 1.7.10 fica um pixel de interface à direita e abaixo da do jogo atual; a barra fica
no lugar exato do original.

## Desligar

`-Dkunftig.combat.disable=true` tira tudo, no cliente ou no servidor.

## Verificação

* `AttackChargeTest` e `CombatWireTest`.
* `ataque` no arquivo `kunftig-rod-harness`: bate numa vaca com o clique de verdade, num mundo local, e compara o dano com
  a fórmula. Todos os golpes conferem no cliente de desenvolvimento e no **ofuscado** (`runObfClient`), com Backhand 1.4.1
  e com Angelica 2.2.59.
* **A verificar:** o empurrão de corrida em jogo, no Crucible, com plugins de combate, com dois jogadores (PvP), com armas do Tinkers em jogo e no
  cliente do TEOF com todos os mods.
