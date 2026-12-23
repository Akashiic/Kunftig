# Som que acompanha quem o emite

No 1.21.1, o som de um jogador ou mob que anda sai sempre dele, sem falhar. Este recurso traz isso para o 1.7.10, para
outros mods Forge usarem. É só do cliente.

## O que o 1.21.1 faz

Lido no jar oficial do 1.21.1 (SHA-1 `30c73b1c5da787909b2f73340419fdf13b9def88`), com os nomes da Mojang:

* **A fonte é uma só, do começo ao fim.** `EntityBoundSoundInstance.tick` copia a posição da entidade, e
  `SoundEngine.tickNonPaused` só chama `Channel.setSelfPosition` (o `AL_POSITION` da fonte). Nada para nem recomeça
  porque o som andou.
* **O som longo vem de uma fila** de 4 buffers de 1 segundo (`Channel.attachBufferStream`), cheia de novo na thread
  "Sound engine".
* **O som anda 20 vezes por segundo; o ouvinte, a cada quadro** (`SoundEngine.updateSource`, com a câmera).

O motor do 1.7.10 também sabe mover uma fonte (`MovingSound`), mas quase nada usa isso: o som comum fica parado no ponto
onde começou.

## O que o Künftig faz

* O som preso a uma entidade usa a mesma fonte até o fim e anda com ela.
* **Anda a cada quadro**, não só a cada tick, no lugar exato onde a entidade é desenhada. É mais do que o 1.21.1 faz:
  sem isso, quem corre ao lado do som o ouve tremer de um lado para o outro.
* Se a entidade some, o som termina onde ela estava. O 1.21.1 corta; aqui o som de morte toca enquanto o corpo sai.

Ficou igual ao 1.7.10: o ouvinte é o jogador, não a câmera (só muda na terceira pessoa).

## Para outros mods

`com.akashic.kunftig.client.sound.api.KunftigSounds`, na thread do cliente:

| Método | Para quê |
|---|---|
| `play(som, entidade, volume, tom)` | tocar um som do `sounds.json` preso à entidade |
| `position(entidade, partialTicks, saida)` | mod com fontes OpenAL próprias: onde pôr a fonte neste quadro (os pés) |
| `available()` | falso com `-Dkunftig.sounds.disable=true` |

Quem usa: o **AkashicFM** (rádio portátil e iPod na mão) e o **AkashicMixer** (sons de entidades). Os dois funcionam
sem o Künftig, com o cálculo próprio deles.

No modpack dos jogadores: a verificar.
