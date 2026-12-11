# Guardians of the Rift + Temple of the Eye — implementation plan

Status: M0-M4 implemented and live-tested; M5 partially implemented; M6 not started; the Temple
of the Eye quest track is complete, with the Enter the Abyss miniquest now implemented. Last
updated 2026-11-25 (Enter the Abyss implemented).

Branch: `feature/guardians-of-the-rift`, based on `origin/main` (`fb1d598d`).

Scope of this plan: the **Guardians of the Rift** minigame, 1:1 with OSRS revision 240.2, with the
**Temple of the Eye** quest built in parallel as a second workstream (decision 2026-11-23).
GOTR access stays behind `QuestRequirements`; the default server config (`assume-completed`) keeps
it testable while the quest is being built.

Decisions recorded 2026-11-23:

- Round start: the first player entering the lobby starts the countdown; empty worlds stay idle.
- Joining: lobby and the 201-tick preparation phase only; denied once creatures spawn.
- Reward storage: three custom permanent varps (elemental points, catalytic points, total searches).
- Order: minigame and quest in parallel; the first milestone is correspondingly larger.

## Implementation status (2026-11-24)

- **M0** done. `buildCache` now merges plugin `gamevals.toml` files itself; a separate
  `mergePluginGamevals` run is no longer required. Content packs are discovered by
  `PluginPack` implementations (`GotrPluginPack`), so a pack module without one is ignored.
- **M1** done and live-verified: phases, HUD 746, atmosphere 745, barrier pass/quick-pass/peek/
  visual-effects, remove/deny messages, phase timings and portal pair/timer arguments.
- **M2** done and live-verified: mining, workbench, cell tables, altar stones + cell charging, altar
  enter/exit, Great Guardian feeding, barrier placement/strengthening/recharging/repair and guardian
  assembly. Talisman rolls still need a dedicated live pass.
- **M3** done and live-verified: waves, barrier carriers/headbars, damage, destruction message,
  guardian combat, fallen guardian spawns, the 60% surge (50 damage to every standing barrier).
  Wave sizes are still the provisional `members + 3` model.
- **M4** done except exact parity for the huge portal return leaf. Portals animate, the first two
  pairs are medium-or-better, agility shortcut and huge-remains access are in.
- **M5** partial: payout/points, reward rift Search/Check/Big-search, loot table (minus Atlax's
  diary), Felix shop via the native omnishop rows (`dbrow.gotr_reward_shop_*` in
  `dbtable.omnishop_shop_data`, so stock, pearl prices and quest variants come from the cache),
  music tracks, collection-log grants and duplicate guards, ring of the elements, amulet of the eye
  and deposit pool are implemented. The Raiments of the Eye's 10%-per-piece / 60%-full-set extra
  rune bonus is implemented for every colour, including the red pieces, for normal, combination and
  guardian-essence crafts (bonus runes give no XP), and the abyssal dyes recolour and revert the
  hat, robe top and robe bottoms. The abyssal lantern is implemented: lighting with six logs,
  extinguish, inspect, its rune/talisman/energy/pouch effects and its light source. Still open: the
  win/lose summary scoreboard, plus the lantern evidence gaps recorded below. Pearl sacrifice and
  item destroy text are implemented (see the open items).
