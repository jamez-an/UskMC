# UskLogin 2.0

Login por senha para servidor **Paper em modo offline, sem Velocity/BungeeCord**.
Reescrita do UskLogin 1.0 (que dependia do UskLoginProxy no Velocity).

## Instalar
1. Apague o `usklogin-1.0.0.jar` antigo, se tiver.
2. Coloque `target/UskLogin-2.0.0.jar` em `plugins/` e reinicie.
3. Na primeira vez, o servidor baixa sozinho o driver do SQLite (precisa de internet).

Contas do 1.0 (`plugins/UskLogin/usklogin.db`) continuam valendo: a senha antiga, que estava em
texto puro, é trocada por hash no primeiro login de cada jogador.

## Comandos
| Comando | Quem | O que faz |
|---|---|---|
| `/register <senha> <senha>` (`/reg`) | jogador | cria a conta |
| `/login <senha>` (`/l`) | jogador | entra |
| `/changepassword <atual> <nova>` | jogador | troca a senha |
| `/logout` | jogador | sai da conta sem desconectar |
| `/usklogin reload` | admin | recarrega a config |
| `/usklogin info <nick>` | admin | mostra se tem conta e o último login |
| `/usklogin unregister <nick>` | admin | apaga a conta (o jogador registra de novo) |
| `/usklogin setpassword <nick> <senha>` | admin | define a senha de alguém |

Permissão de admin: `usklogin.admin` (padrão: OP). Os comandos de admin funcionam no console.

## Proteções
- Senha com PBKDF2-HMAC-SHA256 (210 mil iterações, sal aleatório), calculada fora da thread principal.
- Sem login: não anda, não fala, não usa comandos, não mexe em inventário/blocos, não toma nem dá dano,
  mobs não miram nele e fica cego (não vê coordenadas nem a base). Expulso por tempo ou por errar a senha.
- Nick com outra capitalização de uma conta existente (`steve` × `Steve`) é recusado.
- Segunda conexão com o nick de quem já está logado é recusada (não derruba quem está jogando).
- Linhas `issued server command: /login ...` são removidas do console.
- Sessão por IP (`session-minutes`): voltar do mesmo IP logo depois não pede senha.
- Jogadores Bedrock (Geyser + Floodgate) entram sem senha, verificados pela conta Xbox.

Login automático para conta original (Java) **não** está incluso: sem proxy isso exige
interceptar o protocolo de login, como o FastLogin faz.

## Compilar
JDK 21+ e Maven: `mvn package` → `target/UskLogin-2.0.0.jar`.
