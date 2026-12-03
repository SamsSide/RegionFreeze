# RegionFreeze — first build — specification
> Status: agreed 2026-12-03. Build: first build.
> Target: MC 26.3, Java 25, Paper `26.3.build.258-stable`, `api-version: '26.3'`. Branch: feat/initial-build.
> Package: net.samsside.regionfreeze. Author: SamsSide. Version: 1.0.0. Licence: MIT (public repo `SamsSide/RegionFreeze`).
> Roadmap: network roadmap PL.34.

## 1. Premise

A utility plugin for servers and server administrators. It adds two WorldGuard flags:

- **`freeze-physics`** — set to `deny` on a region and the blocks on a configurable list (by default
  grass, ferns, flowers, berry bushes and other plants) no longer react to block updates there. Decorative
  "floating" plants in a built spawn stay put when a player picks berries next to them or a neighbouring
  block changes. Redstone, water, doors and every block not on the list behave normally.
- **`freeze-interact`** — set to `deny` on a region and players can't right-click the blocks on a
  configurable list (by default every trapdoor). They see a short action-bar message. Staff with
  `regionfreeze.bypass` (OP by default) still can.

First use: Red SMP spawn (`/rg flag spawn freeze-physics deny`, `/rg flag spawn freeze-interact deny`).

Admin experience, step by step:
1. Drop the jar in `plugins/` next to WorldGuard and restart (flags must register at startup).
2. `/rg flag <region> freeze-physics deny` → floating plants in that region stop breaking.
3. `/rg flag <region> freeze-interact deny` → players clicking a trapdoor there get
   "You can't use that here." in the action bar and nothing toggles.
4. Look at a block and run `/regionfreeze check` to see whether it is frozen or blocked there and why.
5. Edit `config.yml` lists, run `/regionfreeze reload`.

Bedrock (Geyser/Floodgate): no difference. Interaction is cancelled server-side; the action bar
shows on Bedrock.

## 2. What is already true

Nothing beyond the `mc-setup` scaffold: `pom.xml`, `plugin.yml` (root command `regionfreeze`,
`regionfreeze.use` / `regionfreeze.reload`), empty `config.yml` / `messages.yml` with
`config-version: 1`, an empty main class, `check.sh`, `scripts/exploit-audit.sh`. Both gates pass.

## 3. Commands and permissions

| Command | Args | Permission (default) | Console | Does | Tab-complete |
| --- | --- | --- | --- | --- | --- |
| `/regionfreeze` | — | `regionfreeze.use` (op) | yes | Shows `help` (only the sub-commands the sender may use) | `reload`, `check` filtered by permission |
| `/regionfreeze reload` | — | `regionfreeze.reload` (op) | yes | Reloads `config.yml` and `messages.yml` (auto-merge), swaps in the new material sets | none |
| `/regionfreeze check` | — | `regionfreeze.check` (op) | no (`player-only`) | Ray-traces the block the player looks at (max 8 blocks). Reports the block type, whether `freeze-physics` resolves to deny at that block and whether the type is on the physics list, and the same for `freeze-interact` and the interact list, plus whether the sender has bypass | none |

Other permission: `regionfreeze.bypass` (op) — ignores `freeze-interact`. (Physics is not
player-driven, so no bypass applies.)

Messages each command can send: `no-permission`, `unknown-subcommand`, `help-header`,
`help-reload`, `help-check`, `reload-success`, `reload-failed`, `player-only`, `check-no-block`,
`check-header`, `check-physics`, `check-interact`, `check-bypass`.

Command registration: Paper `plugin.yml` command (as scaffolded) with a `TabExecutor`.
Root alias: `rfreeze`.

## 4. Config (`config.yml`)

| Key | Type | Default | Meaning | Invalid → |
| --- | --- | --- | --- | --- |
| `config-version` | int | `1` | Auto-merge marker | — |
| `physics.materials` | list of strings | see below | Blocks that ignore block updates where `freeze-physics` is deny. A plain name (`SHORT_GRASS`, case-insensitive, `minecraft:` optional) or a block tag `#minecraft:flowers` | Unknown name/tag: WARN `Unknown material or tag '<x>' in physics.materials — skipped`, rest still load |
| `interact.materials` | list of strings | `["#minecraft:trapdoors"]` | Blocks players can't right-click where `freeze-interact` is deny | Same warning with `interact.materials` |
| `interact.message-cooldown-ms` | long | `1000` | Minimum time between two `interact-denied` messages to the same player | < 0 → WARN, use 1000 |
| `debug` | boolean | `false` | Log each cancelled interaction (not physics: too frequent) | — |

