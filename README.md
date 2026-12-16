# UskMC

Servidor de Minecraft do UskMC.

## Organização dos plugins

### Pasta `plugins/`

A pasta `plugins/` é onde ficam **todos os plugins do servidor juntos**, prontos para uso: os plugins de terceiros (por exemplo Geyser e Floodgate) e os `.jar` já buildados dos nossos plugins customizados.

### Regra: cada plugin customizado tem a sua própria pasta

Todo plugin customizado **tem que ter uma pasta própria** na raiz do repositório, com o nome do plugin. Essa pasta é onde fica o código do plugin e é **nela que o plugin é buildado**.

Depois de buildar, o `.jar` gerado vai para a pasta `plugins/`, junto com os outros plugins.

```
UskMC/
├── plugins/            # todos os plugins juntos (.jar prontos)
│   ├── Geyser.jar
│   ├── Floodgate.jar
│   └── MeuPlugin.jar   # .jar buildado a partir de MeuPlugin/
└── MeuPlugin/          # pasta própria do plugin customizado (código e build)
```

Resumindo:

- **Plugin customizado novo** → cria uma pasta própria para ele e builda lá dentro.
- **Plugin pronto para o servidor** → fica na pasta `plugins/`.

## Plugins customizados

| Pasta | O que faz | Depende de |
|---|---|---|
| `UskLogin/` | Login por senha (servidor em modo offline, sem Velocity); Bedrock entra direto via Floodgate | — (Floodgate opcional) |
| `UskClans/` | Clãs | Vault, PlaceholderAPI |
| `UskHomes/` | Homes pessoais e de clã (base para o /tpa) | Vault, UskClans |
| `UskBreakIn/` | Invasões | Vault (UskClans opcional) |
| `UskAssist/` | Menus em inventário para Java | Vault (PlaceholderAPI opcional) |
| `UskBedrockAssist/` | Menus em formulário para Bedrock | Vault, Floodgate |
| `UskMechanics/` | Mecânicas próprias (boss raid, arenas) | Vault |
| `UskServerCore/` | Painel de admin | Vault |
| `UskEventos/` | Item de skin aleatória para eventos | — |
| `UskDuels/` | Duelos 1v1: kits, fila, espectador, rating e arenas que se regeneram sozinhas | — (PlaceholderAPI opcional) |

## Como buildar

Precisa de JDK 21 e Maven. Dentro da pasta do plugin:

```
mvn package
```

O `.jar` sai em `target/` e vai para `plugins/`. Ordem quando for buildar tudo: `UskClans` e `UskHomes` primeiro com `mvn install` (os outros usam os dois como dependência), depois o resto com `mvn package`.

## Plugins de terceiros em `plugins/`

- **Vault** 1.7.3: ponte de economia e permissões
- **PlaceholderAPI** 2.12.3: exigido pelo UskClans
- **EssentialsX** 2.22.0: economia do Vault. No servidor, os comandos de home e tpa dele ficam em `disabled-commands` (home, homes, sethome, delhome, tpa, tpahere, tpaccept, tpdeny, tpacancel, tpaall, tpauto, tptoggle), porque o /home é do UskHomes.