- **Quest track** live-verified end-to-end (2026-11-25): the Temple of the Eye quest is registered
  as `quest_templeoftheeye` (`varp.tote_primary`, `varbit.tote`, stages 0..130) with its journal,
  rewards and the full overworld/wizard-tower dialogue flow. The live pass reached every stage:
  Wizard Persten start and amulet hand-over; Mage of Zamorak tea/bucket task and one-time Abyss
  teleport `(3039, 4836, 0)`; Dark Mage wash, six-energy order puzzle (`tote_abyssal_energy_*`
  varbits) and incantation; Persten incantation copy, amulet return and one-time Wizards' Tower
  teleport `(3112, 3168, 0)`; Sedridor incantation hand-in; Traiborn's three apprentice riddles
  and the answer `11`; the incantation cutscene and temple arrival `(2400, 5637, 0)`; temple
  apprentice discoveries, Persten's vision and the abyssal rift; the Great Guardian summary and
  the final Sedridor report. Completion was confirmed at `tote=130`, `varp.qp=1`, medium pouch in
  the inventory and the expected Runecraft reward (5,000 base, scaled by the server rate). The
  post-quest Sedridor dialogue and the GotR portal entry were also verified.
  The Mage of Zamorak visibility hack is gone: **Enter the Abyss** is now its own miniquest
  (`miniquest_entertheabyss`, `varp.abyssal_miniquest`, stages 0..4) with the Wilderness/Varrock
  mage dialogue, scrying-orb readings from the five essence-mine teleporters (`rcu_essencespot_*`
  varbits), the pre/post Battle Runes shops, the 1,000 Runecraft XP, abyssal book and small pouch
  rewards, the Abyss teleport and the post-quest lore/incantation dialogue. Temple of the Eye now
  checks real `miniquest_entertheabyss` completion. The vision message box overflow was fixed by
  splitting it into six short boxes.
  Tutorial gap closed (2026-12-10): the full Guardians of the Rift tutorial now follows the
  capture step for step - Felix's cell, Tamara's barrier tile, both weak guardians, the runic
  energy/fragment/workbench loop, the Mind and Water altars, the talisman return, the medium cell
  barrier upgrade and the Great Guardian finale. State lives in `varbit.tote_rift_tutorial`
  (`13759`) with the sub-step varbits for the guardians/workbench/barrier chat; the tutorial scene
  is restored on login (tile, barrier, portals, assembled guardians and the current creature
  wave). The fixed 4,210 tutorial Runecraft XP is granted at the capture's milestones (30 barrier,
  30 per weak guardian, 46 per Mind essence, 30 recharge, 750 per Great Guardian power, 50 per
  Water essence, 100 medium guardian, 110 medium barrier, 1,650 final power) and the normal altar
  craft XP is suppressed inside the tutorial. Abyssal creatures escalate with the scene rebuilds
  (one leech, then two leeches, then two walkers, then two guardians), fight the guardians and
  damage the barrier. The sub-stage numbers follow the capture: first power 75, Water portal 80,
  second power 85, medium guardian 90-95 and talisman return 100. The tutorial workbench grants
  its normal base Crafting XP, and the guardian, mining and altar XP are forced to base rate so
  the 4,210 total stays fixed. Temple NPC spawns now ignore NULL-uid repo entries after scene
  rebuilds, and the medium elemental guardian replaces the weak one at the post. Remaining minor
  gaps: the medium-pouch "already acquired" check covers the inventory, not the bank; and the
  Abyss's skull/prayer-entry effects beyond the prayer drain are not implemented. The tower,
  arrival, stage-100 temple, vision, rift and tutorial scenes run in a packed private scene
  montage decoded from the capture, including both vision destination levels and the tutorial
  window, with the quest scene exit anchor persisted across logout. Evidence: the wiki transcripts,
  `temple_of_the_eye.txt` in the quest captures directory, and the 2026-12-11 live full run (stage
  15 through Sedridor: every dialogue and stage, the 4,210 tutorial Runecraft total, +250 Water
  altar, +110 medium barrier, +1,650 final power, +1 Mining per fragment, base workbench Crafting,
  mid-tutorial logout/login at stage 60, post-fix stage-100 restore, and the Sedridor hand-in at
  stage 130 with the 5,000 Runecraft XP reward and medium pouch). The 43731 tutorial
  uncharged-cell table was re-verified from an empty inventory: it adds `obj.gotr_cell_uncharged`,
  and the Water altar charges that table cell into the medium cell. The second mining/workbench
  loop was run from the guardian remains and workbench rather than spawned items.
  Latest capture pass (2026-11-26): private-window transitions reopen the orbs interface and re-sync
  `4716`/`4717`/`4722` against the live map clock, so the HUD and regen timers survive the scene
  rebuild. Pending logout now cancels a suspended dialogue and skips the scene rebuild, so logging
  out from a private window returns to the login screen cleanly.
  Capture parity pass (2026-12-10): scene reveals now follow the captured settle ticks (tower camera
  +1, vision camera +3, temple/rift/tutorial teleport and reveal spacing), the vision keeps its
  purple fade overlay until the return and runs the tracked walk toward the Stone of Jas, and
  Persten's "Blurite Rock?" / player "Jas!" exchange happens before the return teleport instead of
  after a black fade. The arrival apprentices each play `synth.quick_teleport` as they land. In the
  capture, `2249 [303:1]` / `if_sethide 303:5` is the HP bar HUD clear already used by
  `clearHealthHud`, `31588` at `2397..2401,5680` is `loc.invisible_type8_blockrange` with the
  captured shape/rotation, and `239:4` is the now-playing text in the 242 cache this server serves
  (the OSRS 242 capture's `239:9` is its own cache numbering). Fresh capture
  `20261210T155749-5628142.txt` (2026-12-10) confirms the timings against `temple_of_the_eye.txt`:
  tower fade/scene/camera/fade/dialogue `359/361/362/363/365` vs `4438/4440/4441/4442/4444`;
  arrival `386/388/403/404/411/413/420/421` vs `4466/4468/4483/4484/4491/4493/4500/4501`;
  vision `649/651/654/655/662/667/675` vs `4607/4609/4612/4613/4620/4625/4633`;
  rift `697/698/699/701` vs `4656/4657/4658/4660`; tutorial `819/821/823` vs
  `4865/4867/4869`. Logging out from the tutorial private scene reached `LOGIN_SCREEN` with
  `logout_withreason reason=requested` and no server errors. The fresh transcript also shows the
  three cutscene music unlocks at the captured ticks and the arrival formation at z5635/5636.
  Remaining fresh-capture deltas were checked and are cache/protocol-only:
  the vision-return `rebuild_region_v2 ... reload=false` is the private-scene switch from the
  vision window to the basement view, and the `Jas!` frame shows the temple fully rendered with no
  loading screen; `3145` is encoded as int because rsprot's `RunClientScript` encoder has no
  boolean argument type (0/1 is received correctly); all 400 NPC adds in the transcript carry
  `jump=true`, including ordinary world spawns, so it is an `npc_info_large_v6` add-block artifact,
  not a cutscene spawn difference; `239:4` is `music:now_playing_text` in the served 242 cache;
  `162:568` is the same cache's chatbox host; and `6021` at reveals is a client-side toplevel/camera
  script used by this gameframe. Visual proof screenshots: `cutscene-tower-reveal.png`,
  `cutscene-arrival-reveal.png`, `cutscene-temple-reveal.png`, `cutscene-vision-reveal.png`,
  `cutscene-vision-return.png`, `cutscene-rift-reveal.png`, `cutscene-tutorial-reveal.png` under
  `%TEMP%\opencode\`.


## Sources

- Wiki: [Guardians of the Rift](https://oldschool.runescape.wiki/w/Guardians_of_the_Rift),
  [Strategies](https://oldschool.runescape.wiki/w/Guardians_of_the_Rift/Strategies),
  [Rewards Guardian](https://oldschool.runescape.wiki/w/Rewards_Guardian),
  [Guardian remains](https://oldschool.runescape.wiki/w/Guardian_remains),
  [Large guardian remains](https://oldschool.runescape.wiki/w/Large_guardian_remains),
  [Huge guardian remains](https://oldschool.runescape.wiki/w/Huge_guardian_remains),
  [Fallen guardian](https://oldschool.runescape.wiki/w/Fallen_guardian),
  [Temple of the Eye](https://oldschool.runescape.wiki/w/Temple_of_the_Eye).
- Packet captures in `D:\Runescape\sniffs\guardians of the rift`:
  - `rsprox-1840-rev227.txt` — main GOTR capture, 25+ rounds, Leagues world.
  - `rsprox-566-rev227.txt` — second GOTR capture, useful for round boundaries.
  - `temple_of_the_eye.txt` - quest/tutorial instance; parallel quest workstream.
  - `rsprox-3285-rev234.txt` — later revision, not GOTR content.
- Cache dumps: `Joshua-F/osrs-dumps` `config/dump.npc`, `dump.loc`, `dump.varbit`,
  `dump.varp`; and the rev 241 gamevals in `D:\Runescape\OpenRune\Content Packed`.
- Reference sketch: `D:\Runescape\OpenRune\Content Packed\content\minigames\gotr`.
  It is used as a **checklist**, not copied blindly. Its known gaps are listed below.

## What the captures establish

Tick values below are the capture section numbers (one section per game tick). `t=0` is the tick
that prints `The rift becomes active!` at section 260 of `rsprox-1840`.

| Event | Capture evidence | Timing / constant |
|---|---|---|
| Round start | `260` | `PREPARATION_TICKS = 201` |
| "Creatures ... attack in 120 seconds" | `261` | 1 tick after start |
| First creature wave + rift phase change (`gotr_abyssal_rift_phase1` → `gotr_abyssal_rift`) | `461` | `t + 201` |
| First portal pair opens | `462` | `t + 202` |
| Portal pair rotates | `494, 528, 560, ...` | every 33 ticks |
| First huge-remains portal | `526` | `t + 266`; lasts ~44 ticks |
| Huge-remains portal cadence | `766-526=240`, `996-766=230`, `1730-1490=240` | 230 ticks nominal; verify rounding/off-by-one |
| "The rift burns intensely" (60%) | `853` | power bar crosses 60% |
| "The Great Guardian is fully charged" | `1103` | power reaches 100% |
| "successfully closed the rift" | `1135` in 566; `+32` from full | `CLOSE_ANIM_TICKS = 32` |
| "Portal Guardians close their rifts" | `6221` vs full `6138` | `+83` from full / `+51` from close |
| "rift will become active in 30 seconds" | `6224` | `+86` from full |
| 10 s / 5 s / 3 / 2 / 1 / next active | `6258/6266/6271/6272/6273/6274` | `+120/128/133/134/135/136` |
| Failure | `7556` ("defeated"), next active ~`7659` | 104 ticks from defeat to active |
| Creature waves | creation cycles `332599, 332675, 332751, ...` | every 76 ticks |
| HUD updates | `runclientscript 5980` on even ticks | send every 2 ticks |

Portal pair rules from the HUD arguments:

- One elemental rune (`air/water/earth/fire`) and one catalytic rune
  (`mind/body/cosmic/chaos/nature/law/death/blood`) are open together.
- The pair never repeats the previous rune for the same family.
- The first two pairs are forced to medium-or-better portals on OSRS. The capture only proves the
  pair rotation; keep the wiki rule as a TODO with a unit test once confirmed.

Reward-rift evidence (`rsprox-1840` around section 1118-1131, 144133-144500):

- Loc `loc.gotr_reward_rift` at `(3610, 9479)`, ops **Search / Check / Big-search**.
- `Search` = one point pair. `Big-search` = five rolls in one click.
- `Check` text:
  `"You have {cat} catalytic energy and {elem} elemental energy. You can use them to search the rift {min} times. You have searched the rift {total} times."`
- No points: `"There doesn't seem to be anything in the rift for you."`
- After a search: `"You can find {n} more rewards in the rift."`
- Loot messages: `"You found some loot: {n} x {item}"`, one per roll.
- 25 abyssal pearls can buy an extra roll. The loc only has three ops, so this is a flow inside
  Search/Big-search; exact UX still needs a capture. Marked as an open decision.

HUD evidence:

- Interface `746` (`interface.gotr_hud`), overlay `745` (`interface.gotr_overlay`).
- Clientscript `5980` takes exactly 11 ints:
  `elementalEnergy, catalyticEnergy, power, maxPower, hugePortalDirection, elementalRuneIndex, catalyticRuneIndex, guardianCount, guardianLimit, portalTicksRemaining, hugePortalTicksRemaining`.
- Rune indices: elemental 0-4 (`0` closed, `1 air, 2 water, 3 earth, 4 fire`), catalytic
  0-8 (`0` closed, `1 mind, 2 body, 3 cosmic, 4 chaos, 5 nature, 6 law, 7 death, 8 blood`).
- The interface has no status text component; do not try to `ifSetText` a status line.
- The atmosphere overlay belongs to the temple area, not to round membership.

## Existing repo support to reuse

Do not duplicate any of this:

- `content/areas/misc/wizards-tower/.../WizardsTowerLocs.kt` — the entrance/exit portal already
  teleports between the Wizards' Tower basement and `(3615, 9470)` (GOTR lobby).
- `.data/raw-cache/map/npcs/temple_of_the_eye.toml` — static Great Guardian, Tamara, Cordelia,
  Felix and the lobby Catalytic Guardian already spawn. Adjust facing/wander through a pack
  override instead of adding duplicate spawns.
- `content/skills/runecrafting/.../EssencePouch.kt` — already knows
  `obj.gotr_guardian_essence`, pouch storage, colossal capacities and guardian-essence removal.
- `content/skills/runecrafting/.../RaimentsOfTheEye.kt` — already applies the rune bonus. Guardian
  stones must **not** use this bonus.
- `content/skills/runecrafting/.../RunecraftAction.kt` + `AltarEvents.kt` — altar crafting and
  combination runes already accept guardian essence; the GOTR side effects hook into this.
- `content/skills/runecrafting/.../essencepouch/CordeliaDialogue.kt`,
  `PouchRepairEvents.kt` — Cordelia's repair dialogue/op already exist.
- `content/other/pets/.../PetsTable.kt` / `PetMorphsTable.kt` — rift guardian pet and Guardian's
  eye morph already registered.
- `or-cache/.../CollectionLogCategoriesTable.kt` — `dbrow.collection_log_category_guardians_of_the_rift`
  already maps the completion varbit and `varp.total_gotr_kills`.
- `api/shops` — inventory and varbit currencies; add an abyssal-pearl currency row.
- `api/player/music/MusicPlayer` + `or-cache/.../impl/Music.kt` — modern music area support.
- `api/instances` is **not** appropriate: GOTR is public world content, not a private instance.

## Gaps in the Content Packed sketch

These are deliberately not repeated:

- No guardian stones, cells or portal talismans are minted when guardian essence is crafted at an
  altar. This is the core missing gameplay loop.
- Failure grace timing is wrong (`graceStartCycle = cycle - 86` gives ~50 ticks; capture says 104).
- Uncharged cells are only allowed in `LOBBY`, but OSRS allows weak barriers/guardians during the
  201-tick preparation phase.
- No fallen guardian on rift-guardian death and no 28-tick despawn.
- No barrier-destroyed message, no cell cleanup between rounds, no 30 s cell removal.
- Target formula has no >20-player overflow scaling.
- No music, win/lose jingles, rewards table, reward rift, pet roll or collection-log updates.
- HUD `status` text targets a layer, not a text component.
- Membership is keyed by display name; use stable player identity instead.
- Creature/guardian stats deviate from cache params (see below).

## Data already in the cache (do not hardcode)

Use these real gamevals everywhere. Names are final; symbol lookup is generated after
`buildCache`.

- NPCs: `npc.gotr_great_guardian`, `npc.gotr_cordelia`, `npc.gotr_tamara_parent`,
  `npc.gotr_reward_trader` (Apprentice Felix), `npc.dt2_catalytic_guardian` (lobby statue),
  `npc.gotr_abyssal_leech`, `npc.gotr_abyssal_walker`, `npc.gotr_abyssal_pyramid`,
  `npc.gotr_guardian_{mind,chaos,death,blood,air,water,earth,fire}`,
  `npc.gotr_barrier_npc_tier{1..4}` and `_large` variants.
- Objects: `obj.gotr_guardian_fragment`, `obj.gotr_guardian_essence`,
  `obj.gotr_guardian_stone_{elemental,catalytic,polyelemental,polycatalytic}`,
  `obj.gotr_cell_uncharged`, `obj.gotr_cell_tier{1..4}`,
  `obj.gotr_portal_talisman_{air,water,earth,fire,mind,body,cosmic,chaos,nature,law,death,blood}`,
  `obj.abyssal_pearl`, `obj.abyssal_needle`, `obj.guardians_eye`, `obj.abyssal_lantern*`,
  `obj.hat_of_the_eye*`, `obj.robe_top_of_the_eye*`, `obj.robe_bottom_of_the_eye*`,
  `obj.boots_of_the_eye`, `obj.gotr_intricate_pouch`, `obj.gotr_tarnished_locket`,
  `obj.gotr_lost_bag*`, `obj.gotr_amulet_of_the_eye*`, `obj.skillpetrunecrafting_gotr`.
- Locs: `loc.gotr_barrier`, `loc.gotr_barrier_closed`, `loc.gotr_barrier_noentry`,
  `loc.gotr_portal_{air,water,earth,fire,mind,body,cosmic,chaos,nature,law,death,blood}`,
  `loc.gotr_abyssal_rift`, `loc.gotr_abyssal_rift_phase1`,
  `loc.gotr_essence_tier_1`, `loc.gotr_essence_tier_1b`, `loc.gotr_essence_tier_1_large`,
  `loc.gotr_essence_tier_1_large_b`, `loc.gotr_essence_tier_2`, `loc.gotr_essence_tier_3`,
  `loc.gotr_fallen_guardian`, `loc.gotr_guardian_spawn_east`,
  `loc.gotr_guardian_spawn_west`, `loc.gotr_cell_tile_*`, `loc.gotr_barrier_tier*`,
  `loc.gotr_workbench`, `loc.gotr_uncharged_cells`, `loc.gotr_weak_cells`,
  `loc.gotr_depositchest`, `loc.gotr_reward_rift`, `loc.gotr_agility_shortcut_*`,
  `loc.gotr_agility_portal_top`, `loc.gotr_agility_portal_bottom_child`.
- Sequences/spotanims: `seq.gotr_chisel_essence`, `seq.gotr_chisel_guardian`,
  `seq.gotr_abyssal_{leech,walker,pyramid}_{attack,defend,death}`,
  `seq.statue_runestone01_{inactive,active}`, `seq.rift_guardian_*`,
  `spotanim.gotr_portal_beam_*`.
- Varbits/varps (real): `gotr_perm_0`, `gotr_temp_0`, `gotr_rewards_perm`,
  `varbit.gotr_mining_count`, `gotr_catalytic_earned_this_game`,
  `gotr_elemental_earned_this_game`, `gotr_portal_bottom_visible`,
  `gotr_player_has_finished_game`, `gotr_is_playing`, talisman toggles,
  `gotr_colourful_fade_disabled`, `gotr_colourful_fade_prompt_disabled`,
  `gotr_tamara_lock_op`, `gotr_cordelia_repair_pouch`, `varp.total_gotr_kills`.
- Interfaces/shop data: `interface.gotr_hud`, `interface.gotr_overlay`,
  `dbrow.music_gotr_minigame`, `dbrow.music_gotr_prep`, `dbrow.music_temple_of_the_eye`,
  `dbrow.gotr_shop_data_*`, `jingle.gotr_win_jingle`, `jingle.gotr_lose_jingle`.

### Cache-derived combat stats (use these, not the sketch)

`dump.npc` gives:

- Abyssal leech: 5 HP, attack speed 2, max hit 1.
- Abyssal walker: 30 HP, attack speed 4, max hit 2.
- Abyssal guardian (`pyramid`): 50 HP, attack speed 4, max hit 5.
- Elemental rift guardians: max hit 2, attack speed 4, melee.
- Catalytic rift guardians: max hit 5, attack speed 4, ranged.
- Barrier NPCs: HP 50/100/200/400, defence 20/40/50/70 (size 2, `_large` size 3).
- Creature damage values in the capture are 1-6; the above max hits match that distribution
  better than the sketch's 2/6/5 values.

## Architecture

```
content/minigames/gotr/
  build.gradle.kts
  src/main/resources/gamevals.toml          # custom varps, currency, area, queue
  src/main/kotlin/org/rsmod/content/minigames/gotr/
    GotrModule.kt                            # optional DI bindings
    GotrGame.kt                              # round/phase/members/power/payout
    GotrArena.kt                             # barriers, guardians, creatures, 60% event
    GotrRules.kt                             # all timings, cells, HP, XP, caps
    GotrHud.kt                               # native 746 + 745, CS2 5980
    GotrPortalPresentation.kt                # loc anims, huge portal lifecycle
    GotrVars.kt                              # typed accessors for real + custom vars
    GotrRewards.kt                           # point maths, reward rolls, pet/collection
    items/GotrItems.kt                       # destroy/drop/talisman toggle, cell limits
    scripts/GotrBarrierScript.kt             # pass/quick-pass/peek/visual effects/lock
    scripts/GotrMiningScript.kt              # remains + fallen guardian
    scripts/GotrWorkbenchScript.kt           # fragments -> essence
    scripts/GotrCellScript.kt                # tables, cell tiles, assembly
    scripts/GotrPortalScript.kt              # portals, altars, shortcut, huge portal
    scripts/GotrGuardianScript.kt            # feed Great Guardian
    scripts/GotrRewardRiftScript.kt          # search/check/big-search
    scripts/GotrTempleSuppliesScript.kt      # Felix shop + dialogue
    scripts/GotrMusicScript.kt               # area entry + phase tracks + jingles
    scripts/GotrSpawnScript.kt               # NPC facing/wander verification hooks
    scripts/GotrDebugCommand.kt              # ::gotr status/start/win/fail
  src/test/kotlin/...                        # maths, item conservation, lifecycle
  pack/
    build.gradle.kts
    src/main/resources/pack/configs/gotr_npcs.toml
```

`GotrGame` and `GotrArena` are `@Singleton` services ticked from
`onEvent<GameLifecycle.LateCycle> { game.tick() }`, after static map entities exist (the pattern
used by `ShootingStarScript`). All player actions go through `ProtectedAccess` scripts and call
into the game service. The service never mutates inventories directly; scripts do that with
rollback on failure.

### Round lifecycle

Use one explicit state machine:

- `LOBBY` — final 50 ticks before a round; barrier open; players may enter and pre-build weak
  barriers/guardians with uncharged cells (no XP/energy). `gotr_is_playing` is set on entering the
  arena, not at round start (capture tick 213).
- `PREP` — 201 ticks from the round start; power resets to 10%; portals closed; players may still
  join and pre-build; creatures appear at the end.
- `ACTIVE` — creatures spawn every 76 ticks; portals rotate every 33 ticks; huge portal and 60%
  event run here.
- `CLOSING` — 32 ticks after 100% power; rift close animation, creatures/guardians die. Players can
  still hand in excess guardian stones during this window (power stays capped).
- `ENDED` — 54 ticks from the end event: portals close at +51 and countdown messages start at
  +54; then `LOBBY` for 50 ticks. Total close/fail to next round start is 104 ticks.
- Do not auto-start an empty round: the countdown starts when the lobby has at least one player.

Pre-built structures persist into `PREP`/`ACTIVE`; they are only cleared when the previous round
ends (creatures/guardians die, barriers reset) and can be rebuilt during the next `LOBBY`.

This fixes the sketch's failure timing and gives one code path for both win and loss.

### Membership

- Track by `Player` identity/UUID, not display name.
- Join rules: allowed during `LOBBY` countdown and `PREP`; denied in `ACTIVE` after prep with the
  capture messages (`"It looks like the rift is already being guarded..."`); denied in `ENDED`
  with the "just finishing up" message. This matches the 24 March 2022 "enter during first phase"
  change and the capture.
- Logout/login: remove membership, clear round materials, close HUD. A login inside the arena is
  teleported to the lobby (safe, no stuck-in-round state).
- Leaving the arena (walking, teleport, death) clears round materials and membership.
- Re-entering during the same round must not reset energy earned.

### Target and power

- `target = 250 * min(n, 20) + 200 * max(n - 20, 0)` where `n` is the membership count when the
  round starts. Recompute on join during prep (verify against a capture); never shrink on leave.
- Start at `10%` of target (capture HUD 740/7400).
- Each guardian stone adds 1 to the bar; poly stones are assumed to add 1 as well (verify).
- `powerPercent = power / target * 100` floored.
- At 60% trigger the barrier-wide 50 damage once per round.
- At 100% start `CLOSING`.
- At 0% after prep start `ENDED` with the defeat message.

### HUD

- Open `interface.gotr_hud` on `component.toplevel_osrs_stretch:overlay_hud` when a player enters
  the arena (capture tick 213, before the round starts), not when they join the lobby.
- Update with `runClientScript(5980, ...)` every 2 ticks and immediately on phase/portal changes.
- Open `interface.gotr_overlay` on `overlay_atmosphere` while inside the temple; do not overwrite
  an active fade overlay and do not close it just because the HUD closes.
- Portal timers are "ticks remaining" (client multiplies by 30 ms); pass `-1` to hide.
- Huge portal direction uses enum 4254 strings; the capture uses `1=east, 2=south-east,
  3=south-west, 4=south`.

### Mining and crafting loop

- Mining: hook `SkillingProductPrepareEvent` for the GOTR remain locs + fallen guardian.
  - `tier_1`, `tier_1b`, `tier_1_large`, `tier_1_large_b` -> 1-3 fragments.
  - `tier_2` -> 2-4 fragments.
  - `tier_3` -> 4-6 guardian essence.
  - `fallen_guardian` -> 2-4 guardian essence.
  - Never depletes; 5 Mining XP per swing; Mining XP only for the first 250 fragments/essence
    per game (real `varbit.gotr_mining_count`, 9 bits).
  - Keep Varrock armour / celestial ring / mining cape doubles through the existing mining
    product pipeline if possible; otherwise document the deviation.
- Workbench: 1 fragment -> 1 essence per tick, chisel anim, Crafting XP
  `(craftingLevel / 10).coerceIn(1, 5)`.
- Altar hook: extend `RunecraftAction` with a completion event carrying
  `guardianEssenceUsed`, `rune`, `combination: Boolean` and the produced-rune count.
  GOTR listens and:
  - adds `guardianEssenceUsed` guardian stones (`elemental`/`catalytic` by altar family;
    poly for combination runes) — **not** scaled by Raiments;
  - converts one uncharged cell into the altar's cell tier/upgrades the held cell;
  - rolls a portal talisman 1/250 per guardian essence unless the toggle is set;
  - suppresses any runecrafting pet roll.
  Outside GOTR the hook does nothing.
- Cell tiers by altar: air/mind/body = weak, water/cosmic/chaos = medium,
  earth/nature/law = strong, fire/death/blood = overcharged.
- Inventory/full rules: stones are non-stackable; each add must be atomic and roll back the
  essence/craft if the stone cannot be added (confirm from a capture; the sketch does not handle
  this).

Barrier loc variants observed in the capture: `loc.gotr_barrier` in `LOBBY`, `_noentry` in
`PREP`/`ENDED`, `_closed` in `ACTIVE`/`CLOSING`. Entry is governed by the phase, not the visual.

### Barrier sites

Seven sites, verified from `loc_add_change_v1` coordinates:

| Cell tile | Wall loc | Shape/rotation | Size |
|---|---|---|---|
| `(3608, 9503)` | `(3605, 9502)` | `10`, rot `1` | 3 |
| `(3609, 9507)` | `(3607, 9507)` | `11`, rot `1` | 2 |
| `(3611, 9509)` | `(3610, 9510)` | `11`, rot `1` | 2 |
| `(3615, 9510)` | `(3614, 9511)` | `10`, rot `0` | 3 |
| `(3619, 9509)` | `(3619, 9510)` | `11`, rot `2` | 2 |
| `(3621, 9507)` | `(3622, 9507)` | `11`, rot `2` | 2 |
| `(3622, 9503)` | `(3623, 9502)` | `10`, rot `3` | 3 |

Cells (from wiki + capture):

| Tier | Barrier HP | Place energy | Strengthen energy | Recharge energy | Heal | XP | Guardian energy |
|---|---|---|---|---|---|---|---|
| Weak | 50 | 17 | - | 2 | 10 | 30 | 6 |
| Medium | 100 | 20 | 7 | 5 | 25 | 100 | 15 |
| Strong | 200 | 24 | 13 | 9 | 50 | 180 | 27 |
| Overcharged | 400 | 30 | 22 | 15 | 100 | 250 | 45 |

- Placing on an empty tile creates a **weak** barrier at half HP (25, from the sketch; verify with
  a headbar capture); the cell tier only changes the award. Strengthening raises one tier; using a
  lower/equal tier heals/recharges.
- In `LOBBY`/`PREP`, an **uncharged** cell may place a weak barrier or assemble a weak guardian
  with no XP/energy. The capture shows 9 pre-built guardians in `LOBBY` before the round starts.
- Repairing a broken tile costs 12 fragments and awards 25/25 energy.
- A destroyed barrier prints `<col=ef1020>A barrier has been destroyed!</col>`.
- Missing: exact incubate/right-most barrier quirk; keep as a verified TODO, not a guess.

### Portals and huge remains

- 12 portal locs at the positions from the capture (same as the reference sketch); animate with
  `seq.statue_runestone01_inactive` / `_active`.
- Level gates: air 1, mind 2, water 5, earth 9, fire 14, body 20, cosmic 27, chaos 35, nature 44,
  law 54, death 65, blood 77. Quest gates: Cosmic = Lost City, Law = Troll Stronghold,
  Death = Mourning's End II, Blood = Sins of the Father.
- `Toggle-talisman` op2 flips the real talisman varbit.
- Entering a closed portal with the matching talisman consumes exactly one and records an altar
  visit; refund the stack if the teleport is rejected.
- Altar exit portals always work once inside, even if the portal has closed.
- Huge-remains portal: first open at +266, 44 ticks, then every 230 ticks; directions east,
  south-east, south, south-west (never north). `gotr_portal_bottom_visible` controls the return
  leaf. Return landings are scattered inside the arena.
- Agility shortcut: 56 Agility, climb between the east shelf and the central arena; huge remains
  portal lands at `(3592, 9503)`.

### Creatures and guardians

- Waves start at tick 201 and repeat every 76. Proportion by round stage; first pass uses the
  capture counts and cache stats, then tune against a fresh capture.
- Creatures target the nearest barrier or the Great Guardian; they retaliate against rift
  guardians that hit them. Barrier death removes the wall NPC/loc and marks the tile broken.
- Rift guardians:
  - assembled from `loc.gotr_guardian_spawn_east/west` with a chisel + one charged cell;
  - cap 10 alive; 2-tick chisel animation;
  - tier from cell; elemental = melee range 1, catalytic = ranged range 2; max hit 2/5;
  - walk to the lane ends `(3623, 9514)` elemental / `(3606, 9514)` catalytic;
  - on death spawn `loc.gotr_fallen_guardian` for 28 ticks, minable for 2-4 essence.
- The Great Guardian is an NPC (`npc.gotr_great_guardian`) at `(3613, 9501)`, `size=5`,
  spawn facing north, stationary. All power drains from creature hits are applied in the service.

### Rewards

- Successful close, `totalEnergy >= 300`:
  - XP = `45 * baseRunecraftingLevel`.
  - roll points per type: `floor(energy/100) + (random(100) < energy%100)`, cap 1000 per type.
  - add to permanent stored points (see below).
  - increment `varp.total_gotr_kills` (collection log count).
  - print the capture messages ("Amount of rifts ...", "Elemental energy attuned ...").
- Reward rift consumes one stored elemental and one stored catalytic point per roll.
  Big-search rolls five. `Search` with zero points prints the empty message.
- 25 abyssal pearls -> one extra roll (UX decision; see open items).
- Loot table from the wiki: rare table (diary 1/20, catalytic talisman 1/200, needle 1/300 if
  not owned, lantern 1/700, dyes 1/400 total), main table 140 slots with pouches/runes/talismans/
  pearls 14-16/intricate pouch/ashes/needle, plus intricate-pouch specials and the 1/4000 pet.
  Quest-gated talismans fall back to air talismans when the quest is incomplete.
- Big-search must be atomic per roll: consume a pair, roll, add loot; if the inventory is full,
  the loot goes to the bank/ground per the server's normal delivery rules (decide explicitly).
- Collection log: use the cache category; set obtained varbits for locket/amulet/book/etc.

### Reward storage

Add three permanent varps (63620-63622; 63610-63617 are already used by Diango varps):

```toml
[gamevals.varp]
gotr_elemental_points = 63620
gotr_catalytic_points = 63621
gotr_total_searches  = 63622
```

Use `varp.total_gotr_kills` for rifts closed instead of a fourth custom varp. Do not repeat the
sketch's attribute migration; this is new content and no legacy data exists.

### Items and shop

- Add `currency.abyssal_pearl` (custom id) and a `dbtable.shop_currency` row.
- Felix (`npc.gotr_reward_trader`) op3 opens a shop titled "Temple Supplies", paying abyssal
  pearls; item prices/stock come from the cache's `dbrow.gotr_shop_data_*` rows where possible.
- Talisman availability follows quest gates (death/blood only after the prerequisite quests).
- Amulet of the Eye, ring of the elements, abyssal lantern/needle and dyes are reward items; basic
  use/teleport/merge behavior should ship in the same milestone, with lantern log benefits as a
  follow-up if they need more work. Abyssal needle -> colossal pouch is already supported by
  `ColossalPouchCraftEvents`; verify it consumes the needle correctly.

### NPC spawns, facing and wander

The existing spawn file uses the correct tiles. Add a `gotr_npcs.toml` override:

| NPC | Tile | Observed wander extent | Set `wanderRange` | Set `respawnDir` / mode |
|---|---|---|---|---|
| `npc.gotr_great_guardian` | `(3613, 9501)` | fixed | 0 | North, `None` |
| `npc.gotr_tamara_parent` | `(3614, 9489)` | `3613-3615 x 9488-9490` | 1 | South-west, `Wander` |
| `npc.gotr_cordelia` | `(3616, 9490)` | `3615-3617 x 9489-9491` | 1 | West, `Wander` |
| `npc.gotr_reward_trader` (Felix) | `(3619, 9475)` | fixed | 0 | West, `None` |
| `npc.dt2_catalytic_guardian` | `(3611, 9472)` | fixed | 0 | East, `None` |

All of these are already spawned by `.data/raw-cache/map/npcs/temple_of_the_eye.toml`; only add
the override, never a second spawn. Facing changes while idle in the capture (Tamara/Cordelia/Felix
turn to players), so the `respawnDir` is the initial facing; it is not expected to stay fixed.

### Music

Add a modern music area row in `or-cache/src/main/kotlin/dev/openrune/impl/Music.kt`:

```kotlin
row("dbrow.music_modern_temple_of_the_eye") {
    column(0, "temple_of_the_eye") // add area.temple_of_the_eye gameval
    columnRSCM(
        1,
        "dbrow.music_temple_of_the_eye",
        "dbrow.music_gotr_prep",
        "dbrow.music_gotr_minigame",
    )
    column(2, false) // GotrMusicScript calls enterArea and forces the lobby track
}
```

Phase transitions call `unlockAndPlay` for `music_gotr_prep` at round start and
`music_gotr_minigame` after the prep phase; the win/lose jingles are
`jingle.gotr_win_jingle` / `jingle.gotr_lose_jingle`.

## Work breakdown and commits

Two workstreams run in parallel: **GOTR** (M0-M6) and **Temple of the Eye** (Q0-Q4). Each item is a
separate commit on `feature/guardians-of-the-rift`; tests run before each commit. Shared changes
(GOTR events, music, currency, NPC overrides) land from the GOTR track first so the quest track can
consume them.

**M0 — data and skeleton**
- `docs/plans/guardians-of-the-rift.md` (this file).
- Create `content/minigames/gotr` + `pack` build files, `gotr_npcs.toml`.
- Add GOTR mining rows to `or-cache/.../skills/Mining.kt`.
- Add abyssal-pearl currency row, `area.temple_of_the_eye`, custom varps.
- Add `dbrow.music_modern_temple_of_eye` in `Music.kt`.
- Add `RunecraftCraftEvent` and publish it from `RunecraftAction` (no behavior change yet).
- Verification: `gradlew :content:minigames:gotr:compileKotlin`, `:or-cache:checkGamevals`.

**M1 — round lifecycle + HUD**
- `GotrGame`, `GotrRules`, `GotrHud`, phase messages, barrier states, membership, login/logout.
- `::gotr status/start/win/fail` debug command for the client.
- Unit tests: target formula, phase timing (201/32/104, 60%, 76/33), points rounding.
- Acceptance: enter the temple with MCP, see native HUD, force a round to start, force win and
  fail, see the exact capture messages and HUD values.

**M2 — gathering and imbuing**
- Mining remains + XP cap + fallen guardians.
- Workbench.
- Altar hook: stones, cells, talismans; inventory rollback tests.
- Barrier placement/strengthening/recharging/repair and guardian assembly.
- Acceptance: mine 10 fragments -> 10 essence -> craft at an altar -> stones + charged cell ->
  feed the Great Guardian -> place/repair a barrier -> create a guardian.

**M3 — defence loop**
- Seven barrier sites, barrier NPCs/headbars, creature waves, target selection, guardian combat,
  60% surge, win/loss transitions, fallen guardian spawns.
- Acceptance: a forced solo round reaches 100% with barriers and guardians; a forced fail drains
  power to 0; all creatures/guardians clear on round end.

**M4 — portals and huge remains**
- 12 portal locs/animations, rotations, level/quest gates, talismans, altar visits, exit portals.
- First two rotations forced to medium-or-better portals per the wiki.
- Huge-remains portal lifecycle and agility shortcut/rubble.
- Acceptance: enter each altar, craft, return; verify portal timer/indices on the HUD; huge portal
  spawns at the captured cadence and returns players to scatter tiles.

**M5 — rewards, shop, music, collection log**
- Reward payout/points, reward rift search/check/big-search, loot table, pet, collection log.
- Felix shop with abyssal pearls.
- Music area + phase tracks + jingles.
- Item destroy/drop behavior, cell/essence cleanup, amulet/ring/needle basics.
- Acceptance: close a round, search 1 and 5 rolls, buy raiments, check collection log/pet path,
  and verify music changes at prep/active/win/lose.

**M6 — parity pass**
- Compare a fresh rsprox capture of our server against the OSRS capture for timings, messages,
  HUD args, NPC counts and item totals.
- Fix all deviations; add regression tests for anything numeric or item-moving.

### Parallel track — Temple of the Eye quest (Q0-Q4)

New package: `content/quest/src/main/kotlin/org/rsmod/content/quest/area/misc/templeoftheeye/`.
Reuse `QuestScript`, `QuestJournalRegistry`, the quest scroll/cutscene helpers, and the GOTR
arena/loc scripts. Quest data already exists in the cache: `dbrow.quest_templeoftheeye`,
`varp.tote_primary`, `varp.tote_secondary`, varbits `tote_*`, items `tote_amulet`,
`tote_cup_of_tea_strong`, `tote_incantation`, and NPCs `tote_*` / `gotr_*`.

**Q0 — quest skeleton, Enter the Abyss, prerequisite audit**
- Register `temple_of_the_eye` with `varp.tote_primary` (and `tote` varbit if the real quest uses
  the 9-bit stage varbit; confirm from cache).
- Quest journal, quest list visibility, rewards (5000 RC XP, 1 QP, medium pouch, access to GOTR).
- Requirements: Rune Mysteries (already implemented), Enter the Abyss, 10 Runecraft.
- Implement **Enter the Abyss** first as its own miniquest, because Temple of the Eye gates on it:
  - `dbrow.miniquest_entertheabyss`, `varp.abyssal_miniquest` and the
    `abyssal_miniquest_*` varbits are already in the cache.
  - Mage of Zamorak in the Wilderness (roaming level 4-7) and in the Varrock chaos temple;
    scrying orb (`obj.scrying_orb_full` / `obj.scrying_orb_empty`), three essence-mine readings
    (Aubury, Sedridor, Cromperty/Brimstail/Distentor), return and completion.
  - Rewards: access to the Abyss, 1000 RC XP, abyssal book, small pouch.
  - This miniquest has no quest point; validate that `QuestRow`/`QuestScript` handle
    `type=miniquest` and that the quest list only shows implemented content.
- Start point: Wizard Persten north of Al Kharid; add her and the post-quest states.
- Add a GOTR barrier quest check (`QuestRequirements.hasCompleted(player, "temple_of_the_eye")`)
  and the appropriate refusal message when `respect-progress` is active.

**Q1 — quest dialogues and puzzles**
- Wizard Persten start, Eye amulet, Abyssal tracing, Mage of Zamorak/Herbert, Tea Seller, strong
  cup of tea, Abyss teleport/one-time use, Dark Mage wash and rune-order puzzle, Abyssal
  incantation, Sedridor, Traiborn, Cordelia/Felix/Tamara puzzle (answer 11), portal cutscene,
  temple discovery dialogue, vision of the Stone of Jas, rift accident, post-quest Sedridor.
- Transcript source: `https://oldschool.runescape.wiki/w/Transcript:Temple_of_the_Eye` and the
  packet capture's `message_game`/`if_*`/dialogue sections.
- Journal states must follow `tote_primary`/`tote_secondary` bits exactly.

**Q2 — temple instance and cutscene**
- Instance/cutscene region(s) from `temple_of_the_eye.txt` (instance coords around 2458, 5737).
- Apprentices, Great Guardian tutorial variant (`npc.tote_great_guardian` / `_noop`), voices,
  portals, Stone of Jas, cutscene camera/timings, music tracks.
- Then hand control to the tutorial GOTR loop.

**Q3 — tutorial minigame**
- The tutorial is a scripted version of the GOTR loop: Felix gives a weak cell, Tamara asks for a
  barrier, Felix gives a chisel and asks for guardians, Tamara asks for fragments/essence, then
  the Great Guardian closes the rift. Varbits `tote_rift_tutorial_*` track the steps.
- Reuse the GOTR arena interactions and HUD where possible; do not fork cell/barrier logic.
- End: cutscene, Great Guardian lore, apprentices stay, return through the portal, Sedridor
  completion, rewards, `tote_owed_pouch` medium pouch if not owned.

**Q4 — quest gate and post-quest**
- Gate GOTR behind `temple_of_the_eye` and Enter the Abyss in `respect-progress` mode.
- Post-quest NPC dialogue, `tote_zmi_postquest_chat`, `tote_received_*` flags, Amulet of the Eye
  teleport unlock, collection log/quest journal entries.
- Live verification with MCP from a fresh character through the whole quest and the tutorial.

## Tests that earn their keep

- Target/power/points maths, remainder rounding, per-type and total caps.
- Cell use matrix (empty/lower/equal/higher/broken/full) with energy/XP/HP results.
- Mining yield ranges and the 250-XP cap.
- Altar hook: guardian essence -> exactly one stone per essence, correct family/poly, one cell
  charged/upgraded, no Raiments stone bonus, talisman roll boundaries, full-inventory rollback.
- Reward search: consumes exactly one pair, big-search five, no negative points, cap 65535.
- Round transitions: 201/32/104, 60% once, win before creature damage, failure does not payout.
- Item conservation: mining/workbench/altar/barrier/guardian/reward flows; before/after totals.

## Open items / decisions

Resolved 2026-11-23:

- Round scheduling: first player entering the lobby starts the countdown.
- Joining: lobby + 201-tick preparation only.
- Reward storage: three custom permanent varps.
- Order: minigame and quest in parallel.
- HUD visibility: arena only; the lobby uses the atmosphere overlay (capture tick 213).
- Music: add the three tracks to the modern area and force phase-specific tracks by phase
  (capture track ids 718 prep, 719 lobby, 720 active).

Resolved after the live/reference audit:

1. **Pearl sacrifice** is an item-on-loc use: 25 abyssal pearls on the Rewards Guardian buy one
   roll, paid from the stack used and searched like a single Search.
2. **Reward delivery on a full inventory** blocks the roll, keeps the points and shows
   "You'll need two free inventory spaces to keep searching the rift." The whole roll is checked
   and added in one transaction, so nothing is dropped or duplicated.

Still open / known deviations:

1. **Solo target.** All captures are on 25+ player worlds. The HUD maxima fit
   `250*min(n,20)+200*max(n-20,0)`, but the solo 250 needs one low-player capture to confirm.
2. **Felix's shop interface.** The native Omnishop row is cache-complete, but its buy buttons did
   not react in the client during testing, so the working classic shop over the same stock and
   pearl prices remains in place. Restore the Omnishop only after verifying the buy path live.
3. **Felix's dye/lantern trades** are wired from the transcript: Talk-to opens the shop or the
   lantern purchase, and a dye used on him swaps or sells for pearls. Atlax's diary Read is not
   wired yet; its 24 captured pages are not ported.
4. **Bank PIN.** The rewards-rift searches are not PIN-guarded because the server has no bank PIN
   system.
5. **Raiments of the Eye.** The 10%-per-piece / 60%-full-set extra-rune bonus is implemented in
   `RaimentsOfTheEye`/`RunecraftAction` for normal, combination and guardian-essence crafts, and
   bonus runes give no XP. The plain, red, blue and green hat, robe top and robe bottoms all count,
   and the boots complete the set. Abyssal red/green/blue dyes recolour the hat, robe top and robe
   bottoms (with the OSRS confirmation, same-colour and boot refusals), and dyed pieces revert
   without returning the dye.
6. **Abyssal lantern evidence gaps.** Lighting, extinguishing, inspecting, the 13 log variants,
   the rune/talisman/energy/pouch effects and the light-source role are implemented. Live-tested:
   yew/magic/white lighting (animation 9364, sound 3226, six logs, variant swap), inspect, inventory
   extinguish, the already-lit/one-lit/no-tinderbox/fewer-than-six refusals, the magic lantern's
   +10% rune bonus with the full Raiments (10 essence -> 170 air runes and the bonus message), the
   Destroy confirmation and the Temple Supplies stock/price (1,500, user-confirmed). Remaining
   evidence gaps:
   - Oak/yew energy follows the wiki article's table (5%/10% chance to double an action's energy,
     caps 1,200 -> 1,260/1,320). The in-game Inspect text says "+5%/+10% energy", and a 2026 wiki
     talk post says the cap claim is false.
   - The low-Firemaking refusal reuses the light-source line "You need a Firemaking level of X to
     light this."; the transcript has no line for the lantern.
   - The 5% fractional rune rounding (for example 56 base runes x 5%) and the bonus-message
     frequency beyond the whole-number case are still unverified; the 10% whole-number case above
     passed. The once-per-craft message text comes from the wiki talk page.
   - The worn equipment menu exposes only Remove/Examine in this client, so the worn
     Extinguish/Inspect handlers are unreachable; the inventory menu is the working path.
   - Extinguishing plays no sound; only the message is on the wiki. The lighting animation
     (`gotr_light_lantern`) and sound (`skill_light_candle`) are captured.
   - Felix's purchase tail after "I'd like to buy one." is `tmissing` on the wiki and absent from
     the captures; the server's lines are unverified. The 1,500-pearl price and 100-pearl sale are
     known.
   - The blue/red/purple/green fewer-than-six lines follow the wiki transcript's wording
     ("You need six blue to light..."), which drops "logs"; the yew and white lines are captured.
   - Pouch degradation protection and the talisman out-of-250 change are implemented but not
     statistically verified.
   - Magic-wardrobe storage and lantern harpooning are not systems this server has.

