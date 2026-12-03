# RegionFreeze — first build — verification
> Plan: docs/planning/plans/2026-12-03-regionfreeze.md. Spec: docs/planning/specs/2026-12-03-regionfreeze-design.md.
> Branch: feat/initial-build. Commits: 0743cd3..HEAD (see `git log`). Date: 2026-12-03.

## Gates
| Gate | Baseline (0743cd3, scaffold) | Final |
| --- | --- | --- |
| `./check.sh` | `check.sh: PASS in 4s — target/RegionFreeze-1.0.0.jar (8.0K)` (0 tests) | `check.sh: PASS in 6s — target/RegionFreeze-1.0.0.jar (44K)` (61 tests, 0 failures) |
| `./scripts/exploit-audit.sh` | `exploit-audit: 0 failure(s), 0 warning(s)` / `EXPLOIT AUDIT PASS` | `exploit-audit: 0 failure(s), 0 warning(s)` / `EXPLOIT AUDIT PASS` |

Jar: `target/RegionFreeze-1.0.0.jar` (44K). Nothing shaded (only `net/samsside/**`, the three YAML files and Maven metadata).
Final jar (built at 3c2859e/d1f2c76): 43549 bytes, SHA-256 `2a2ec60be17ad416828cf1e713b8a9d4ce81077ece0d030191db01d616919327`. This exact jar is the one on Testing now, so the hand-test runs the release candidate.

## Acceptance criteria
| # | Criterion | Method | Evidence | Result |
| --- | --- | --- | --- | --- |
| 1 | Builds, both gates pass | gates | see *Gates* | ✅ |
| 2 | Lists parse names (any case, `minecraft:` optional) and `#tags`; unknown entries warn and are skipped | unit test `MaterialListParserTest` | 5 tests green | ✅ |
| 3 | Config and messages auto-merge new keys, keep values | unit tests `ConfigMergeTest`, `YamlFilesTest` | green | ✅ |
| 4 | Physics: frozen only when listed and DENY; no region query for unlisted types | unit test `PhysicsGuardTest.unlistedNeverQueriesFlag` (+2) | green; listener returns on the set check before any lambda or `Location` | ✅ |
| 5 | Interact: right-click, listed, DENY, no bypass; `useItemInHand` untouched; cooldown | unit test `InteractGuardTest` (11 cases) | green; no `setUseItemInHand` anywhere in `src/main` | ✅ (in-game: hand-test 5) |
| 6 | Tab-complete only permitted subs; every command denies without its permission | unit tests `CommandTest`, `RegionFreezeCommandTest` + exploit audit | green; audit PASS | ✅ |
| 7 | Enables after WorldGuard on Testing, both flags register, `rg flag` accepted then removed | test server | log lines below | ✅ |
| 8 | Floating grass survives in a `freeze-physics deny` region, pops outside | 👤 hand-test 1–4 | pending | ⏳ |
| 9 | Trapdoors blocked for non-bypass players (message ≤ 1/s), bypass works, redstone toggles | 👤 hand-test 5–6 | pending | ⏳ |
| 10 | `/regionfreeze check` reports correctly | 👤 hand-test 7 | pending | ⏳ |
| 11 | README (premise, install, flags, commands, permissions, annotated config, messages, licence) and MIT `LICENSE` | file review (final review) | README covers all 4 permissions, 5 config keys, 24 message keys; LICENSE is standard MIT, "Copyright (c) 2026 SamsSide" | ✅ |

## Test server
Testing, Coral `a8e7c4b4` (UniverseSpigot 26.3, Java 25, WorldGuard 7.0.21). Lock `/home/samuel/dev/CraftedSurvival/.testing-lock` was taken and released.

- First upload 17:19 (SHA `e14f1874…`): Paper rejected `plugin.yml`. An unquoted `: ` in `description` caused
  `mapping values are not allowed here … line 6, column 68`. This was a scaffold defect that neither gate caught.
  Fixed in fe66c86 (description quoted), with a regression test `BundledFilesTest.pluginYmlParsesAndDeclaresTheEntryPoint`.
- Second upload 17:22 (SHA `1fb7e173…`, checked by downloading it again). One restart. Log lines:
  - `[17:22:39] [Server thread/INFO]: [RegionFreeze] Registered WorldGuard flags: freeze-physics, freeze-interact` (at plugin load, before WorldGuard enables, as WorldGuard requires)
  - `[17:22:44] [Server thread/INFO]: [WorldGuard] Enabling WorldGuard v7.0.21+2424-da30a99`
  - `[17:23:05] [Server thread/INFO]: [RegionFreeze] Loaded 52 physics and 22 interact block types`
  - `[17:23:06] [Server thread/INFO]: [RegionFreeze] Enabled RegionFreeze 1.0.0`
  - No WARN or SEVERE from RegionFreeze. No `Unknown material or tag` warning: all 15 default entries exist on 26.3.
  - Console `regionfreeze reload`: `[17:25:07] … [RegionFreeze] Reloaded. 52 physics and 22 interact block types loaded.`
  - `[17:25:27] … Region flag freeze-physics set on '__global__' to 'ALLOW'.`
  - `[17:25:46] … Region flag freeze-physics removed from '__global__'.`
  - `rg info -w world __global__`: `Flags: enderman-grief: DENY, allow-shop: DENY`. Both flags were there before. No RegionFreeze flag is left set.
