# RegionFreeze — first build — implementation plan
> Execute with `mc-plan-execute` (self-contained; no superpowers skills). Steps use `- [ ]`.

**Goal:** Build RegionFreeze 1.0.0: WorldGuard flags `freeze-physics` and `freeze-interact` that stop
listed blocks reacting to block updates and stop players right-clicking listed blocks inside regions.
**Spec:** docs/planning/specs/2026-12-03-regionfreeze-design.md (the spec wins where they disagree).
**Branch:** feat/initial-build.   **Target:** MC 26.3, Java 25, Paper `26.3.build.258-stable`, `api-version: '26.3'`.
**Server lane:** coral a8e7c4b4 (Testing) from CLAUDE.md. Take `/home/samuel/dev/CraftedSurvival/.testing-lock` first.

## Global Constraints
- Package root `net.samsside.regionfreeze`; main class `net.samsside.regionfreeze.RegionFreeze`; author SamsSide; version `1.0.0` in `pom.xml` only, never bumped.
- Maven; Paper API `io.papermc.paper:paper-api:26.3.build.258-stable` (provided). WorldGuard `com.sk89q.worldguard:worldguard-bukkit:7.0.19` (provided, repo `https://maven.enginehub.org/repo/`). **No other new dependency**; nothing is shaded.
- `plugin.yml`: `depend: [WorldGuard]` (hard), no softdepends.
- Permissions (all default `op`): `regionfreeze.use`, `regionfreeze.reload`, `regionfreeze.check`, `regionfreeze.bypass`.
- Flags: `StateFlag` `freeze-physics` and `freeze-interact`, default **allow**, registered in `onLoad()`. `DENY` = freeze/block.
- Every player-facing string lives in `messages.yml`; MiniMessage plus legacy `&` codes; `<prefix>` substituted; empty string = send nothing. `interact-denied` goes to the action bar.
- `config.yml` and `messages.yml` carry `config-version: 1` and auto-merge on load (add missing keys, keep user values).
- No storage, no scheduler use in listeners, no main-thread I/O except loading the two YAML files at enable/reload.
- Red SMP is UniverseSpigot (each world on its own thread): listeners only read an immutable settings snapshot (volatile reference) and a `ConcurrentHashMap` cooldown.
- Tests must not touch `Material`/`Tag`/`Registry` static state (needs a server): pure classes are generic or take injected lookups.
- Commits: `type: plain sentence`, owner identity, **no** `Co-Authored-By` / `Claude-Session` / "Generated with" lines.

## Review Focus
- `BlockPhysicsEvent` is the hottest event on the server: the material-set check must come **before** any WorldGuard query or allocation; verify `PhysicsGuard` never calls the flag supplier for an unlisted type.
- `freeze-interact` must deny only `useInteractedBlock`, never `useItemInHand`, and only for `RIGHT_CLICK_BLOCK`.
- Flag registration failure paths (name clash, late load) must disable just that feature with a SEVERE log, not crash or half-register.
- Reload must be atomic: a broken YAML keeps the old snapshot.