## Debug commands

`::gotr` drives the minigame from chat. Every command is a cheat command and prints the current
status after changing state.

| Command | Effect |
|---|---|
| `::gotr join` | Teleport into the arena, joining the lobby/current round. |
| `::gotr start` | Join and jump straight to preparation. |
| `::gotr prep` | Start preparation for the current members. |
| `::gotr active` | Skip preparation and open the rift. |
| `::gotr win` | Fill the Great Guardian and run the win sequence. |
| `::gotr fail` | Run the failure sequence. |
| `::gotr status` | Phase, power, members, open pair, portal/huge timers and guardian count. |
| `::gotr power <n>` | Set Great Guardian power (capped at the round target). |
| `::gotr portals <elemental> <catalytic>` | Force a portal pair, e.g. `air mind`; starts the round if needed. |
| `::gotr huge` | Open the huge guardian fragment portal immediately. |
| `::gotr wave [n]` | Spawn `n` (default 8, max 28) abyssal creatures immediately. |
| `::gotr points <elemental> [catalytic]` | Set reward-rift energy (catalytic defaults to elemental). |
| `::gotr pearls [n]` | Add abyssal pearls (default 500). |
| `::gotr essence [n]` | Add guardian essence (default 100). |
| `::gotr cells [n]` | Add `n` of each cell tier (uncharged through overcharged). |
| `::gotr fragments [n]` | Add `n` guardian fragments (default 24). |
| `::gotr stones [n]` | Add `n` of each guardian stone. |
| `::gotr needle` | Add a needle (for the reward-rift abyssal needle). |
| `::gotr hold` | Toggle the power lock so the Guardian cannot be drained during defence tests. |

