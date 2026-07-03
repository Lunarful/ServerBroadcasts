# ServerBroadcasts

A production-ready, fully configurable auto-broadcast plugin for **Paper 1.21.x** servers
(built and tested against the 1.21 API line, which covers 1.21.11), written in **Java 21**.

Rotates configurable, multi-line broadcast messages on a timer — Discord reminders, vote
reminders, store (`/buy`) reminders, rules, seasonal announcements, new-player tips, event
notices, or anything else you want. Every message supports legacy color codes, hex colors,
and full MiniMessage formatting (gradients, rainbow, etc.), mixed freely in the same line.
PlaceholderAPI is supported automatically if it's installed — no configuration needed.

## Features

- ⏱ Configurable broadcast interval (default: 300 seconds / 5 minutes)
- 🔁 In-order rotation or random selection
- 📝 Multi-line broadcasts, any number of them, each individually enable/disable-able
- 🎨 Legacy `&` codes, `&#RRGGBB` hex, and native `<minimessage>` tags — all in one line if you want
- 🧩 Automatic PlaceholderAPI support (soft dependency — works fine without it too)
- 🔧 `{discord}` / `{vote}` / `{store}` reusable placeholder tokens
- ♻️ Live reload with `/serverbroadcast reload` — no restart needed
- 🎛 Runtime toggle, manual single-broadcast trigger, and id listing commands
- 🔐 Proper permission nodes for every admin action
- 📦 Clean, documented, modular codebase (model / util / manager / command packages)

## Commands

| Command | Description | Permission |
|---|---|---|
| `/serverbroadcast reload` | Reload config.yml and restart the timer | `serverbroadcast.reload` |
| `/serverbroadcast toggle` | Enable/disable auto-broadcasting at runtime | `serverbroadcast.admin` |
| `/serverbroadcast send <id>` | Immediately send one configured broadcast | `serverbroadcast.admin` |
| `/serverbroadcast list` | List all configured broadcast ids | none |
| `/serverbroadcast help` | Show the command list | none |

Aliases: `/sb`, `/broadcasts`, `/servb`

## Permissions

| Permission | Default | Grants |
|---|---|---|
| `serverbroadcast.reload` | op | `/serverbroadcast reload` |
| `serverbroadcast.admin` | op | Everything, including reload |

## Configuration

Everything lives in `plugins/ServerBroadcasts/config.yml`, generated on first run. Key sections:

```yaml
settings:
  enabled: true
  interval-seconds: 300
  random-order: false

placeholders:
  discord: "https://discord.gg/yourinvite"
  vote: "https://yourserver.com/vote"
  store: "https://yourstore.tebex.io"

broadcasts:
  - id: discord
    enabled: true
    lines:
      - "<gradient:#5865F2:#7289DA>Join our Discord community!</gradient> &7{discord}"
  - id: vote
    enabled: true
    lines:
      - "&a&lVOTE &r&7- Voting only takes 30 seconds!"
      - "&7Vote now: &f{vote}"
```

Add, remove, reorder, or disable any broadcast entry freely. Only `enabled: true` entries with
at least one line are included in the rotation. Run `/serverbroadcast reload` after editing.

### Formatting reference

| Style | Example | Result |
|---|---|---|
| Legacy | `&aHello &lWorld` | Green "Hello", bold green "World" |
| Hex | `&#39FF14Neon green text` | Custom neon-green colored text |
| MiniMessage | `<gradient:blue:aqua>Cool gradient</gradient>` | Smooth blue→aqua gradient |
| PlaceholderAPI | `%player_name% joined!` | Expands per-recipient if PlaceholderAPI is installed |

All four can appear in the same line.

## Building from source

Requires **Java 21** and **Maven**.

```bash
git clone <your-repo-url>
cd ServerBroadcasts
mvn clean package
```

The compiled plugin is output to `target/ServerBroadcasts.jar`.

### No local Java/Maven? Build in the cloud instead

This project includes a ready-to-use GitHub Actions workflow
(`.github/workflows/build.yml`). Push this repo to GitHub (e.g. via GitHub Desktop), open the
**Actions** tab, and it will compile automatically — download the finished jar from the run's
**Artifacts** section. No local installs needed.

## Installing

1. Drop `ServerBroadcasts.jar` into your server's `plugins/` folder.
2. Start (or restart) the server — `config.yml` is generated automatically.
3. Edit `plugins/ServerBroadcasts/config.yml` to your liking.
4. Run `/serverbroadcast reload` to apply changes without restarting.

## Notes

- **PlaceholderAPI** is entirely optional. If it's not installed, `%placeholder%` tokens are
  simply left as plain text — nothing breaks.
- **Folia**: this plugin uses the standard Bukkit global scheduler
  (`Bukkit.getScheduler().runTaskTimer`), which is appropriate for regular Paper servers.
  Folia servers use a different regionized scheduler API and are not covered by this build.
- Malformed MiniMessage syntax in a single broadcast line degrades gracefully (sends as plain
  text) rather than breaking the whole scheduled broadcast.
