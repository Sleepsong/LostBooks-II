# Ad-lib tags

## Syntax

| Text | Result |
|---|---|
| `@noun.name;` | A random word of this tag |
| `@c.noun;` | The same, but the first letter is capitalised |
| `#a; @noun;` | `a` or `an`, depending on the next word. `#A;` is capitalised. Only works in texts with at least one tag |
| `@hero=noun.name;` | A random word which is remembered for the rest of the text |
| `@hero;` | Repeats that word, or `@c.hero;` with a capital letter |
| `@@noun;` | Displays `@noun;` without replacing it |

Anything which is not a known tag is left alone, so `me@home;` stays as it is. Only the books in the `adLib` folder replace
unknown tags by made up words.

Books in the `adLib` folder can also declare their words at the very top, one per line and in front of the title:
`hero = noun.name;`

## Tags

| Tag | Words |
|---|---|
| `noun` | All of `noun.bodypart`, `noun.living`, `noun.object` and `noun.place` |
| `noun.plural` | The same, but plural. Each of the four has a plural, too, e.g. `noun.living.plural` |
| `noun.name`, `noun.pronoun`, `noun.pronoun.possessive` | Names of people, and what to call them otherwise |
| `verb` (or `verb.infinitive`), `verb.past`, `verb.present` | Verbs |
| `adjective`, `adverb`, `exclamation` | Other words |
| `random` | A made up word |
| `random.number`, `random.digit`, `random.letter` | 1 to 9, 0 to 9, a to z |
| `random.color`, `random.color.readable`, `random.format`, `random.format.readable` | Random formatting. The readable ones avoid colours and effects which are hard to read |
| `player.nearest`, `player.nearest.other`, `player.random` | The name of a player. `other` is the second nearest one |
| `entity...`, `creature...`, `monster...`, `animal...` | The same for other entities within 64 blocks |
| `entity` | Whoever the text belongs to |
| `world`, `world.dimension` | The name of the world and dimension |

`/lostbooks tags` lists all of them, including your own. Try them with `/lostbooks test <text>`.

## Adding words and tags

Tags are defined by JSON files. There are two places for them, which use the same format:

- **Data packs:** `data/<namespace>/lostbooks/adlib/<any name>.json`. Best for sharing, for other mods, and for words which
  belong to one world.
- **Config folder:** `config/LostBooks/words/<any name>.json`. Applies to all worlds and takes precedence over data packs.

Use `/reload` to load your changes. Mistakes are reported in the log, and the rest of the file is still used. Only the server
needs these files, it sends the words to the players.

```json
{
	"noun.name": ["Jim", "Bob"],
	"noun.food": ["bread", "golden apple"],
	"greeting": ["Hello", "Good day, @noun.name;"]
}
```

This adds two names to an existing tag and creates the tags `@noun.food;` and `@greeting;`. As you can see, words may contain
tags themselves. The names of tags consist of letters, digits and `_ . / : -`.

The long form has some more options:

```json
{
	"replace": ["noun.name"],
	"words": {
		"noun.name": ["Jim", { "text": "Bob", "weight": 5 }],
		"noun.food": ["bread", "golden apple"]
	},
	"combine": {
		"noun": ["noun.food"]
	}
}
```

| Option | Effect |
|---|---|
| `replace` | Removes all words previously added to these tags. `true` does so for all tags in this file |
| `weight` | How often the word is chosen compared to the others, which have a weight of 1 |
| `combine` | `@noun;` will also use the words of `@noun.food;` |

The `.words` files of older versions still work. They are read from `config/LostBooks/words` as well as from their previous
location, `config/LostBooks/adLib/words`.

## Where and when tags are replaced

| Text | When |
|---|---|
| Chat messages, `/say`, `/me`, `/msg` | Once, when the message is sent |
| `/tellraw`, `/title`, boss bars and messages of other mods | Once, when the message is sent. All players see the same words |
| Books of this mod | Once, when the book is found |
| Books written by players: title and content | Once, when the book is signed |
| Items: name, lore, books of other mods and data packs | Once, when they are generated as loot or enter the inventory of a player |
| Signs | Once, when the player has finished writing, or when a sign placed by a structure or command is loaded |
| Names of mobs | Once, when the mob is named. Name tags keep their tags, so every mob gets a different name |
| MCA Reborn: everything villagers say | **Each time** it is said |
| Easy NPC: dialogue and answers | **Each time** the dialogue is opened |
| Other NPCs which talk using the chat | **Each time** they say something |

Each of these can be disabled in the config.

These are left alone on purpose:

- names of players, the text of menus and buttons, and the answers you can give to villagers of MCA Reborn
- books which have not been signed yet, and text while it is being edited
- the output of `/data` and `/lostbooks`, so you are able to look up which tags have been used

A few things to know:

- The title of a book signed by a player is limited to 32 characters by Minecraft, and shortened if the words are longer.
- Players can use tags as well. If you do not want that, disable `chat`, `signs` or `items` in the config of the server.

## For mod developers

NPC mods can support ad-lib tags by passing their text to `toast.lostbooks.api.AdLibs.resolve(text, reader)` when it is shown.
New words are chosen with each call. If there are no tags, the same object is returned.