## Live verification 2026-11-24

Verified in the developer client against this branch:

- Rewards Guardian Check, Search (one reward every 3 ticks), Big-search (five at
  once plus "You can find N more rewards in the rift."), empty-rift messages, full
  inventory blocking with the points kept, and cert talismans named from their base
  item.
- Felix Talk-to, classic shop opening, lantern purchase for 1,500 pearls, dye
  red-to-green swap, dye sale for 50 pearls and lantern sale for 100 pearls.
- Barrier Peek as a mesbox, including "1 adventurer"; win close with the three
  Great Guardian lines, 30-second grace, the portals closing exactly 51 ticks
  after the close and the next lobby at +54.
- Amulet of the Eye teleport to 3615,9460; huge portal entry to 3592,9503 and exit
  through the bottom child portal back to 3608,9500.
- Intricate pouch: the two-free-slot refusal, the Open action, the loot line and
  the item objectbox showing the first reward.
- Drop-destroy: an Uncharged cell and Guardian essence give the spam line and
  sound 2739, leave no ground item, and the essence is taken one at a time.
- Cells: a weak cell on an inactive tile, a medium cell strengthening the weak
  barrier either from the tile or by clicking the barrier visual itself (message,
  sound 5441, `Medium cell tile` + `Medium Barrier`, one medium consumed), a weak
  cell recharging the same barrier (message, sound 5428), and a weak barrier
  destroyed by the 64% surge then repaired with 12 fragments (24→12, tile back to
  inactive).
