# Kalphite Queen — implementation plan

Branch: `feat/kalphite-queen` (based on `openrune/main` at `33a05f1df`).

This document records the original plan and the implemented state on the branch.

## Sources

- Wiki: [Kalphite Queen](https://oldschool.runescape.wiki/w/Kalphite_Queen),
  [Strategies](https://oldschool.runescape.wiki/w/Kalphite_Queen/Strategies),
  [Kalphite Lair](https://oldschool.runescape.wiki/w/Kalphite_Lair).
- OSRS packet logs in `C:\Public\rsprox logs\KQ\`:
  - `rsprox-3276-rev234.txt` — surface entry, full upper-lair spawn block, lower
    chamber (instance) spawn block, music unlock.
  - `rsprox-545-rev227.txt` — complete kill including first-form death, phase
    transform and second-form death.
  - `rsprox-1511-rev224.txt` — public-chamber kill (attack timings, first form).
  - `rsprox-95/96-rev227.txt` — lair traversal and music area assignment.
- Lost City reference (allowed by the task, only used where it matches OSRS):
  `C:\Public\lost city\content\scripts\areas\area_kalphite\`.
- Existing OpenRune systems: `api/bosses` DSL, `api/instances`, generic killcount,
  collection log, drop tables, modern music areas.

## What the boss does on OSRS

Stats (wiki + NPC configs):

| | First form (`npc.kalphite_queen`, 963) | Second form (`npc.kalphite_flyingqueen`, 965) |
|---|---|---|
| Hitpoints | 255 | 255 (fresh on every second form) |
| Combat level | 333 | 333 |
| Size | 5x5 | 5x5 |
| Attack speed | 4 ticks | 4 ticks |
| Attack/Strength/Defence | 300/300/300 | 300/300/300 |
| Magic | 150 | 150 |
| Melee defence | stab 50, slash 50, crush 10 | stab 100, slash 100, crush 100 |
| Magic defence | 100 | 10 |
| Ranged defence | 100 | 10 |
| Overhead | Protect from Magic + Missiles (visual only) | Protect from Melee (visual only) |

Fight:

- Aggressive, 5x5, max hit 31 on every style.
- At range: 50% magic, 50% ranged. In melee range: 1/3 melee, 1/3 magic,
  1/3 ranged (Lost City `kalphite_queen.rs2`, wiki).
- Melee is a normal accurate hit. Ranged and magic always "land" (the accuracy
  roll succeeds); protection prayer only rolls damage to 0.
- Ranged: spine projectile, hits up to 5 players, drains 1 prayer when the
  damage roll is > 0. Nearby players around the primary target are also hit.
- Magic: lightning projectile that chains from the primary target to further
  players, re-using the previous target's coordinates as the next launch point.
  The first and second target land on the same tick.
- Overheads are cosmetic; KQ's real defence comes from the NPC defence bonuses
  above. Do **not** set `varn.protect_*` to 100 — that would make her immune.
- First form death: death animation, 4 ticks later transform to 965, legs loc
  `loc.kalphite_update_queen_emerging_legs`, emerge spotanim, then she is
  attackable. Wiki says the transition is 20 ticks from death; the capture
  shows transform at +4 and first attack at +17.
- Second form has a 20-minute timer. If it expires she reverts to 963 with the
  remaining hitpoints; killing the reverted first form spawns a fresh 255 HP
  second form.
- If combat stops for 5 minutes her health resets completely.
- While within 10 tiles of a bulging cocoon, each hit has a 1/20 chance to
  hatch an aggressive `npc.kalphite_worker_chamber` (961) at the cocoon. The
  worker plays `seq.kalphite_hatching` and despawns after ~500 ticks (Lost
  City reference; verify against OSRS timing).
- Stat drains on the first form carry over to the second form (do not reset
  combat stats on transmog).

## Packet-log facts to build against

All names below are gamevals from the current cache.

Lair access (rev 234):

- Surface entrance `loc.kalphite_burrow_entrance` (3827) at `(3227, 3108, 0)`.
  Using a rope sets `varbit.kalphite_chamber_entrance_rope` (11706) to 1,
  changes the loc to `loc.kalphite_burrow_entrance_withrope` (3828), consumes
  the rope and teleports to `(3483, 9510, 2)`.
- `loc.kalphite_burrow_entrance_withrope` op-1 teleports to the same point;
  using another rope gives "There's already a rope attached to this entrance."
- `loc.kalphite_burrow_exit` (3829) teleports to `(3226, 3108, 0)`.
- Upper lair -> lower chamber entrance `loc.kalphite_chamber_entrance_update`
  (23609) at `(3509, 9497, 2)`. Rope changes it to
  `loc.kalphite_chamber_entrance_withrope` (10230).
- `loc.kalphite_chamber_entrance_withrope` op-1 teleports to
  `(3508, 9493, 0)` (the KQ chamber). Exit `loc.kalphite_chamber_exit` (3832)
  teleports back to `(3508, 9497, 2)`.

Spawns observed in rev 234:

- Upper lair, level 2 (`kalphite_larva` 966, `kalphite_worker` 955,
  `kalphite_soldier` 957) at `(3486,9509)`, `(3474,9519)`, `(3477,9501)`,
  `(3495,9501)`, `(3497,9508)`, `(3489,9524)`, `(3471,9514)`, `(3495,9494)`.
- KQ chamber, level 0: `npc.kalphite_queen` at `(3474, 9496)`, two
  `npc.kalphite_lord_chamber` (962) at `(3496,9502)` and `(3495,9489)`, six
  `npc.kalphite_larva` at `(3495,9508)`, `(3484,9510)`, `(3491,9498)`,
  `(3475,9504)`, `(3472,9490)`, `(3493,9492)`.
- Fresh chamber spawns all face south (`respawnDir = South`) and have
  `creationcycle=55000`.
- Weird Old Man (`npc.kalphite_oldman` 954) is at `(3223, 3104, 0)` and faces
  north in the capture.

Attacks / visuals:

| Action | First form | Second form |
|---|---|---|
| Magic anim | `seq.kalphite_lightning` (1172) | `seq.kalphite_queen_lightning` (1170) |
| Magic cast spotanim | `spotanim.kalphite_glow` (278) | `spotanim.kalphite_queen_glow` (279) |
| Magic projectile | `projanim.kalphite_glow_travel` (280) | `projanim.kalphite_glow_travel` (280) |
| Magic impact | `spotanim.kalphite_glow_impact` (281) | same |
| Magic sounds | 557 cast, 559 impact | 558 cast, 559 impact |
| Ranged anim | `seq.kalphite_update_queen_ranged_attack` (6240) | `seq.kalphite_update_flying_queen_ranged_attack` (6234) |
| Ranged projectile | `projanim.kalphite_spine` (288) | `projanim.kalphite_queen_spine` (289) |
| Ranged sound | `kalphite_queen_spines` (555) | same |
| Melee anim | `seq.kalphite_update_queen_jaws_attack` (6241) | `seq.kalphite_update_flying_queen_stinger_attack` (6235) |
| Defend anim | `seq.kalphite_update_queen_defend` (6232) | `seq.kalphite_update_flying_queen_defend` (6237) |
| Death anim | `seq.kalphite_update_queen_death` (6242) | `seq.kalphite_update_flying_queen_death` (6233) |
| Idle / walk | `seq.kalphite_update_queen_ready` (6239) / `seq.kalphite_update_queen_walk` (6238) | `seq.kalphite_update_flying_queen_ready_walk` (6236) |

Phase transition (rev 227, ticks 2448–2485): death anim 6242, sound 564;
at +4 ticks `transformation id=965`, `level_change 333`, spotanim 1055,
`seq.kalphite_update_flying_queen_emerging` (6270), legs loc 23591 at the
death tile, sound 552. The legs loc disappears at +13 ticks. Second-form
death 6233 at tick 2479, sound 553, NPC removed 6 ticks later, drops appear,
`varp.total_kalphite_kills` increments.

Projectile geometry from the captures:

- First-form spine: `starttime=30`, `startheight=30`, `endheight=31`,
  `angle=20`, `progress=255`; endtime scales with distance (e.g. 58, 82, 106).
- Second-form spine: same but `projanim.kalphite_queen_spine` (289), start 30,
  end 31, angle 20.
- Magic: first form `starttime=45`, `startheight=65`, `endheight=43`,
  `angle=10`, `progress=144`; second form `starttime=10`, `startheight=63`,
  end 31, `progress=170`. Impact spotanim 281 is sent with the flight duration
  as its delay.
- The magic chain starts at `npc_coord + (2, 0, 2)` like Lost City, and each
  next projectile starts from the previous target's tile.

## Implementation design

### New module

`content/bosses/kalphite-queen/`

- `KalphiteQueen.kt` — `BossPluginScript` registering
  `npc.kalphite_queen` and `npc.kalphite_flyingqueen`.
- `KalphiteQueenAttack.kt` — custom magic-chain and ranged-splash externals.
- `KalphiteQueenPhase.kt` — death, transmog, legs loc, 20-minute revert and
  5-minute reset.
- `KalphiteQueenCocoons.kt` — 1/20 hatch roll on incoming hit near an egg.
- `KalphiteQueenLair.kt` — rope/entrance/exit locations and teleports.
- `KalphiteQueenInstance.kt` — only if we implement the OSRS ironman instance
  (decision below).
- `KalphiteQueenDebug.kt` — admin commands.
- `pack/src/main/resources/pack/configs/kalphite_npcs.toml` — NPC
  `respawnDir` / `wanderRange` overrides, cache-first.
- `src/main/resources/gamevals.toml` — only new custom symbols (music rows /
  instance row if needed).

Registering: no manual registration; `PluginScriptLoader` discovers the
`PluginScript`/`BossPluginScript`. `build.gradle.kts` follows the boss modules
(`api.bosses`, `api.pluginCommons`, `api.npc`, `api.repo`, `api.player`,
combat commons, instances if used).

### Boss spec

Use the declarative DSL for the attack loop and states:

- Phase `first` (`npc.kalphite_queen`): attackRate 4; weighted selector with
  `WithinMeleeRange` melee weight 1, magic weight 1, ranged weight 1; when not
  in melee range, only magic/ranged. Head icon `(slot 0, graphic 440, index 6)`
  on spawn.
- Phase `second` (`npc.kalphite_flyingqueen`): same selector but melee uses
  the stinger anim; head icon index 0 on entry.
- First-form death is scripted, not a normal respawn: on `NpcDeath`, run
  6242, wait 4 ticks, spawn legs loc 23591, `changeType` to 965, play 6270
  and spotanim 1055, wait until the emerge finishes, then resume combat.
- Second form gets a 20-minute timer. On expiry: `changeType` back to 963,
  keep current HP and stat drains, set first-form head icon. Killing the
  reverted first form must spawn a fresh 965 at full HP (encounter HP reset),
  per OSRS.
- 5-minute no-combat reset: track last hit/attack tick; when idle for 300
  ticks reset HP and stats to full and clear the encounter. Use a
  `worldQueues` timer, not a busy loop.
- Stat drains are not reset on the 20-minute revert.

Magic chain and ranged splash need Kotlin because the DSL has no chained
multi-target projectile. Implement `external("kalphite.magic_chain")` and
`external("kalphite.ranged_splash")`:

- Collect targets within 10 tiles (magic) / 5 tiles (ranged), ordered by
  distance, capped at 5 (ranged; verify magic cap from OSRS).
- Roll damage once per target with 0..31, respect protection prayers, drain
  prayer on ranged damage > 0.
- Magic: play 278/279, 1172/1170, sound, then for each target fire 280 from
  the previous target tile, impact 281 with the flight delay, schedule the
  hit and retaliation, and re-use the target tile as the next source.
- Ranged: fire 288/289 from `npc_coord + (2,0,2)`, hit each target after
  `flight / 30` ticks, sound 555 once.
- Reuse the existing projectile/hit APIs and `playersIn`/distance helpers;
  do not hand-roll packet sending.

Cocoons:

- On an incoming NPC hit, roll 1/20. If successful, find a nearby
  `loc.kalphite_egg` / `loc.kalphite_chamber_egg_update` within 10 tiles of
  the boss centre (query `LocRepository`, no hardcoded coordinate list), play
  `seq.kalphite_egg_open`, spawn 961 on the loc tile, play
  `seq.kalphite_hatching`, and give it a 500-tick lifetime. Workers spawned
  this way are owned by the encounter so they are removed on reset/death.

Lair access:

- Use `onOpLocU`/`onOpLoc1` handlers on the gameval locs.
- Rope state persists through `varbit.kalphite_chamber_entrance_rope`
  (11706). Consume one rope only when placing, send the "already attached"
  message otherwise.
- Teleports match the packet-log coordinates above. Validate every destination
  with `gradlew :or-cache:dumpLocs` before testing so we never land inside a
  wall or an unwalkable tile.
- The Dorgesh-Kaan tunnel and the 86-agility crevice can be a follow-up
  (decision below).

NPC configs (cache-first):

- Add a pack `kalphite_npcs.toml` with explicit `respawnDir` and
  `wanderRange` for the NPCs observed: queen 963 (south), flying queen 965,
  worker 955/961, soldier 957, lord 962, larva 966, old man 954 (north).
  Keep the cache's existing values where they already match OSRS (verify by
  dumping the NPC types before writing overrides).
- Do not set facing in scripts for normal spawns; only the phase transition
  and instance spawns need scripted facing.

Music:

- Add modern music rows to
  `or-cache/src/main/kotlin/dev/openrune/impl/Music.kt`:
  - `dbrow.music_modern_kalphite_lair` for `area.kalphite_lair`
  - `dbrow.music_modern_kalphite_cave` for `area.kalphite_cave`
  - track `dbrow.music_insect_queen` (cache midi 260, "Insect Queen")
  - `auto_script = true` as with the Lumbridge row.
- Register the two dbrow IDs in the module's `gamevals.toml` (next free
  range around 64682+), then `buildCache`.
- No script-based music switching; the modern music area player already
  handles `area` + `dbrow` columns.

Drops / collection log:

- `content/drops/.../kalphite_queen.toml` already exists and matches the wiki
  for main, consumables, rare drop table and most tertiaries. Audit it and add
  the missing tattered head (256th kill guarantee) if we can drive it from
  `varp.total_kalphite_kills`.
- Collection log row and `varp.total_kalphite_kills` already exist; verify
  the kill increments through the generic killcount plugin and that the
  collection popup fires.
- Pet (`obj.kqpet_walking`, 1/3000) is in the pet drop table already.

### Debug commands

Add admin-only commands in the boss module (not permanent gameplay):

- `::kq` — teleport to a safe tile in the KQ chamber (validated, not inside a
  wall).
- `::kq phase` — force first/second form.
- `::kq reset` — despawn/respawn KQ and reset HP.
- `::kq cocoon` — force a cocoon hatch (for deterministic worker verification).
- `::kq spawns` — print nearby kalphite NPCs with id, coords, facing and
  wander range, so spawn/facing checks are visible in-game.
- `::kq music` — print the current music area/track (or rely on the client
  music tab).

All commands use gameval names internally and are gated by the existing admin
command permission.

## Phases and commits

1. `feat: add kalphite queen boss scaffold and lair access`
   - module, build file, rope/entrance/exit handlers, debug teleport.
   - verify: `gradlew :content:bosses:kalphite-queen:build`, then in-game
     ropes and both teleports.
2. `feat: implement kalphite queen forms and attacks`
   - first/second form spec, head icons, melee/magic/ranged, magic chain,
     ranged splash, phase transition.
   - verify every animation/projectile against rev 224/227 logs.
3. `feat: add kalphite queen cocoons and encounter resets`
   - 1/20 worker hatch, 20-minute revert, 5-minute reset, stat-drain carryover.
4. `feat: add kalphite lair music and npc movement config`
   - `Music.kt` rows, pack NPC overrides, `buildCache`.
   - verify `Insect Queen` plays in the lair and on the surface hive area.
5. `feat: audit kalphite queen drops and collection log`
   - tattered head, kill count, collection popup, brimstone key.
6. Optional: OSRS ironman instance (decision below).

Each phase gets a commit and a short in-game verification note. Tests to add:

- Magic chain target ordering and per-target damage rolls (pure logic).
- Ranged splash cap and prayer drain (pure logic).
- Cocoon roll only spawns within range and only for `kalphite_queen`/
  `kalphite_flyingqueen`.
- Phase transform preserves HP/stats and a reverted first-form kill produces
  a full-HP second form.
- Drop table has no item duplication/loss path (existing drop framework
  covers this; add a KQ table test if the test harness supports it).

## Verification in the live client

- Start server with the existing target (`Openrune 242`), create/use a test
  account, `::kq` to the chamber.
- `interact_npc { npcName: "Kalphite Queen" }`, observe `get_effect_history`
  and `get_projectile_history` against the log table above.
- Kill the first form, confirm 4-tick death -> transform -> legs -> second
  form, then kill the second form and confirm drops/killcount.
- Stand at range and in melee to confirm the 50/50 and 1/3 style splits.
- Verify ranged prayer drain and splash with a second account/player if
  available; otherwise use `get_var_history` and the combat log.
- Verify cocoon hatch with `::kq cocoon` and count worker lifetime.
- `dump_interface`/music tab for the area track.
- Check reachability with `get_client_state` + `dumpLocs`; never assume a
  failed interaction is a bug until collision/LOS is checked.

## Decisions to confirm

1. Lair scope:
   - A (recommended): full rope access + upper lair + KQ chamber + music +
     drops audit; defer the Dorgesh-Kaan tunnel and 86-agility crevice.
   - B: ropes and boss chamber only.
   - C: everything, including Dorgesh-Kaan tunnel, crevice, diary gates,
     braziers and the OSRS ironman instance.
2. Ironman instance:
   - A (recommended): shared lair first, then add the ironman-only copied
     region as a second stage on this branch.
   - B: shared lair only.
   - C: instance only.
3. Edge timers (20-minute revert, 5-minute combat reset) in the first pass:
   - A (recommended): yes, they are part of 1:1 behaviour.
   - B: defer until the core fight is verified.

## Final status

Implemented and live-verified on `feat/kalphite-queen`:

- Rope entrances/exits, upper lair access and `::kq` teleport.
- Two-form encounter: first-form lethal hit starts a 3-tick predelay, 4-tick death
  and 13-tick emerge (20 ticks total), then second form at 255 HP. The queen is
  invulnerable and interrupted while transitioning; legs spawn at transform and are
  removed 9 ticks later.
- A transition deadline clears the first-form damage gate even if the
  scripted ability is interrupted, so the fight can never stick at 0 HP.
- Generic boss combat now stops the attack loop once the npc reaches 0 HP.
- Melee/magic/ranged selection, magic chain and ranged splash.
- Kill count updates via OSRS varp 1516 (the cache dump has no gameval
  symbol for it) and prints the OSRS message.
- Tattered head is guaranteed once from kill 256 onwards, delivered as a ground
  drop through `LootDelivery` (so it also credits the collection log and loot
  tracker). A permanent custom varp `varp.kalphite_tattered_head_claimed` (65750)
  guards older saves whose kill count is already above 256.
- Drop table, remains and loot delivery confirmed in live play.
- Modern music dbrows for the lair and surface cave (`Insect Queen`).
- NPC pack overrides keep the queen and kalphite spawns on South facing
  with wander 5, matching the captured spawns.
- Ironman copied-region instance: each ironman entering the chamber rope
  gets a private copy of region 13972 with the queen, two chamber lords and
  six larvae at the packet-log spawn coords, and returns to the shared
  upper lair on exit. Rejoining an empty instance reuses the same session.
- The 20-minute revert was force-tested with `::kqrevert 10`: the airborne
  queen reverted to crawling form and retained 50/255 HP.
- The 5-minute reset was force-tested with `::kqresetfight 10`: the queen
  returned to crawling form at 255/255.
- Cocoon hatching was force-tested with `::kqcocoon`; a chamber worker
  (npc 961) spawned from a cocoon in the instance.
- Dorgesh-Kaan tunnel (`loc.kalphite_hive_wall_update_entrance` 23596 and
  `loc.dorgesh_caves_kalphite_l/r` 22656/22657) uses the existing transport
  rows for both directions and gates on Death to the Dorgeshuun. The exact
  landings are (2711, 5206, 0) from the lair and (3514, 9521, 2) /
  (3514, 9520, 2) back from the dungeon.
- 86-Agility crevice (`loc.kalphite_wall_shortcut` 16465) requires the
  Desert Elite Diary and plays the captured three-stage squeeze:
  sequences 2594/2590/2595, sounds 2676/2489/2490, three 30-cycle exact
  moves from (3500,9510) to (3506,9505) and back.
- Crack (`loc.kalphite_peek_crack` 29705) and the chamber entrance's
  third option ("Look-inside") report lair occupancy and how long it has
  been empty; the count includes private KQ instance occupants.
- The two ironman indicator braziers (`kalphite_ironman_brazier_multi_off`
  43471 / `_multi_on` 43473) at (3507, 9491, 2) and (3507, 9505, 2) light
  while any private KQ instance has an occupant and go out when the last
  one leaves.
- Debug commands: `::kq`, `::kqspawns`, `::kqinfo`, `::kqhp <hp>`,
  `::kqkc <kills>`, `::kqreset`, `::kqinstance`, `::kqrope`,
  `::kqphase first|second`, `::kqrevert [ticks]`, `::kqresetfight [ticks]`,
  `::kqcocoon`, `::kqlair`, `::kqtunnel`, `::kqcrevice`, `::kqlairinfo`.
- Spawn audit: every upper-lair and chamber kalphite observed in the
  capture reports `face=South wander=5`; the different `spawnangle` values
  in the packet log are the NPCs' current facing from wandering, not their
  respawn direction.
- The real 20-minute second-form revert was verified in the live chamber:
  the airborne queen reverted to `npc.kalphite_queen` and retained
  `102/255` hitpoints.
- The real 5-minute no-combat reset was verified live: after leaving the
  chamber and waiting out the timer, the queen was `255/255` again.
- The crevice's elite-diary and 86-Agility gates were verified with their
  exact denial messages, and the squeeze sounds were observed on the same
  ticks as the packet log.

### Parity alignment pass (implemented)

- First- and second-form melee use a Stab accuracy roll with max hit 31 and weight
  2 melee / 1 magic / 1 ranged; melee sounds 563/551 go to players within
  15 tiles.
- Magic end times are `10 + 15*d` (first form) and `10 + 3*d` (second form); each
  chained projectile starts from the previous impact. Ranged end time is
  `10 + 8*d`. Magic hit delays round up, ranged hit delays round down; impact
  sound 559 has radius 10 on the first form, and second-form magic/spine sounds
  are plain synth sounds within 15 tiles.
- Phase two uses a 3-tick predelay before the death animation, transforms 4 ticks
  later with captured legs facing 0/3, starts the 20-minute revert timer at
  transform, and removes the legs 9 ticks after transform. Transition callbacks
  are token-guarded, lethal damage from any source starts the transition, and
  final-form lethal damage is no longer clamped.
- Cocoon rolls occur on every non-lethal hit on either form, including zero-damage
  and non-player hits. The cocoon search centre is the queen's tile + `(2,2)`;
  the loc plays animation 6272 and then 6273 four ticks later with sound 556
  (radius 10). Workers spawn at the cocoon facing its rotation, play hatching
  animation 1188, and teleport two tiles on the next tick in that direction.
- Lair ropes use separate varbits for the surface entrance (11706) and chamber
  (`kalphite_rope_2` 4587 = 1, `kalphite_chamber_entrance` 11705 = 2). Completing
  the Hard Desert Diary makes ropes permanent; otherwise they last
  `constants.lootdrop_duration` and clear their varbits on despawn. Empty entrance
  climb-down ops report `You need a rope to do that.`, and the duplicate
  empty-entrance transport rows were removed.
- The Weird Old Man has the wiki/Lost City dialogue set (including the looping
  scream and `mesanim.scared`) and wanders again instead of being frozen.
- Elite clue rate is 1/100; no normal drop-table row exists for the tattered head.
- Focused unit tests cover projectile end times and chain timing, hit delays,
  cocoon exit direction, and the tattered-head once-only predicate.

### Remaining optional / unverified gaps

- GIM/solo instance despawn and reuse rules.
- Exact `listen`/empty-duration/multi-occupant wording in the lair state peek.
- Dorgesh-Kaan tunnel op messages.
- Spectral spirit shield prayer-drain reduction.
- The post-April-2026 crevice animation change (the captured logs predate it).
