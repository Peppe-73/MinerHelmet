# MinersHelmet

A Spigot/Paper plugin for Minecraft 1.21+ that adds a craftable **Miner's Helmet**:
while you wear it, a light follows you and lights up where you look.

Developer: **Peppe-73** — https://github.com/Peppe-73/MinerHelmet

## Features

- Head light that moves with the player, plus a softer beam where the player looks
- Invisible light blocks, removed as soon as you move away or take the helmet off
- Never touches LIGHT blocks already placed in the world; works with many players at once
- No client mods or resource packs needed
- Italian and English language files

## Recipe

Shapeless: **Leather Helmet + Redstone Torch**, anywhere on the crafting grid.

## Commands

| Command | Description | Permission |
|---|---|---|
| `/mh give [player]` | Give the helmet to yourself or another player | `minershelmet.admin` |
| `/mh reload` | Reload config and language files | `minershelmet.admin` |

Aliases: `/minershelmet`, `/mhelmet`, `/mh`

## Permissions

| Permission | Description | Default |
|---|---|---|
| `minershelmet.wear` | Use the helmet light | everyone |
| `minershelmet.craft` | Craft the helmet | everyone |
| `minershelmet.admin` | Use `/mh` commands | op |

## Configuration

See `src/main/resources/config.yml`. Main options: `light.level`, `light.beam-level`,
`light.max-distance`, `language`, `recipe.enabled`. Apply changes with `/mh reload`.

## Build

Java 21 and Maven:

```
mvn clean package
```

The plugin jar is created in `target/`. GitHub Actions builds it automatically on every push.