- Guardian assembly: a weak cell on the elemental essence pile spawned a
  `Weak elemental guardian` that walked to its post; one cell and the pile energy
  were consumed.
- Needle on the Rewards Guardian's rift converted a needle into an
  `Abyssal needle` (26813).
- Water altar: portal entry faded to `2726,4832` with
  "You step through the rift and find yourself at the Water Altar."; the altar's
  exit portal returned to `3615,9491` with "You step through the portal and find
  yourself back in the temple."
- Rubble shortcut: climb animation 1148, rubble sounds 2454/2455, landing at
  `3637,9503`.
- Worn Amulet of the Eye: the equipment-tab Teleport op moved the player from the
  arena to `3615,9460`.
- Felix sell menu with the lantern held: choice2 "Abyssal lantern" / "Nothing."
  (the placeholder-free branch), and the sale paid 100 pearls.
- Failure at 64% with a spawned wave: defeat message, 30-second portal grace,
  rifts closing at +51 and the next lobby.

Bugs found and fixed during this pass: cert-item loot names rendering as "null",
"1 adventurers" grammar, and a skipped Portal-Guardians-close broadcast when a
slow cycle jumped past the exact 51-tick check. The huge-mine exit now spawns the
bottom child loc (which carries the Enter op) and also returns a player who walks
onto its tile or is still inside when the round ends. The intricate pouch Open
action also binds both op1 and op2, since the cache leaves op1 null and the old
op2-only binding did not fire. Strengthening now also binds the cell use to the
placed barrier visuals, not only to the tile, so a click on the barrier itself
strengthens/recharges it.

