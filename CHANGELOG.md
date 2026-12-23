# Changelog

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [3.0.0] - Unreleased

First version for Minecraft 1.20.1 (Forge) and 1.21.1 (NeoForge). Books and words made for older versions still work.

### Added
- Custom ad-lib words and tags, using data packs or JSON files, see [docs/ADLIBS.md](docs/ADLIBS.md)
- Ad-lib tags work in chat, commands, all books, signs, and the names of mobs and items
- Ad-lib tags work in the dialogue of MCA Reborn and Easy NPC, with new words each time it is shown
- Ad-lib tags may be used in words, repeated (`@hero=noun.name;`), and escaped (`@@noun;`)
- Books can grant advancements, and the criterion `lostbooks:read_book` is triggered by reading any book ([#6])
- `in_order` works: the volumes of a series are found one after another
- `/lostbooks give`, `/lostbooks tags` and `/lostbooks test`
- The chance of finding dusty books in chests can be changed by data packs
- Mobs and biomes in book properties can be given by their id or tag

### Changed
- `/lbreset` and `/lbnbt` are now called `/lostbooks reset` and `/lostbooks data`. The old names still work
- `/reload` loads all changes made to books and words
- The included books no longer overwrite your own changes to them
- Players are remembered by their UUID instead of their name
- The settings have moved to `config/lostbooks-common.toml` and `config/lostbooks-client.toml`

### Fixed
- Dedicated servers crashed when starting ([#8])
- The game crashed when opening a book ([#3])
- The log was flooded by mods which list all trades, such as Just Enough Resources ([#4])
- Books were broken by formatting ([#7])
- Mobs did not drop any books on dedicated servers
- `lostBookCaptureRate` had the opposite effect
- `tradeChance`, `maxBookCost` and the biomes of books were ignored or slightly off
- `#a;` chose the wrong article in front of formatted words

[#3]: https://github.com/WinDanesz/LostBooks-II/issues/3
[#4]: https://github.com/WinDanesz/LostBooks-II/issues/4
[#6]: https://github.com/WinDanesz/LostBooks-II/issues/6
[#7]: https://github.com/WinDanesz/LostBooks-II/issues/7
[#8]: https://github.com/WinDanesz/LostBooks-II/issues/8

## Older versions

See the branch `1.12.2`.