Default `physics.materials` (the executor checks each exists on 26.3 against
`org.bukkit.Material`/`Tag`, and drops any that don't, noting it in the README):

```yaml
physics:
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
```

The material sets are resolved once at load/reload into an immutable `Set<Material>` (EnumSet
copy) held in a `volatile` field: the event handlers only read it.

## 5. Messages (`messages.yml`)

MiniMessage, with legacy `&` codes also accepted. `<prefix>` is replaced in every message.
An empty string for any key means "send nothing".

| Key | Default | Placeholders |
| --- | --- | --- |
| `prefix` | `<gray>[<aqua>RegionFreeze</aqua>]</gray> ` | — |
| `no-permission` | `<prefix><red>You don't have permission to do that.` | — |
| `unknown-subcommand` | `<prefix><red>Unknown sub-command. Use <white>/regionfreeze</white>.` | — |
| `help-header` | `<prefix><white>Commands:` | — |
| `help-reload` | `<gray>/regionfreeze reload <dark_gray>- <white>reload config and messages` | — |
| `help-check` | `<gray>/regionfreeze check <dark_gray>- <white>check the block you are looking at` | — |
| `reload-success` | `<prefix><green>Reloaded. <white><physics></white> physics and <white><interact></white> interact block types loaded.` | `<physics>`, `<interact>` (counts) |
| `reload-failed` | `<prefix><red>Reload failed: <white><error></white>. The previous settings are still in use.` | `<error>` |
| `player-only` | `<prefix><red>Only players can use this.` | — |
| `check-no-block` | `<prefix><red>Look at a block within 8 blocks.` | — |
| `check-header` | `<prefix><white><block></white> at <gray><x>, <y>, <z></gray>` | `<block>`, `<x>`, `<y>`, `<z>` |
| `check-physics` | `<gray>freeze-physics: <white><flag></white>, on the list: <white><listed></white> → <result>` | `<flag>` (deny/allow/not set), `<listed>` (yes/no), `<result>` (`<green>frozen` / `<red>not frozen`) |
| `check-interact` | `<gray>freeze-interact: <white><flag></white>, on the list: <white><listed></white> → <result>` | as above, `<result>` `<green>blocked` / `<red>not blocked` |
| `check-bypass` | `<gray>You have <white>regionfreeze.bypass</white>, so you can still use it.` | — (only sent when the sender has bypass) |
| `interact-denied` | `<red>You can't use that here.` | — (sent to the **action bar**) |

The words for `<flag>`, `<listed>` and `<result>` values are messages too:
`value-deny`, `value-allow`, `value-unset`, `value-yes`, `value-no`, `result-frozen`,
`result-not-frozen`, `result-blocked`, `result-not-blocked`.

## 6. Data

N/A. Nothing persists. The per-player message cooldown is an in-memory
`ConcurrentHashMap<UUID, Long>` cleared on quit.

## 7. GUIs

N/A.

## 8. Integrations

- **WorldGuard — hard depend** (`depend: [WorldGuard]`), API `com.sk89q.worldguard:worldguard-bukkit`
  **7.0.19**, `provided` (Red SMP runs 7.0.21; the 7.0.x flag API is the same). Repository
  `https://maven.enginehub.org/repo/`.
- Flags are `StateFlag`s registered in **`onLoad()`** through
  `WorldGuard.getInstance().getFlagRegistry()`: `freeze-physics` and `freeze-interact`, both default
  **allow** (unset = vanilla behaviour). If a flag of that name already exists (another plugin):
  reuse it only if it is a `StateFlag`; otherwise log SEVERE
  `Flag '<name>' is already registered by another plugin as <type>; <feature> is disabled` and
  that feature's listener is not registered. `FlagConflictException` is caught and handled the same way.
- Queries: `WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery()` →
  `queryState(BukkitAdapter.adapt(location), null, flag)` (no player subject: membership doesn't
  matter). `StateFlag.State.DENY` means freeze/block.
- No PlaceholderAPI, Vault, Floodgate or other hooks. No other new dependency.

## 9. Abuse and edge cases

| Case | Rule |
| --- | --- |
| Hot path: `BlockPhysicsEvent` fires thousands of times a second | Handler order: (1) `event.getBlock().getType()` in the physics set — return at once if not; (2) only then the WorldGuard query. `ignoreCancelled = true`, priority `NORMAL`. No allocation before step 1 beyond what Paper does. |
| Red SMP is UniverseSpigot (each world ticks on its own thread) | Handlers keep no mutable shared state except the immutable material sets (volatile swap on reload) and the `ConcurrentHashMap` cooldown. No Bukkit scheduler calls, no world access other than the event's block. |
| Which block is checked for physics | `event.getBlock()` — the block receiving the update (the floating grass), not `getSourceBlock()`. So a berry-bush state change next to grass leaves the grass alone. |
| Player breaks a frozen plant themselves | Not touched: breaking is `BlockBreakEvent`; WorldGuard's `build` flag already controls it. |
| Interact | `PlayerInteractEvent`, `Action.RIGHT_CLICK_BLOCK`, `ignoreCancelled = false` but skip if `useInteractedBlock() == DENY` already. If the clicked block type is on the interact list and `freeze-interact` is DENY there and the player lacks `regionfreeze.bypass`: `setUseInteractedBlock(Event.Result.DENY)` and **leave `useItemInHand` as it was** (players can still eat or place a block against it). Both hands fire separately; the cooldown stops a double message. |
| Redstone toggling a trapdoor | Allowed (not player interaction). Documented in the README. |
| Left-click, pressure, physical actions | Not affected. |
| Message spam | `interact.message-cooldown-ms` per player; blank `interact-denied` = silent. |
| Bypass reachable without permission | Only `Player#hasPermission("regionfreeze.bypass")` is checked; tab-complete only lists sub-commands the sender has. |
| `check` input | Ray-trace via `player.getTargetBlockExact(8)`; null → `check-no-block`. No player-typed arguments anywhere. |
| Reload with a broken YAML | Parse first; on exception keep the old sets, log SEVERE with the file and error, send `reload-failed`. |
| WorldGuard missing at runtime | Can't happen (hard depend); Paper won't enable the plugin. |
| Plugin loaded after startup (PlugMan, `/reload`) | Flags can't register after WorldGuard has loaded: log SEVERE `Flags must be registered at server start — restart the server` and disable the affected features. |
| Region inheritance / priority / `__global__` | Delegated to WorldGuard's `queryState` (highest priority wins, `__global__` works). |
| Item/money duplication | N/A: the plugin never moves items or money. |

## 10. Out of scope

- Freezing fluids, fire spread, gravity blocks or random-tick growth (other WorldGuard flags or a later version).
- Per-region material lists (one global list per flag in v1.0.0).
- Blocking entity interaction (item frames, armour stands).
- Rolling it out on Red SMP: a separate rollout in the ops folder after Sam's hand-test.

## 11. Acceptance criteria

1. Plugin builds and both gates pass — verified by: `./check.sh`, `./scripts/exploit-audit.sh`.
2. Material lists parse names (any case, with or without `minecraft:`) and `#tags`; unknown entries warn and are skipped — verified by: unit test `MaterialListParserTest` (injected tag/material resolver).
3. Config and messages auto-merge new keys and keep existing values — verified by: unit test `ConfigMergeTest`.
4. Physics decision: frozen only when the type is listed **and** the flag is DENY; the region query is never made for unlisted types — verified by: unit test `PhysicsGuardTest` (mocked query counter).
5. Interact decision: denied only for right-click on a listed type, flag DENY, no bypass; `useItemInHand` untouched; message cooldown honoured — verified by: unit test `InteractGuardTest`.
6. Tab-complete lists only permitted sub-commands; every command denies without its permission — verified by: unit test `CommandTest` + exploit-audit.
7. On Testing the plugin enables after WorldGuard and registers both flags — verified by: test server (console: `RegionFreeze` enable line `Registered WorldGuard flags: freeze-physics, freeze-interact`; `rg flag __global__ -w world freeze-physics` is accepted — then **removed** again).
8. Floating grass next to a berry bush in a `freeze-physics deny` region survives picking berries and placing/breaking a neighbouring block; outside the region it pops — verified by: 👤 hand-test.
9. Trapdoors in a `freeze-interact deny` region can't be opened by a normal player (action bar message once per second at most), can by an op/bypass player, and redstone still toggles them — verified by: 👤 hand-test.
10. `/regionfreeze check` reports correctly on a frozen plant, a blocked trapdoor and a normal block — verified by: 👤 hand-test.
11. README documents premise, install, both flags, commands, permissions, annotated config, messages format, licence; `LICENSE` is MIT — verified by: file review.

## 12. Hand-test (Testing server, Sam)

1. `/rg define rftest` around a small area (or use an existing test region).
2. Place a dirt block, short grass and a poppy on top, a sweet berry bush beside them; remove the
   dirt with WorldEdit `//set air` on that block (so the plants float). Expect they float.
3. Without the flag: pick berries from the bush. Expect the floating grass/poppy to pop.
   Re-create them.
4. `/rg flag rftest freeze-physics deny`. Pick berries, place and break a block next to the plants.
   Expect: they stay floating.
5. Place an oak trapdoor in the region. `/rg flag rftest freeze-interact deny`. As a non-op
   (`/deop` yourself or an alt): right-click it → nothing opens, action bar "You can't use that
   here.", spamming clicks shows it at most once a second. Eating food while looking at it works.
6. As op (bypass): it opens. A lever wired to it still toggles it.
7. `/regionfreeze check` looking at the plant, the trapdoor and a stone block: the lines match.
8. Edit `config.yml` (remove `SHORT_GRASS`), `/regionfreeze reload`: the success message shows the
   new counts, and short grass now pops on update again.
9. On a Bedrock client (if handy): the trapdoor is blocked and the action bar shows.

## 13. Open questions

None.