A separate engine bug surfaced when logging back in inside the arena: the Great
Guardian, the apprentices and a re-sent entrance barrier all rendered 24 tiles
north. The login scene is built around the pre-teleport position, then
`GotrGame.login` teleports the player to the lobby; the server recalculated the
build area from the lobby but treated the login rebuild as already covering it,
so the client kept the old scene base while NPC/private-loc packets used the new
one. `RspCycle.queueRebuildLogin` now records the build area of the scene it just
sent, so the next tick detects the mismatch and sends a normal rebuild. Verified
by relogging inside the arena: guardian back at `3613,9501`, apprentices at their
lobby spawns and only the real entrance barrier at `3615,9483`.

- Raiments of the Eye: the plain hat, robe top and robe bottoms each dyed red with the matching
  dye (two-item confirmation, then "You successfully dye your ..."), a red hat recoloured blue
  (the prompt and success name the old colour), the same dye refused on an already-matching colour
  with "It would be rather wasteful to use the ...", a dye refused on the boots, and a blue hat
  reverted to plain ("Your Hat of the eye (blue) has been reverted.", dye not returned). The
  reverted item stayed in its slot.
- Red set bonus: a red hat, robe top and robe bottoms with the boots at the air altar made 160
  air runes from 10 rune essence (100 base at 99 Runecrafting plus 60 from the full set) and
  75,000 Runecrafting XP, so the red variants count towards the set and the bonus runes gave no XP.
