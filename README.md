# Lost Books II

Adds completely configurable pre-written and procedurally generated books as mob drops, chest loot and librarian trades.
It also brings the random words of its ad-lib books to chat, signs, names and the dialogue of NPCs.

Lost Books II is the continuation of FatherToast's Lost Books mod for Minecraft 1.7.10.

| Minecraft | Mod loader | Java | File |
|---|---|---|---|
| 1.20.1 | Forge 47.4 or newer | 17 | `LostBooks-II-forge-1.20.1-<version>.jar` |
| 1.21.1 | NeoForge 21.1 | 21 | `LostBooks-II-neoforge-1.21.1-<version>.jar` |

The version for Minecraft 1.12.2 can be found in the branch `1.12.2`. The mod has to be installed on both the server and the
clients. All changes are listed in the [changelog](CHANGELOG.md).

## Books

The first time the game is started, all included books are unpacked to `config/LostBooks`. Edit or delete them, or add your own:

| Folder | Content |
|---|---|
| `common` | Books which can be found any number of times |
| `unique` | Books which every player finds only once. The numbered volumes of a series (`1.book`, `2.book`, ...) are found in order |
| `adLib` | Stories with random words. Unknown tags are replaced by made up words here |
| `words` | Your own words, see [Ad-lib tags](docs/ADLIBS.md) |

A `.book` file consists of the title, the author and the text, starting on the first, second and third line. An optional `.txt`
file of the same name defines its weight, the mobs and biomes it is found in, and an advancement granted for opening it. All of
these properties are explained in `common/howTo.txt`. Use `/reload` to load your changes.

Written books which despawn are not lost forever, either: they may be found again by somebody else.

## Ad-lib tags

`Hello @noun.name;, have you seen #a; @adjective; @noun.living;?` becomes `Hello Rose, have you seen an invisible cow?`

- **Everywhere:** they work in chat messages, commands, books, signs, and the names of mobs and items.
- **Customisable:** add words and new tags using data packs or JSON files.
- **Consistent:** the words are chosen once, when the text is created, so everybody reads the same.
- **Except for NPCs:** the dialogue of [MCA Reborn](https://modrinth.com/mod/minecraft-comes-alive-reborn) and
  [Easy NPC](https://modrinth.com/mod/easy-npc) uses new words each time it is shown.

Everything else, including the complete list of tags, is explained in [docs/ADLIBS.md](docs/ADLIBS.md).

## Commands

All of them require permission level 2 (cheats).

| Command | Effect |
|---|---|
| `/lostbooks give <targets> <book>` | Gives a certain book, e.g. `unique/higgins/1` |
| `/lostbooks reset [targets]` | Lets players find all unique books again (formerly `/lbreset`) |
| `/lostbooks data` | Shows the data of the held item (formerly `/lbnbt`) |
| `/lostbooks tags [tag]` | Lists all ad-lib tags, or the words of one of them |
| `/lostbooks test <text>` | Shows what becomes of a text containing ad-lib tags |

## Settings

`config/lostbooks-common.toml` contains the drop rate, the weight of each kind of book, trades, and where ad-lib tags are
replaced. `config/lostbooks-client.toml` contains the options of the book screen.

## Data packs

- **Chest loot:** override `data/lostbooks/loot_modifiers/dusty_books.json` to change the chance of finding a dusty book in each
  loot table.
- **Advancements:** the criterion `lostbooks:read_book` is triggered when a player opens a written book. All conditions are
  optional, and an asterisk stands for any text:

  ```json
  {
  	"criteria": {
  		"read": {
  			"trigger": "lostbooks:read_book",
  			"conditions": { "book": "unique/higgins/*", "title": "*Journal*", "author": "*" }
  		}
  	}
  }
  ```

## Building

`./gradlew build` creates both files in `forge-1.20.1/build/libs` and `neoforge-1.21.1/build/libs`. It requires Java 21.

| Folder | Content |
|---|---|
| `core` | Books, words and the replacement of tags. Independent of Minecraft, tested by `./gradlew :core:test` |
| `shared` | Everything which is the same in all versions of Minecraft. It is compiled once for each of them |
| `forge-1.20.1`, `neoforge-1.21.1` | The package `platform`, which contains whatever differs |

`./gradlew :neoforge-1.21.1:runGameTestServer` runs the tests which need a game, `runClient` starts the game itself. The same
tasks exist for `forge-1.20.1`.

### Packages

The finished mod does not contain any of these, and only needs Minecraft and the mod loader.

| Package | Version | Used for |
|---|---|---|
| Gradle | 8.14.3 | Building |
| ModDevGradle (`net.neoforged.moddev`, `net.neoforged.moddev.legacyforge`) | 2.0.151 | Building, downloads Minecraft and its libraries |
| Minecraft Forge | 1.20.1-47.4.29 | Forge version |
| NeoForge | 21.1.268 | NeoForge version |
| Mixin annotation processor (`org.spongepowered:mixin`) | 0.8.5 | Building the Forge version |
| Gson (`com.google.code.gson:gson`) | 2.10.1 | Building and testing `core`, part of Minecraft |
| JUnit (`org.junit.jupiter:junit-jupiter`, `org.junit.platform:junit-platform-launcher`) | 5.10.2 | Testing `core` |