## File map
| File | Task | Responsibility |
| --- | --- | --- |
| `src/main/resources/config.yml` | 1 | Defaults from spec §4 |
| `src/main/resources/messages.yml` | 1 | Defaults from spec §5 |
| `src/main/java/net/samsside/regionfreeze/config/MaterialListParser.java` | 1 | Generic name/#tag list parser |
| `src/main/java/net/samsside/regionfreeze/config/YamlMerger.java` | 1 | config-version auto-merge |
| `src/main/java/net/samsside/regionfreeze/config/Settings.java` | 1 | Immutable snapshot record |
| `src/main/java/net/samsside/regionfreeze/config/SettingsLoader.java` | 1 | Load+merge config.yml → `Settings` |
| `src/main/java/net/samsside/regionfreeze/config/Messages.java` | 1 | Load+merge messages.yml, render, send chat/action bar |
| `src/test/java/net/samsside/regionfreeze/config/MaterialListParserTest.java` | 1 | AC 2 |
| `src/test/java/net/samsside/regionfreeze/config/ConfigMergeTest.java` | 1 | AC 3 |
| `pom.xml` | 2 | WorldGuard dependency + repo |
| `src/main/resources/plugin.yml` | 2 then 4 | Task 2: `depend`; Task 4: commands/permissions |
| `src/main/java/net/samsside/regionfreeze/flag/FlagState.java` | 2 | `DENY`, `ALLOW`, `UNSET` |
| `src/main/java/net/samsside/regionfreeze/flag/FlagQuery.java` | 2 | Interface: `FlagState physicsAt(Location)`, `FlagState interactAt(Location)` |
| `src/main/java/net/samsside/regionfreeze/flag/FreezeFlags.java` | 2 | Register flags in onLoad; hold them |
| `src/main/java/net/samsside/regionfreeze/flag/WorldGuardFlagQuery.java` | 2 | `FlagQuery` via WorldGuard |
| `src/main/java/net/samsside/regionfreeze/guard/PhysicsGuard.java` | 3 | Pure decision |
| `src/main/java/net/samsside/regionfreeze/guard/InteractGuard.java` | 3 | Pure decision + cooldown |
| `src/main/java/net/samsside/regionfreeze/listener/PhysicsListener.java` | 3 | `BlockPhysicsEvent` |
| `src/main/java/net/samsside/regionfreeze/listener/InteractListener.java` | 3 | `PlayerInteractEvent`, `PlayerQuitEvent` |
| `src/test/java/net/samsside/regionfreeze/guard/PhysicsGuardTest.java` | 3 | AC 4 |
| `src/test/java/net/samsside/regionfreeze/guard/InteractGuardTest.java` | 3 | AC 5 |
| `src/main/java/net/samsside/regionfreeze/command/RegionFreezeCommand.java` | 4 | `/regionfreeze` TabExecutor |
| `src/main/java/net/samsside/regionfreeze/command/Subcommands.java` | 4 | Pure permission-filtered sub-command list |
| `src/main/java/net/samsside/regionfreeze/RegionFreeze.java` | 4 | Wiring: onLoad flags, onEnable load + register |
| `src/test/java/net/samsside/regionfreeze/command/CommandTest.java` | 4 | AC 6 |
| `README.md`, `LICENSE` | 7 | Docs, MIT |

**Batches:** A = Tasks 1, 2 (parallel; no shared files) · then 3 · then 4 · then 5 · then 6 (server lane) · then 7 · then 8.

