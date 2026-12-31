# SongsOfWar — Paper Plugin

A community-made Minecraft Paper plugin inspired by the *Songs of War* animated series by Squared Media. It focuses on Song orders, Ardoni-style weapons, and player abilities. It does **not** add music or boss fights.

> **Project status:** early prototype. The source is prepared for GitHub and includes a CI build workflow, but the plugin has not yet been compiled and tested against a live Paper 1.21.11 server. Treat gameplay and API compatibility as unverified until the GitHub Actions build and in-game testing pass.

## Features

- `/songs start` enables the game and gives online players without a Song a random regular Song and an Ardoni sword.
- Players who join after the game starts receive a regular Song if they do not already have one.
- Four Song orders: Aggressium, Protisium, Mobilium, and Supporium.
- Prime/legendary Song variants distributed by an admin.
- Three prototype abilities per Song order, with cooldowns and particle effects.
- Sword and staff item commands.
- Song and weapon identification through Persistent Data Container tags.
- Game-started state is saved in `config.yml`.

## Requirements

- Minecraft **Paper 1.21.11**
- **Java 21** (for building and running)
- Gradle 8.14.3 or a compatible Gradle 8.x release

## Build locally

From the repository root:

```bash
gradle clean build
```

The plugin JAR is generated under:

```text
build/libs/
```

GitHub Actions also builds the project on pushes and pull requests. Download the `SongsOfWar-Paper-1.21.11` artifact from the workflow run's **Artifacts** section after a successful build.

## Install on a server

1. Build the project or download the successful GitHub Actions artifact.
2. Copy the generated JAR into your Paper server's `plugins/` folder.
3. Start or restart the server.
4. Run `/songs start` as an operator or a player with `songsofwar.admin`.

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/songs start` | Starts the game and gives online players without a Song a random regular Song and sword. | `songsofwar.admin` |
| `/songs stop` | Disables Song abilities and automatic starter Songs for new joins. Does not remove items. | `songsofwar.admin` |
| `/songs give <player> <order>` | Gives a regular Song. | `songsofwar.admin` |
| `/songs givelegendary <player> <order>` | Gives a Prime/legendary Song. | `songsofwar.admin` |
| `/songs weapon <player> <sword|staff>` | Gives an Ardoni weapon. | `songsofwar.admin` |
| `/songs list` | Lists available Song orders. | Public |
| `/songs reload` | Reloads the config. | `songsofwar.admin` |

Valid orders: `aggressium`, `protisium`, `mobilium`, `supporium`. The `/songs give` command also accepts an `_prime` suffix, for example `/songs give Alex aggressium_prime`.

## Ability controls

Hold a Song item in your main hand:

- **Shift + right-click:** cycle to the next ability.
- **Right-click:** cast the selected ability.

Prime Songs use the same prototype ability set with stronger effects and shorter base cooldowns.

## Configuration

`config.yml` currently stores whether the game is started:

```yaml
game-started: false
```

## Known limitations

- This is a first gameplay prototype, not a complete or frame-accurate recreation of every Song, weapon, or ability in the series.
- Protisium's protective area currently protects the caster and players marked with the `songs_ally` scoreboard tag.
- Weapon items currently use vanilla materials and names. A resource pack is needed for custom models and textures.
- Song assignment is random and does not yet include a class-selection menu or persistent player-specific assignment database.
- Build and test against the exact Paper 1.21.11 API before using it on a public server.

## Contributing

Bug reports and pull requests are welcome. Please include your Paper build, Java version, reproduction steps, and relevant server logs when reporting a bug. See [CONTRIBUTING.md](CONTRIBUTING.md).

## License and attribution

The source code in this repository is released under the MIT License; see [LICENSE](LICENSE). This is an unofficial fan-made project and is not affiliated with or endorsed by Squared Media. *Songs of War*, its characters, names, and original assets belong to their respective rights holders. Do not include copyrighted soundtrack, textures, models, or other series assets without permission.