- Third upload 17:36 (final jar, SHA `2a2ec60b…`, checked by downloading it again). One restart:
  `[17:36:53] … [RegionFreeze] Registered WorldGuard flags: freeze-physics, freeze-interact` ·
  `[17:37:20] … [RegionFreeze] Loaded 52 physics and 22 interact block types` ·
  `[17:37:20] … [RegionFreeze] Enabled RegionFreeze 1.0.0`. No WARN or SEVERE from RegionFreeze.
- Left on Testing: `/plugins/RegionFreeze-1.0.0.jar` (2a2ec60b…) and its `/plugins/RegionFreeze/` folder. No WorldGuard flag set.
  Backups (git-ignored): `.claude/testing/backups/2026-12-03_1721-pre-plugin-yml-fix/` (rejected first jar) and
  `.claude/testing/backups/2026-12-03_1736-pre-final-jar/` (1fb7e173… jar). There was no jar before this build.
- Rollback: delete `/plugins/RegionFreeze-1.0.0.jar` and `/plugins/RegionFreeze/`, then restart Testing.

## Hand-test for Sam (Testing, Java client; step 9 needs Bedrock)
1. `/rg define rftest` around a small area (or use an existing test region).
2. Place a dirt block, short grass and a poppy on top, a sweet berry bush beside them; remove the dirt with WorldEdit `//set air` on that block (so the plants float). Expect they float.
3. Without the flag: pick berries from the bush. Expect the floating grass/poppy to pop. Re-create them.
4. `/rg flag rftest freeze-physics deny`. Pick berries, place and break a block next to the plants. Expect: they stay floating.
5. Place an oak trapdoor in the region. `/rg flag rftest freeze-interact deny`. As a non-op: right-click it. Expect: nothing opens, the action bar says "You can't use that here.", and spamming clicks shows it at most once a second. Eating food while looking at it works.
   *Note:* to eat while aiming at a trapdoor you have to sneak, as in vanilla. Placing a block against the blocked trapdoor may also be cancelled by Paper. Report what you see. If you want placing to work, it is a small follow-up: skip the block while sneaking with an item.
6. As op (bypass): it opens. A lever wired to it still toggles it.
7. `/regionfreeze check` while looking at the plant, the trapdoor and a stone block: the lines should match.
   *Note:* outside any flagged region the flag shows `allow`, not `not set`, because WorldGuard reports the flag's default.
8. Edit `config.yml` (remove `SHORT_GRASS`), `/regionfreeze reload`: the success message shows the new counts, and short grass now pops on update again.
9. On a Bedrock client (if handy): the trapdoor is blocked and the action bar shows.

Clean up afterwards with `/rg remove rftest`.

## Rulings
- Batch A: Task 1 ran Maven in the repo. Task 2 compiled only in a scratch copy, so they didn't share `target/`.
- The §9 late-load SEVERE line is the spec text plus the plan's `; <feature> is disabled`.
- WorldGuard dependency: the wildcard exclusion doesn't compile. The plan's fallback (exclude only `org.bukkit:*` and `io.papermc.paper:*`) is used instead. All provided, nothing shaded.
- Flag default stays **allow** (spec §8). `check` shows `allow` outside flagged regions, and `not set` only when a flag is unavailable.
- `InteractListener` takes `Supplier<Messages>` (the plan said a fixed `Messages`), so a reload's messages take effect.
- Task 1 and Task 4 minors were folded into their own fix rounds.
- Spec §9 interact mechanism kept: deny `useInteractedBlock` only and leave `useItemInHand` alone. Placing against a blocked trapdoor may be cancelled by Paper. That is a hand-test note and a README note, not a code change.
- No `regionfreeze.*` wildcard permission: the spec lists exactly four nodes.
- The plan's expected `Loaded <n> physics and 1 interact block types` was a plan defect. The log counts block types (trapdoor tag = 22).
- No per-task review for Task 5 (no diff) or for Task 6's two-file fix. Both are covered by the final whole-branch review.
- The final review and this record were done before publishing (Task 8).
- Final review minors: the docs, javadoc and config-comment fixes and the early return for non-right-clicks were made. Falling back to defaults on broken startup YAML is not built (beyond the spec); the README documents it.

## Not done
- Hand-tests 1–9 (Sam).
- GitHub release v1.0.0: waits for Sam's hand-test, as the plan says.
- Production rollout (Red SMP spawn): out of scope. It is a separate rollout in the ops folder.