## Task 1: Config, messages and the material-list parser
**Agent:** mc-config
**Files:** create `config.yml`, `messages.yml` (replace the scaffold's), `config/MaterialListParser.java`, `config/YamlMerger.java`, `config/Settings.java`, `config/SettingsLoader.java`, `config/Messages.java`, tests `MaterialListParserTest`, `ConfigMergeTest`.
**Interfaces (produces):**
- `public final class MaterialListParser { public static <T> Set<T> parse(List<String> entries, Function<String, Optional<T>> byName, Function<String, Optional<Collection<T>>> byTag, Consumer<String> warn) }` — trims; an entry starting with `#` is a tag: strip `#`, lower-case, prefix `minecraft:` if no namespace, then `byTag`; otherwise a name: strip a leading `minecraft:` (any case), upper-case, then `byName`. Empty result → `warn.accept(entry)` and skip. Returns an unmodifiable set (insertion order irrelevant). `null`/blank entries are skipped silently.
- `public record Settings(Set<Material> physicsMaterials, Set<Material> interactMaterials, long messageCooldownMs, boolean debug)` — sets are `Collections.unmodifiableSet(EnumSet.copyOf(...))` (or `EnumSet.noneOf` when empty).
- `public final class SettingsLoader { public static Settings load(JavaPlugin plugin) throws IOException, InvalidConfigurationException }` — saves default `config.yml` if absent, merges via `YamlMerger`, parses both lists with `MaterialListParser` using `byName = n -> Optional.ofNullable(Material.matchMaterial(n)).filter(Material::isBlock)` and `byTag = k -> Optional.ofNullable(NamespacedKey.fromString(k)).map(key -> Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class)).map(Tag::getValues)`; warn text exactly `Unknown material or tag '<entry>' in <path> — skipped` (path `physics.materials` / `interact.materials`) at WARNING. `interact.message-cooldown-ms` < 0 → WARNING `interact.message-cooldown-ms must be >= 0 — using 1000` and use 1000. Logs INFO `Loaded <n> physics and <m> interact block types`.
- `public final class YamlMerger { public static boolean merge(YamlConfiguration user, YamlConfiguration defaults) }` — adds every default key missing from `user` (recursively, leaf keys), never overwrites, sets `config-version` to the default's if lower; returns true if anything changed (caller then saves and logs INFO `Merged <n> new key(s) into <file>`).
- `public final class Messages { public static Messages load(JavaPlugin plugin) throws IOException, InvalidConfigurationException; public Component render(String key, TagResolver... extra); public void send(CommandSender to, String key, TagResolver... extra); public void sendActionBar(Player to, String key, TagResolver... extra); public String raw(String key) }` — legacy `&` codes are converted to MiniMessage before parsing (`LegacyComponentSerializer.legacyAmpersand()` → MiniMessage serialise, or a `&x` → tag map; the agent picks the Adventure-supported way); `<prefix>` is a `Placeholder.parsed("prefix", raw("prefix"))` resolver; a missing key logs WARNING once and renders the key name; an empty value means `send`/`sendActionBar` do nothing.
**Values:** `config.yml` exactly as spec §4 (keys `config-version: 1`, `physics.materials` default list verbatim from spec §4, `interact.materials: ["#minecraft:trapdoors"]`, `interact.message-cooldown-ms: 1000`, `debug: false`), each key commented with its one-line meaning. `messages.yml` with `config-version: 1` and every key/default from spec §5 verbatim, including `value-deny: "deny"`, `value-allow: "allow"`, `value-unset: "not set"`, `value-yes: "yes"`, `value-no: "no"`, `result-frozen: "<green>frozen"`, `result-not-frozen: "<red>not frozen"`, `result-blocked: "<green>blocked"`, `result-not-blocked: "<red>not blocked"`.

- [ ] Write failing `MaterialListParserTest` using `String` as `T` and map-backed fakes: `parseNamesAnyCaseAndNamespace` (`"short_grass"`, `"minecraft:FERN"` → both found), `parseTagsAddNamespace` (`"#flowers"` and `"#minecraft:flowers"` → the fake tag's members), `unknownEntryWarnsAndIsSkipped` (warn receives `"NOPE"`, result excludes it), `blankEntriesIgnored`.
- [ ] Write failing `ConfigMergeTest` with in-memory `YamlConfiguration`s: `addsMissingKeys`, `keepsUserValues` (user `debug: true` stays), `bumpsConfigVersion`, `noChangeReturnsFalse`.
- [ ] Run `./check.sh -Dtest='MaterialListParserTest,ConfigMergeTest'` — expect compilation failure (classes missing).
- [ ] Implement the classes above and the two YAML files.
- [ ] Run the scoped tests — expect pass.
- [ ] Gates: `./check.sh` and `./scripts/exploit-audit.sh` green (quote the last lines).
- [ ] Commit: `feat: load and merge config and messages, parse block lists`.

**Done when:** `./check.sh -Dtest='MaterialListParserTest,ConfigMergeTest'` passes and both gates are green.

## Task 2: WorldGuard dependency and flags
**Agent:** mc-integrations
**Files:** modify `pom.xml`, `src/main/resources/plugin.yml` (only replace `softdepend: []` with `depend: [WorldGuard]`); create `flag/FlagState.java`, `flag/FlagQuery.java`, `flag/FreezeFlags.java`, `flag/WorldGuardFlagQuery.java`.
**Interfaces (produces):**
- `public enum FlagState { DENY, ALLOW, UNSET }`
- `public interface FlagQuery { FlagState physicsAt(Location loc); FlagState interactAt(Location loc); boolean physicsAvailable(); boolean interactAvailable(); }`
- `public final class FreezeFlags { public static FreezeFlags register(Logger log); public @Nullable StateFlag physics(); public @Nullable StateFlag interact(); }` — called from `onLoad()`. For each name (`freeze-physics`, `freeze-interact`): create `new StateFlag(name, true)`; `registry.register(flag)`; on `FlagConflictException` look up `registry.get(name)`: if it is a `StateFlag`, reuse it and log WARNING `Flag '<name>' already registered by another plugin; reusing it`; otherwise log SEVERE `Flag '<name>' is already registered by another plugin as <SimpleClassName>; <feature> is disabled` and keep it null. On `IllegalStateException` (registry locked: loaded after startup) log SEVERE `Flags must be registered at server start — restart the server; <feature> is disabled` and keep it null. `<feature>` is `physics freezing` / `interact blocking`. On success log INFO `Registered WorldGuard flags: freeze-physics, freeze-interact` (list only those registered or reused).
- `public final class WorldGuardFlagQuery implements FlagQuery` — constructor takes `FreezeFlags`; holds `WorldGuard.getInstance().getPlatform().getRegionContainer()`; each call does `container.createQuery().queryState(BukkitAdapter.adapt(loc), null, flag)` → `null` → `UNSET`, `State.DENY` → `DENY`, `State.ALLOW` → `ALLOW`. A null flag returns `UNSET` and `*Available()` returns false.
**Values:** WorldGuard dependency block:
```xml
<repository><id>enginehub</id><url>https://maven.enginehub.org/repo/</url></repository>
<dependency>
  <groupId>com.sk89q.worldguard</groupId>
  <artifactId>worldguard-bukkit</artifactId>
  <version>7.0.19</version>
  <scope>provided</scope>
  <exclusions><exclusion><groupId>*</groupId><artifactId>*</artifactId></exclusion></exclusions>
</dependency>
```
(If the wildcard exclusion hides classes the code needs at compile time, add `com.sk89q.worldedit:worldedit-bukkit` / `worldguard-core` as `provided` instead, matching `~/dev/CraftedSurvival/CraftedPirateCatch/pom.xml`, which already compiles against WorldGuard 7.0.19.)

- [ ] No unit test for WorldGuard glue (needs a server; proven in Task 6). Write it.
- [ ] Gates: `./check.sh` and `./scripts/exploit-audit.sh` green.
- [ ] Commit: `feat: register freeze-physics and freeze-interact WorldGuard flags`.

**Done when:** `./check.sh` compiles against WorldGuard and the jar's `plugin.yml` has `depend: [WorldGuard]` (`unzip -p target/RegionFreeze-1.0.0.jar plugin.yml | grep depend`).

## Task 3: The guards and listeners
**Agent:** mc-security
**Files:** create `guard/PhysicsGuard.java`, `guard/InteractGuard.java`, `listener/PhysicsListener.java`, `listener/InteractListener.java`, tests `PhysicsGuardTest`, `InteractGuardTest`.
**Interfaces:** consumes `Settings` (Task 1), `Messages` (Task 1), `FlagQuery`, `FlagState` (Task 2). Produces:
- `public final class PhysicsGuard { public static <T> boolean shouldCancel(T type, Set<T> listed, Supplier<FlagState> flag) }` — `return listed.contains(type) && flag.get() == FlagState.DENY;` (the supplier must not be called when the type isn't listed).
- `public final class InteractGuard { public enum Decision { ALLOW, DENY_SILENT, DENY_NOTIFY } public InteractGuard(LongSupplier clock); public <T> Decision decide(UUID player, boolean rightClickBlock, boolean alreadyDenied, T type, Set<T> listed, boolean hasBypass, Supplier<FlagState> flag, long cooldownMs); public void forget(UUID player) }` — order: not right-click-block, already denied, type not listed, or bypass → `ALLOW` without calling `flag`; flag not `DENY` → `ALLOW`; else `DENY_NOTIFY` if `now - last >= cooldownMs` (and record `now`) otherwise `DENY_SILENT`. Cooldown store: `ConcurrentHashMap<UUID, Long>`.
- `PhysicsListener implements Listener` — constructor `(Supplier<Settings> settings, FlagQuery query)`. `@EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true) onPhysics(BlockPhysicsEvent e)`: `Block b = e.getBlock(); if (PhysicsGuard.shouldCancel(b.getType(), settings.get().physicsMaterials(), () -> query.physicsAt(b.getLocation()))) e.setCancelled(true);` — only registered when `query.physicsAvailable()`.
- `InteractListener implements Listener` — constructor `(Supplier<Settings> settings, FlagQuery query, Messages messages, InteractGuard guard, Logger log)`. `@EventHandler(priority = EventPriority.NORMAL) onInteract(PlayerInteractEvent e)`: block = `e.getClickedBlock()` (null → return); `decide(player uuid, e.getAction() == Action.RIGHT_CLICK_BLOCK, e.useInteractedBlock() == Event.Result.DENY, block.getType(), settings.interactMaterials(), player.hasPermission("regionfreeze.bypass"), () -> query.interactAt(block.getLocation()), settings.messageCooldownMs())`; on DENY_* → `e.setUseInteractedBlock(Event.Result.DENY)` only; on DENY_NOTIFY → `messages.sendActionBar(player, "interact-denied")`; if `settings.debug()` log INFO `Blocked <player> using <type> at <world> <x> <y> <z>`. `@EventHandler onQuit(PlayerQuitEvent e)` → `guard.forget(uuid)`. Only registered when `query.interactAvailable()`.
**Values:** permission `regionfreeze.bypass`; message key `interact-denied`.

- [ ] Write failing `PhysicsGuardTest` (T = String): `listedAndDenyCancels`, `listedAndAllowOrUnsetDoesNot`, `unlistedNeverQueriesFlag` (supplier increments an `AtomicInteger`; assert 0).
- [ ] Write failing `InteractGuardTest` with a fake clock: `deniesListedRightClickWithoutBypass` (DENY_NOTIFY), `secondClickInsideCooldownIsSilent` (clock +500 with cooldown 1000 → DENY_SILENT), `afterCooldownNotifiesAgain` (+1000 → DENY_NOTIFY), `bypassAllowsWithoutQuery`, `leftClickAllowsWithoutQuery`, `alreadyDeniedAllowsWithoutQuery`, `unlistedAllowsWithoutQuery`, `flagNotDenyAllows`, `forgetResetsCooldown`.
- [ ] Run `./check.sh -Dtest='PhysicsGuardTest,InteractGuardTest'` — expect compilation failure.
- [ ] Implement guards and listeners.
- [ ] Run scoped tests — expect pass.
- [ ] Gates green.
- [ ] Commit: `feat: freeze listed blocks against updates and block listed clicks in flagged regions`.

**Done when:** `./check.sh -Dtest='PhysicsGuardTest,InteractGuardTest'` passes and both gates are green.

## Task 4: Commands and plugin wiring
**Agent:** mc-commands
**Files:** modify `src/main/resources/plugin.yml`, `src/main/java/net/samsside/regionfreeze/RegionFreeze.java`; create `command/RegionFreezeCommand.java`, `command/Subcommands.java`, test `CommandTest`.
**Interfaces:** consumes everything above. Produces:
- `public final class Subcommands { public static List<String> visible(Predicate<String> hasPermission, String prefix) }` — returns `reload` if `hasPermission.test("regionfreeze.reload")`, `check` if `regionfreeze.check`, in that order, filtered by case-insensitive `startsWith(prefix)`.
- `RegionFreezeCommand implements TabExecutor`:
  - no args → if sender lacks `regionfreeze.use`: `no-permission`; else `help-header`, then `help-reload` / `help-check` for each sub-command the sender may use.
  - `reload` → needs `regionfreeze.reload` else `no-permission`. Loads `SettingsLoader.load` and `Messages.load` into locals first; on any exception log SEVERE `Reload failed: <message>` with the exception and send `reload-failed` with `<error>` = exception message (using the **old** messages); on success swap the volatile settings and messages references, then `reload-success` with `<physics>`/`<interact>` = set sizes.
  - `check` → needs `regionfreeze.check` else `no-permission`; console → `player-only`; `getTargetBlockExact(8)` null → `check-no-block`; else `check-header` (`<block>` = `type.getKey().getKey()`, `<x> <y> <z>`), `check-physics`, `check-interact` (each with `<flag>` from `value-deny`/`value-allow`/`value-unset`, `<listed>` from `value-yes`/`value-no`, `<result>` from `result-frozen`/`result-not-frozen` or `result-blocked`/`result-not-blocked`; frozen/blocked = listed && DENY), then `check-bypass` if the sender has `regionfreeze.bypass`. Placeholder values that are message texts are inserted with `Placeholder.component(name, messages.render(key))`.
  - anything else → `unknown-subcommand` (only if sender has `regionfreeze.use`, else `no-permission`).
  - tab-complete: first argument only → `Subcommands.visible(sender::hasPermission, args[0])`; nothing for further args; empty list if sender lacks `regionfreeze.use`.
- `RegionFreeze` main class: `onLoad()` → `flags = FreezeFlags.register(getLogger())`. `onEnable()` → load settings and messages (exception → SEVERE `Could not load config.yml or messages.yml: <message>` and `getServer().getPluginManager().disablePlugin(this)`), create `WorldGuardFlagQuery`, register `PhysicsListener` if `physicsAvailable()` and `InteractListener` if `interactAvailable()`, set the command executor/tab-completer, log INFO `Enabled RegionFreeze 1.0.0` (from `getPluginMeta().getVersion()`). Holds `volatile Settings settings` and `volatile Messages messages`; listeners get `() -> settings` suppliers; the command gets a callback to swap them. `onDisable()` logs `Disabled RegionFreeze`.
**Values:** `plugin.yml` final shape (keep `depend: [WorldGuard]` from Task 2):
```yaml
commands:
  regionfreeze:
    description: RegionFreeze commands.
    usage: /regionfreeze [reload|check]
    aliases: [rfreeze]
    permission: regionfreeze.use
permissions:
  regionfreeze.use:    { description: Use /regionfreeze., default: op }
  regionfreeze.reload: { description: Reload config.yml and messages.yml., default: op }
  regionfreeze.check:  { description: Check the block you are looking at., default: op }
  regionfreeze.bypass: { description: Use blocks blocked by freeze-interact., default: op }
```
(write it in normal block YAML, not flow style, if the exploit audit prefers it).

- [ ] Write failing `CommandTest` for `Subcommands.visible`: `noPermsShowsNothing`, `reloadOnly`, `bothInOrder`, `prefixFilterCaseInsensitive` (`"RE"` → `reload`).
- [ ] Run `./check.sh -Dtest=CommandTest` — expect compilation failure.
- [ ] Implement.
- [ ] Run `./check.sh -Dtest=CommandTest` — expect pass.
- [ ] Gates green (the audit checks every command has a permission and no hard-coded player text).
- [ ] Commit: `feat: add /regionfreeze reload and check and wire the plugin together`.

**Done when:** `./check.sh` and `./scripts/exploit-audit.sh` pass and `unzip -p target/RegionFreeze-1.0.0.jar plugin.yml` shows four permissions and the `rfreeze` alias.

## Task 5: Security pass
**Agent:** mc-security
**Files:** read everything; modify only to fix findings.
**Values:** the spec §9 table.

- [ ] Check each §9 row against the code: hot-path order in `PhysicsListener`; `useItemInHand` untouched; bypass only via `hasPermission("regionfreeze.bypass")`; tab-complete gated; reload atomic; no mutable shared state beyond the volatile snapshots and the cooldown map; no Bukkit scheduler calls in listeners; no player-facing string in Java (`grep -rn '"<' src/main/java` returns only message keys/placeholder names).
- [ ] Fix any finding with a test where a unit test can reach it.
- [ ] Gates green.
- [ ] Commit (only if changes): `fix: <the finding>`.

**Done when:** a short findings list (or "none") is in the task report and both gates are green.

## Task 6: Prove it enables on Testing
**Agent:** mc-testing
**Files:** `.claude/testing/deploys.md` (git-ignored).
**Values:** server `coral a8e7c4b4`; lock `/home/samuel/dev/CraftedSurvival/.testing-lock`; jar `target/RegionFreeze-1.0.0.jar`.

- [ ] Take the lock. Check `/plugins` on Testing for an existing `RegionFreeze*.jar` (none expected; back it up to `.claude/testing/` if present).
- [ ] Upload the jar to `/plugins/`, verify SHA-256 by re-downloading, restart Testing (the flags register only at startup).
- [ ] In the console log expect, after WorldGuard: `Registered WorldGuard flags: freeze-physics, freeze-interact`, `Loaded <n> physics and 1 interact block types` (n ≥ 10), `Enabled RegionFreeze 1.0.0`, and no `Unknown material or tag` warning for the defaults (if any appear, report the entries: the default list in `config.yml` must then drop them — fix in a commit `fix: drop block types that don't exist on 26.3 from the defaults`, rebuild, redeploy).
- [ ] Console: `regionfreeze reload` → `Reloaded.` line; `rg flag __global__ -w world freeze-physics allow` → accepted; then `rg flag __global__ -w world freeze-physics` (clears it). Do not leave any flag set.
- [ ] Record the deploy in `.claude/testing/deploys.md`, release the lock.

**Done when:** the three log lines are quoted in the report and the flags were accepted by `/rg flag`.

## Task 7: README and licence
**Agent:** main
**Files:** `README.md`, `LICENSE`.
**Values:** MIT, `Copyright (c) 2026 SamsSide`. Description line: "A utility plugin for servers and server administrators: freeze block updates and block clicks inside WorldGuard regions."

- [ ] README: title, the description line, what it does (spec §1, with the floating-grass example), requirements (Paper 26.3, Java 25, WorldGuard 7.0.x), install (Releases → `plugins/`, **restart**, not reload), usage (`/rg flag <region> freeze-physics deny`, `freeze-interact deny`), commands and permissions table, annotated `config.yml`, `messages.yml` format (MiniMessage + `&`, empty = silent, action bar for `interact-denied`), notes (redstone still toggles; players can still break blocks if WorldGuard allows; flags need a restart to register), building (`./check.sh` or `mvn -B package`, Java 25), licence.
- [ ] `LICENSE`: standard MIT text.
- [ ] Gates green.
- [ ] Commit: `docs: add README and MIT licence`.

**Done when:** README covers every command, permission and config key in the spec.

## Task 8: Publish the source as a public GitHub repo (no release yet)
**Agent:** main
**Files:** none changed.
**Values:** repo `SamsSide/RegionFreeze`, public, description "A utility plugin for servers and server administrators: freeze block updates and block clicks inside WorldGuard regions.", topics `minecraft`, `paper`, `papermc`, `worldguard`, `spigot-plugin`. Sam approved creating it public (3 Dec). **No GitHub release in this plan:** v1.0.0 is released only after Sam's hand-test passes (mc-dev *Public repos* rule).

- [ ] Both gates green on the final commit; `git log --format=%B | grep -iE "co-authored|claude|generated with"` prints nothing.
- [ ] `git branch main feat/initial-build` (main has no commits yet in this new repo, so this makes main the first published version).
- [ ] `gh repo create SamsSide/RegionFreeze --public --description "<description>" --source . --remote origin`, then `git push -u origin main` and `git push -u origin feat/initial-build`.
- [ ] `gh repo edit SamsSide/RegionFreeze --default-branch main --add-topic minecraft --add-topic paper --add-topic papermc --add-topic worldguard --add-topic spigot-plugin`.
- [ ] Verify: `gh repo view SamsSide/RegionFreeze --json visibility,licenseInfo,defaultBranchRef` shows PUBLIC, MIT, main.

**Done when:** the repo page is public with README and MIT licence detected.

## After the tasks: the hand-test (Sam, on Testing)
1. `/rg define rftest` around a small area (or use an existing test region).
2. Place a dirt block, short grass and a poppy on top, a sweet berry bush beside them; remove the dirt with WorldEdit `//set air` on that block (so the plants float). Expect they float.
3. Without the flag: pick berries from the bush. Expect the floating grass/poppy to pop. Re-create them.
4. `/rg flag rftest freeze-physics deny`. Pick berries, place and break a block next to the plants. Expect: they stay floating.
5. Place an oak trapdoor in the region. `/rg flag rftest freeze-interact deny`. As a non-op: right-click it → nothing opens, action bar "You can't use that here.", spamming clicks shows it at most once a second. Eating food while looking at it works.
6. As op (bypass): it opens. A lever wired to it still toggles it.
7. `/regionfreeze check` looking at the plant, the trapdoor and a stone block: the lines match.
8. Edit `config.yml` (remove `SHORT_GRASS`), `/regionfreeze reload`: the success message shows the new counts, and short grass now pops on update again.
9. On a Bedrock client (if handy): the trapdoor is blocked and the action bar shows.

## After the hand-test: release (main session, with Sam)
`./check.sh`, then `gh release create v1.0.0 target/RegionFreeze-1.0.0.jar --repo SamsSide/RegionFreeze --target main --title "RegionFreeze 1.0.0" --notes "<what it is, Paper 26.3 + WorldGuard 7.0.x, install: drop in plugins/ and restart>"` — no AI attribution.