- Abyssal lantern: yew and magic logs each lit the lantern with six logs, animation 9364, sound
  3226 and the matching success line; white logs used the `trail_logs_white` item and produced the
  white variant. Inspect showed the yew 10% energy and white 10% talisman texts, the inventory
  Extinguish returned the unlit lantern, and the already-lit/one-lit/no-tinderbox/fewer-than-six
  refusals all matched the transcript. The Destroy confirmation showed the generic header, the
  lantern model and the wiki's "find another in the Rewards Rift" text.
- Magic lantern + full red Raiments at the air altar: 10 rune essence made 170 air runes (100 base +
  60 Raiments + 10 lantern) and the game message "Your lantern gets you a bonus rune.", confirming
  base-only additive stacking. The Temple Supplies stock includes the lantern at 1,500 pearls
  (price user-confirmed).

## Verification checklist for the live client

- `gradlew :or-cache:freshCache` (or `exportBaseGamevals` if the full cache already exists).
- `gradlew :or-cache:dumpLocs -Plocs=gotr_portal_air,gotr_reward_rift,gotr_barrier,gotr_cell_tile_inactive,gotr_workbench`
  to confirm every static placement before writing constants.
- `gradlew :or-cache:dumpSeqs -Pseqs=gotr_chisel_essence,gotr_chisel_guardian,statue_runestone01_active,statue_runestone01_inactive`
  to confirm animation lengths.
- MCP: `screenshot {interfaceId: 746}`, `dump_interface {interfaceId: 746}`,
  `get_var_history {sinceMs: 5000}`, `get_script_history {sinceMs: 3000}`,
  `interact_object {nameFilter: "guardian remains", option: "Mine"}`,
  `wait_for {condition: "chat_message", textContains: "guardian fragments"}`.
- Capture a fresh login -> lobby -> prep -> first portal -> 60% -> win -> rewards with rsprox and
  compare the message/tick table above.
