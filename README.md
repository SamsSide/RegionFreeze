# RegionFreeze

A utility plugin for servers and server administrators: freeze block updates and block clicks inside WorldGuard regions.

## What it does

RegionFreeze adds two [WorldGuard](https://enginehub.org/worldguard) region flags.

- **`freeze-physics`**: set it to `deny` on a region and the blocks on a configurable list stop reacting
  to block updates there. The default list covers grass, ferns, flowers, berry bushes, saplings and other
  plants. Decorative "floating" plants in a built spawn stay put when a player picks berries next to them
  or a neighbouring block changes. Redstone, water, doors and every block that isn't on the list behave
  normally.
- **`freeze-interact`**: set it to `deny` on a region and players can't right-click the blocks on a
  configurable list. By default that's every trapdoor. They get a short action-bar message
  ("You can't use that here."). Staff with `regionfreeze.bypass` (OP by default) can still use them.

Example: a spawn has short grass and poppies resting on a block that was removed, so they float. Without
the flag, picking berries from the sweet berry bush beside them sends a block update and the plants pop off.
After `/rg flag spawn freeze-physics deny` they stay where they are.

Both flags default to **allow**, so a region without them behaves like vanilla. Region priority,
inheritance and `__global__` work as they do for any WorldGuard flag.

Bedrock players (Geyser/Floodgate) see no difference: the click is cancelled on the server and the action
bar message shows on Bedrock too.

## Requirements

- Paper **26.3** (or a fork of it)
- Java **25**
- WorldGuard **7.0.x** (required; RegionFreeze won't load without it)

## Install

1. Download `RegionFreeze-<version>.jar` from the [Releases](https://github.com/SamsSide/RegionFreeze/releases) page.
2. Put it in the server's `plugins/` folder, next to WorldGuard.
3. **Restart** the server. Don't use `/reload` or a plugin manager: WorldGuard only accepts new flags at
   server start. If RegionFreeze is loaded later, it logs
   `Flags must be registered at server start — restart the server` and the flags stay disabled until a restart.

On startup the console shows `Registered WorldGuard flags: freeze-physics, freeze-interact`.

## Usage

```
/rg flag <region> freeze-physics deny     # listed blocks in the region ignore block updates
/rg flag <region> freeze-interact deny    # players can't right-click listed blocks in the region
/rg flag <region> freeze-physics          # remove the flag again
```

Look at a block and run `/regionfreeze check` to see whether it is frozen or blocked there, and why.

## Commands and permissions

All permissions default to **op**.

| Command | Permission | Console | What it does |
| --- | --- | --- | --- |
| `/regionfreeze` (alias `/rfreeze`) | `regionfreeze.use` | yes | Lists the sub-commands you're allowed to use |
| `/regionfreeze reload` | `regionfreeze.reload` | yes | Reloads `config.yml` and `messages.yml` (new keys are merged in) and applies the new block lists |
| `/regionfreeze check` | `regionfreeze.check` | no | Looks at the block you're aiming at (up to 8 blocks away) and shows the block type, what `freeze-physics` and `freeze-interact` resolve to there, whether the type is on each list, the result, and whether you have bypass |

| Permission | What it allows |
| --- | --- |
| `regionfreeze.use` | Use `/regionfreeze` |
| `regionfreeze.reload` | `/regionfreeze reload` |
| `regionfreeze.check` | `/regionfreeze check` |
| `regionfreeze.bypass` | Ignore `freeze-interact`: use blocked blocks anyway. (Physics isn't player-driven, so there's no bypass for it.) |

Tab-complete only offers the sub-commands you have permission for.

## Configuration (`config.yml`)

```yaml
# Do not edit config-version: the plugin uses it to merge new keys into this file on update.
config-version: 1

physics:
  # Blocks that ignore block updates where freeze-physics is deny.
  # A block name (SHORT_GRASS: any case, "minecraft:" optional) or a block tag ("#minecraft:flowers").
  # An unknown name or tag is skipped with a console warning:
  #   Unknown material or tag '<entry>' in physics.materials — skipped
  materials:
    - "SHORT_GRASS"
    - "TALL_GRASS"
    - "FERN"
    - "LARGE_FERN"
    - "SWEET_BERRY_BUSH"
    - "DEAD_BUSH"
    - "BUSH"
    - "FIREFLY_BUSH"
    - "SHORT_DRY_GRASS"
    - "TALL_DRY_GRASS"
    - "LEAF_LITTER"
    - "PINK_PETALS"
    - "WILDFLOWERS"
    - "#minecraft:flowers"
    - "#minecraft:saplings"

interact:
  # Blocks players can't right-click where freeze-interact is deny. Same format as above.
  materials:
    - "#minecraft:trapdoors"
  # Minimum time in milliseconds between two "interact-denied" messages to the same player.
  # Must be 0 or more; a negative or non-numeric value falls back to 1000 with a warning.
  message-cooldown-ms: 1000

# Log each blocked interaction to the console. Physics is never logged: it fires far too often.
debug: false
```

Every block type in the default list exists on 26.3, so none had to be dropped.

When the plugin updates and adds keys, they are merged into your existing `config.yml` and `messages.yml`
on start or reload. Your own values are kept, and the old file is copied to `<file>.v<old version>.bak` first.
If a file has broken YAML, a reload keeps the previous settings and tells you which file failed. At
startup, broken YAML in either file stops RegionFreeze from enabling, so both flags stop working until the
file is fixed and the server is restarted. Check the console after editing.

## Messages (`messages.yml`)

Every message players see lives in `messages.yml`.

- Use [MiniMessage](https://docs.advntr.dev/minimessage/format.html) tags (`<red>`, `<gradient:red:blue>`)
  or legacy `&` codes (`&c`, `&l`). Both work in the same message.
- `<prefix>` is replaced with the `prefix` value in every message.
- An empty value (`""`) means that message is not sent at all. For example, set `interact-denied: ""` to block
  clicks silently.
- `interact-denied` is shown in the **action bar**. Every other message goes to chat.

| Key | Default | Placeholders |
| --- | --- | --- |
| `prefix` | `<gray>[<aqua>RegionFreeze</aqua>]</gray> ` | |
| `no-permission` | `<prefix><red>You don't have permission to do that.` | |
| `unknown-subcommand` | `<prefix><red>Unknown sub-command. Use <white>/regionfreeze</white>.` | |
| `help-header` | `<prefix><white>Commands:` | |
| `help-reload` | `<gray>/regionfreeze reload <dark_gray>- <white>reload config and messages` | |
| `help-check` | `<gray>/regionfreeze check <dark_gray>- <white>check the block you are looking at` | |
| `reload-success` | `<prefix><green>Reloaded. <white><physics></white> physics and <white><interact></white> interact block types loaded.` | `<physics>`, `<interact>` |
| `reload-failed` | `<prefix><red>Reload failed: <white><error></white>. The previous settings are still in use.` | `<error>` |
| `player-only` | `<prefix><red>Only players can use this.` | |
| `check-no-block` | `<prefix><red>Look at a block within 8 blocks.` | |
| `check-header` | `<prefix><white><block></white> at <gray><x>, <y>, <z></gray>` | `<block>`, `<x>`, `<y>`, `<z>` |
| `check-physics` | `<gray>freeze-physics: <white><flag></white>, on the list: <white><listed></white> → <result>` | `<flag>`, `<listed>`, `<result>` |
| `check-interact` | `<gray>freeze-interact: <white><flag></white>, on the list: <white><listed></white> → <result>` | `<flag>`, `<listed>`, `<result>` |
| `check-bypass` | `<gray>You have <white>regionfreeze.bypass</white>, so you can still use it.` | |
| `interact-denied` | `<red>You can't use that here.` | (action bar) |

The words filled into `<flag>`, `<listed>` and `<result>` are messages too: `value-deny` (`deny`),
`value-allow` (`allow`), `value-unset` (`not set`), `value-yes`, `value-no`, `result-frozen`,
`result-not-frozen`, `result-blocked` and `result-not-blocked`.

`/regionfreeze check` shows `allow` wherever no region sets the flag, because WorldGuard reports the
flag's default value (allow). `not set` only appears if the flag is unavailable: it failed to register,
or another plugin had already registered a flag of that name with no default.

## Notes

- **Redstone still works.** A lever or a redstone signal still toggles a trapdoor in a `freeze-interact` region.
  The flag only stops players right-clicking it. Left-clicks, pressure plates and other physical actions are
  not affected either.
- **Wind charges can still toggle trapdoors.** A wind charge bursting next to a trapdoor isn't a right-click.
  Deny WorldGuard's `wind-charge-burst` flag in the region if that matters.
- **Only the click on the block is cancelled.** The plugin leaves the item in hand alone. As in vanilla,
  right-clicking a trapdoor while holding food doesn't eat: sneak to eat while aiming at one. Paper may also
  cancel placing a block against a blocked trapdoor. If it does, place the block against a neighbouring block.
- **Players can still break frozen blocks** if WorldGuard lets them build there. Breaking is controlled by
  WorldGuard's own `build` and `block-break` flags.
- **Only listed blocks are affected.** Water, fire, gravity blocks, crop growth and every block that isn't on
  a list behave normally.
- **New flags need a restart.** See *Install*.

## Building

```bash
./check.sh          # mvn -B verify: compile, unit tests, package
# or
mvn -B package
```

Needs Java 25 and Maven. The jar is written to `target/RegionFreeze-<version>.jar`.

## Licence

[MIT](LICENSE) © 2026 SamsSide
