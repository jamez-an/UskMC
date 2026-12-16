# UskDuels

Duelos 1v1 para Paper com kits, fila, espectador, rating e arenas que voltam sozinhas ao original depois de cada partida. Junta a ideia do **Duels** (pedidos, kits, fila, espectador, rating) com a do **ArenaRegen** (salvar uma região e restaurá-la) num plugin só. O código foi escrito do zero, sem nada copiado dos dois.

Funciona com o `/duel <jogador>` que o UskAssist e o UskBedrockAssist já usam.

## Como montar uma arena

1. Construa a arena. As paredes e o teto precisam ficar dentro da região, porque ninguém sai dela durante o duelo.
2. `/duels wand`: com a varinha, clique com o **esquerdo** num canto e com o **direito** no canto oposto.
3. `/duels arena create <nome>`: cria a arena e salva o snapshot.
4. Dentro da arena, `/duels arena setspawn <nome> 1` e depois `2`, um de cada lado.
5. `/duels arena list` deve mostrar a arena como **pronta**.

Mexeu na arena depois? Rode `/duels arena snapshot <nome>`. Sem isso, a próxima regeneração desfaz a mudança.

## Kits

Monte o kit no seu inventário (armadura, mão secundária e efeitos de poção ativos também entram), segure o item que vai ser o ícone e use `/duels kit save <nome>`. Use `/duels kit build <nome> false` para kits em que não pode quebrar nem colocar blocos.

## Comandos

| Jogador | |
|---|---|
| `/duel <jogador> [kit\|own]` | desafia; sem kit abre o menu de kits |
| `/duel accept\|deny [jogador]` | responde um pedido; no chat também dá para clicar |
| `/duel queue <kit>` | fila automática |
| `/duel leave` | sai da fila, desiste do duelo ou para de espectar |
| `/duel spectate <jogador>` | assiste um duelo |
| `/duel stats [jogador]`, `/duel top`, `/duel toggle` | estatísticas, ranking, parar de receber pedidos |

| Admin (`uskduels.admin`) | |
|---|---|
| `/duels wand` | varinha de seleção |
| `/duels arena create\|setspawn\|snapshot\|regen\|enable\|disable\|delete\|info\|tp\|list` | arenas |
| `/duels kit save\|build\|delete\|list` | kits |
| `/duels stop <jogador>` | encerra o duelo dele em empate |
| `/duels resetstats <jogador>`, `/duels reload` | |

Placeholders (PlaceholderAPI): `%uskduels_wins%`, `_losses%`, `_draws%`, `_rating%`, `_streak%`, `_best%`, `_in_match%`.

## Proteções contra brechas

**Itens**
- O estado de cada jogador (inventário, vida, fome, XP, efeitos, modo de jogo, posição) vai para `plugins/UskDuels/restore/` **antes** de qualquer mudança. Se o servidor cair no meio do duelo, tudo volta quando o jogador entrar. O arquivo só é apagado depois que o playerdata foi salvo com o estado devolvido.
- O inventário aberto é fechado antes de salvar e antes de devolver, então item de kit não fica preso na mesa de craft nem no cursor.
- Ninguém morre de verdade: o golpe que mataria é cancelado e conta como derrota. Nada cai no chão e plugins de morte (roubo de dinheiro do UskMechanics, K/D) não são acionados. O totem funciona normalmente.
- Itens de kit levam uma marca invisível. Fora de uma partida, item marcado some ao ser pego, clicado ou encontrado no inventário ou no baú do fim.
- Durante o duelo não dá para dropar itens, abrir baú, baú do fim ou qualquer outro container, nem mexer em moldura, suporte de armadura, aldeão ou entidade com inventário.
- Flecha e tridente de uma partida só voltam para quem está nela. Com o próprio inventário, cada um só recolhe as próprias flechas.

**Arena**
- Só quem duela com kit, na própria arena e com a luta valendo, mexe em blocos. Bloco quebrado não dropa e container não quebra.
- Quem está fora da partida não abre container de arena, não tira disco, livro ou planta, não colhe nada e não usa hopper encostado na arena. Como a arena volta ao original, qualquer um desses viraria fonte infinita de itens.
- Explosão, fogo, líquido, pistão e bloco que cai não atravessam a borda da arena. Explosão de dentro não dropa bloco.
- Mob não nasce naturalmente na arena e, se morrer lá, não deixa drop nem XP.
- A regeneração compara bloco a bloco fora da thread principal e reescreve só o que mudou, em lotes por tick, com duas passadas. Depois restaura placas, banners e containers e apaga o que a partida deixou: itens, flechas, TNT, blocos caindo e mobs de ovo. Pets, mobs com nome e mobs presos na guia nunca são apagados.
- Se o servidor cair no meio, a arena fica marcada e é regenerada no próximo início.

**Jogadores**
- Não dá para entrar em duelo em combate (15 s depois de dano de outro jogador), caindo, pegando fogo, na lava, planando, num veículo ou dormindo. Isso impede usar o duelo para fugir de uma luta ou de uma queda. No fim, o jogador volta exatamente para onde estava.
- Durante o duelo só passam os comandos liberados em `allowed-commands`. Nenhum teleporte de fora funciona, só pérola e chorus dentro da arena, e ninguém sai da região. Pérola lançada antes do fim da partida não puxa ninguém de volta depois.
- Quem sai do servidor durante o duelo perde e volta ao estado de antes na hora.
- Ninguém de fora entra numa arena em uso, nem andando, de pérola, de veículo ou por teleporte. Pets também não. Dano e poção de quem está fora não pegam em quem duela, e vice-versa.
- O espectador fica no modo espectador preso perto da arena: não usa o teleporte do modo espectador, não abre inventários e não leva dano.
- Contra farm de rating com conta alternativa, duelo entre dois jogadores com o mesmo IP não conta rating nem estatística (`same-ip-no-stats`).

## Ficou de fora de propósito

- **Party, duelo em time e apostas** (de item ou dinheiro). São as partes onde mais costuma aparecer duplicação e golpe, e não eram necessárias. Dá para acrescentar depois.
- **Placas e cabeças na arena.** O conteúdo delas fica guardado em memória a partir da primeira partida. Se o servidor reiniciar com uma placa da arena quebrada e sem regenerar, o texto dela não volta. Containers, que guardam itens, são salvos em disco.

## Build

```
mvn package
```

O jar sai em `target/UskDuels-1.0.0.jar`. Ele usa o PlaceholderAPI se estiver instalado e baixa o driver do SQLite sozinho na primeira vez que liga.
