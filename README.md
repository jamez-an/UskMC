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
