# Enchantment Catalog (enchants.yml v25)

**140 enchants**: 40 new enchants with 16 different mechanics, plus every one of the 100 pre-overhaul enchants
back as a **classic** enchant (same id, name, tier and mechanic, rebalanced numbers). Every tool has a different
identity; no tool is another tool with the currency renamed.

| Tool | Identity | Main reward | What makes it different |
|---|---|---|---|
| Pickaxe | **Destruction & jackpots** | Tokens (+ Shards) | three different destruction shapes, a jackpot, an ultimate that amplifies everything |
| Hoe | **Growth, cycles & charge** | XP (+ Tokens) | an always-on XP boost, action-counted boosts, a deterministic charge meter, temporary-effect amplifier |
| Rod | **Catches, luck & rarity** | Pearls | lure speed, luck (rarer fish = bigger Pearl multis), multi-catch and cascading nets |

## Mechanics (engine kinds)

| Kind | Family | How it works (code: `RewardEngine`) | Bounded by |
|---|---|---|---|
| BOOST | Reliable | always on, +value% per level of one reward | linear, milestones |
| PROC_BONUS | Reliable | frequent small proc: + power x your per-action reward | 12-20% cap |
| EXPLOSION | Destruction | proc: a **sphere** of `radius`; every block inside pays (r1 7, r2 33, r3 123 blocks). Milestones add radius and a second detonation | radius cap 10; visual blast radius ≤ 4 |
| LAYER | Destruction | proc: a whole **layer / row / field** worth `power` blocks | flat number |
| CHAIN | Destruction | proc: a **cascade**: each link pays `power` blocks and continues with `spread` chance | hard link cap (`links`, ≤ 64) |
| JACKPOT | Jackpot | very rare: pays `power` x the whole action. **Bad-luck protection**: every miss raises the chance (`pity`), up to `pity-max` x. Personal title, server announcement above `feedback.jackpot-broadcast-min-power` | pity-max; never echoed |
| OVERCHARGE | Temporary | proc: x`power` on every reward of the tool for `duration` s (or the next `actions` actions). A new proc **refreshes**, it never stacks | one effect per enchant |
| CHARGE | Temporary / Ultimate | a **meter** fills by `charge x level` per *active* action; when full: rewards x`power` and proc chance x`proc-boost` for `duration` s | AFK pads never charge it; proc boosts capped (below) |
| ECHO | Synergy | when another enchant procs, `chance` to **repeat the biggest proc** of that action once (+1 at milestone) | never echoes itself, a jackpot or an echo |
| AMPLIFY | Synergy | always on: +value% per level to one family: `DESTRUCTION` blocks, `TEMPORARY` effect strength, or `JACKPOT` payouts | linear |
| DISCOVERY | Utility / cross-system | proc: finds **another activity's currency**, worth `power` x what that activity pays you per action (Pearls while mining, Shards while farming, Tokens while fishing) | chance cap |
| LUCK | Rod | +value% fishing luck (Rare+ fish x(1+luck), Uncommon x(1+luck/2)) | — |
| MULTI_CATCH | Rod | proc: + `power` extra fish | — |
| LURE | Rod | -value% wait per level | `fishing.max-lure-percent` |
| MOMENTUM | Momentum | builds over `power` minutes of **active** use to x(1 + value x level) on the main reward; resets after 5 idle minutes | AFK pads don't build it |
| KEY_FINDER | Utility | finds crate keys; better keys **unlock with levels** (`keys:`) and are rolled rarer (weights 8/4/2/1) | tiny chance |

**Proc-chance boosts** (perks, Prestige Shop, AFK upgrades, Dragon Fury, CHARGE events) multiply every proc chance,
but never past `proc-boost-cap` (2.0) x the enchant's own max chance, and never past 100%. This replaces the old
global 2.5% cap: reliable enchants can be frequent, jackpots stay rare.

**Milestones** change how an enchant works at a level: `POWER` (x), `RADIUS`, `LINKS`, `SPREAD`, `DURATION`, `CAP`,
`REPEAT` (second detonation / double jackpot / twin echo), `CHARGE_RATE`, `PITY`. They are listed in the enchant's
tooltip (✔ reached / ✦ upcoming) and announced in chat when reached.

**Enchant prestige** (+25% power per star, 5 stars, price 4^N x the full level cost) now works on every paying or
multiplying enchant (not on Credit finders, Key Finders, Lure, Luck, Momentum or Echo).

## Why each enchant exists (decision space)

* **Token Greed / Pearl Greed / Token Seedling** — the reliable early sink. Cheap, frequent, small. Great ROI for the
  first hours, falls behind destruction once milestones open.
* **Explosive vs Shockwave vs Chain Reaction** — three destruction shapes with different curves: Explosive grows in
  *steps* (radius milestones 50/150, a second detonation at 300), Shockwave is a rarer flat layer, Chain Reaction is
  high-variance (a 6-12 link cascade is a memorable moment). Demolition Expert (+300%) makes a destruction build a
  real strategy, not just a sum.
* **Jackpot / Golden Harvest / Pirate's Booty** — rare, huge, announced. Bad-luck protection keeps the long-run
  value predictable without removing the spike. Echo deliberately cannot repeat them.
* **Overcharge / Fertilizer / Feeding Frenzy** — timed (pickaxe, rod) vs action-counted (hoe). They multiply every
  other source (including procs during the effect), so a temporary-boost build stacks multiplicatively with a
  destruction or jackpot build.
* **Blood Moon / Abyssal Surge / Harvest Festival / Leviathan's Call** — charge meters reward *active* play
  deterministically (no luck) and give the ultimates a visible build-up (the menu shows the meter).
* **Echo / Siren Song** — synergy: worthless alone, strong with many procs.
* **Bountiful** — synergy for the hoe's temporary family (+200% effect strength at max).
* **Treasure Hunter / Seed Pouch / Sunken Chest** — the cross-system links: mining feeds pets (Pearls), farming feeds
  armor (Shards), fishing feeds enchants (Tokens). Their value is priced in the *target* activity's units, so they
  get better as you invest in the other activity.
* **Prospector** — the pickaxe's Shard source (armor).
* **Rare Bait** — the rod's identity: luck changes *which* fish you catch, worth up to ~x2 Pearls.

No single enchant is optimal at every stage: the simulator's ROI-driven players buy Greed and Explosive first and add
each new tier as it unlocks; by the end of the season the median competitive player has bought 35 of the 40 enchants
(it skips the three Credit enchants, the rod Key Finder and Sunken Chest, and the regular player skips the ultimates
it never unlocks) — see the enchant table in `docs/ECONOMY_SIMULATION.md`. A weakness found there: by day 14 most
enchants are maxed with 5 prestige stars, so enchant prestige (4^N x the level cost) is a weak late-season sink.

## Every enchant

### Pickaxe

| Tier | Enchant | Kind | Unlock | Max | Cost to max | Chance at max | At max (no milestones / with) | Expected per action at max* |
|---:|---|---|---:|---:|---:|---:|---|---|
| 1 | **Token Greed** `token_greed` | PROC_BONUS | P0 | 300 | 580.37K | 15% | +3 / +9 tokens units | +1.35 units |
| 1 | **Explosive** `explosive` | EXPLOSION | P0 | 300 | 2.01M | 3% | radius 1 (7 blocks) / radius 3 (123) x2 | +7.38 units |
| 1 | **Prospector** `wisdom_sprout` | PROC_BONUS | P0 | 400 | 4.88M | 8% | +6 / +24 shards units | +1.92 units |
| 1 | **Momentum** `momentum_pickaxe` | MOMENTUM | P0 | 10 | 4.42M | - | x3.5 after 30 min of active use | active only |
| 1 | **Key Finder** `pickaxe_common_keys` | KEY_FINDER | P0 | 500 | 28.75M | 0.25% | 1 key, better keys unlock at levels | 90 keys / active hour |
| 2 | **Jackpot** `jackpot` | JACKPOT | P150 | 250 | 280.54M | 0.05% | x2.25K the action (pays twice), ~1 in 667 | +6.75 units |
| 2 | **Credit Finder** `credit_finder` | PROC_BONUS | P300 | 500 | 718.86M | 0.01% | +1 / +1 credits units | 0.00055 Credits |
| 2 | **Shockwave** `shockwave` | LAYER | P400 | 200 | 154.45M | 0.8% | 250 / 750 blocks | +6 units |
| 2 | **Overcharge** `overcharge` | OVERCHARGE | P800 | 200 | 308.91M | 0.4% | x3.5 for 25s | up 63% → x2.58 average |
| 3 | **Chain Reaction** `chain_reaction` | CHAIN | P5K | 200 | 11.09T | 1% | 200 blocks x 2.84 links avg (max 12, 65% continue) | +5.68 units |
| 3 | **Echo** `echo` | ECHO | P10K | 200 | 61.39T | 20% | 20% to repeat the biggest proc x2 | x1.4 on proc payouts |
| 3 | **Treasure Hunter** `treasure_hunter` | DISCOVERY | P20K | 200 | 25.74T | 2% | 240 x your pearls per action | +4.8 pearls units |
| 4 | **Demolition Expert** `demolition` | AMPLIFY | P80K | 300 | 1.9Qi | - | +675% destruction | x7.75 on that family |
| 5 | **Abyssal Surge** `abyssal_surge` | CHARGE | P400K | 100 | 261Sx | - | x10 rewards, procs x2 for 30s every 1K active actions | up 23% (active) → x3.08 average |

### Hoe

| Tier | Enchant | Kind | Unlock | Max | Cost to max | Chance at max | At max (no milestones / with) | Expected per action at max* |
|---:|---|---|---:|---:|---:|---:|---|---|
| 1 | **Green Thumb** `green_thumb` | BOOST | P0 | 400 | 1.95M | - | +375% xp | x4.75 |
| 1 | **Token Seedling** `token_seedling` | PROC_BONUS | P0 | 240 | 412.79K | 12% | +4 / +4 tokens units | +0.48 units |
| 1 | **Sweep** `sweep` | LAYER | P0 | 200 | 497.15K | 4% | 12 / 24 blocks | +0.96 units |
| 1 | **Momentum** `momentum_hoe` | MOMENTUM | P0 | 10 | 4.42M | - | x4 after 30 min of active use | active only |
| 1 | **Key Finder** `hoe_common_keys` | KEY_FINDER | P0 | 500 | 28.75M | 0.25% | 1 key, better keys unlock at levels | 90 keys / active hour |
| 2 | **Fertilizer** `fertilizer` | OVERCHARGE | P150 | 200 | 102.97M | 0.6% | x3 for 120 actions | up 51% → x2.03 average |
| 2 | **Credit Seed** `credit_seed` | PROC_BONUS | P300 | 500 | 718.86M | 0.01% | +1 / +1 credits units | 0.00055 Credits |
| 2 | **Blood Moon** `harvest_moon` | CHARGE | P600 | 100 | 99.01M | - | x4.5 rewards, procs x1.5 for 30s every 334 active actions | up 47% (active) → x2.66 average |
| 3 | **Golden Harvest** `golden_harvest` | JACKPOT | P5K | 250 | 14.03T | 0.05% | x1.8K the action (pays twice), ~1 in 1K | +3.6 units |
| 3 | **Bountiful** `bountiful` | AMPLIFY | P12K | 200 | 12.87T | - | +200% temporary | x3 on that family |
| 3 | **Seed Pouch** `seed_pouch` | DISCOVERY | P20K | 200 | 20.59T | 2% | 15 x your shards per action | +0.3 shards units |
| 4 | **Combine Harvester** `combine_harvester` | LAYER | P100K | 200 | 257.42Qa | 0.4% | 600 / 1.8K blocks | +7.2 units |
| 5 | **Harvest Festival** `demeters_gift` | CHARGE | P450K | 100 | 261Sx | - | x8 rewards, procs x3 for 35s every 1.2K active actions | up 23% (active) → x2.58 average |

### Rod

| Tier | Enchant | Kind | Unlock | Max | Cost to max | Chance at max | At max (no milestones / with) | Expected per action at max* |
|---:|---|---|---:|---:|---:|---:|---|---|
| 1 | **Lure** `lure` | LURE | P0 | 40 | 533.73K | - | -60% wait | x2.5 catches |
| 1 | **Pearl Greed** `ruby_greed` | PROC_BONUS | P0 | 300 | 580.37K | 15% | +3 / +3 pearls units | +0.45 units |
| 1 | **Double Hook** `double_hook` | MULTI_CATCH | P0 | 200 | 372.86K | 10% | +2 / +4 fish | +0.4 fish |
| 1 | **Momentum** `momentum_rod` | MOMENTUM | P0 | 10 | 4.42M | - | x3.5 after 30 min of active use | active only |
| 1 | **Key Finder** `rod_common_keys` | KEY_FINDER | P0 | 500 | 28.75M | 0.25% | 1 key, better keys unlock at levels | 90 keys / active hour |
| 2 | **Rare Bait** `lucky_catch` | LUCK | P150 | 200 | 102.97M | - | +300% luck | x1.5 Pearls |
| 2 | **Credit Pearl** `credit_pearl` | PROC_BONUS | P300 | 500 | 718.86M | 0.01% | +1 / +1 credits units | 0.00055 Credits |
| 2 | **Feeding Frenzy** `feeding_frenzy` | OVERCHARGE | P600 | 200 | 205.94M | 2% | x3.5 for 45s | up 78% → x2.95 average |
| 3 | **Net Cast** `net_cast` | CHAIN | P5K | 200 | 5.15T | 2% | 5 blocks x 2.85 links avg (max 16, 65% continue) | +0.285 units |
| 3 | **Sunken Chest** `sunken_chest` | DISCOVERY | P15K | 200 | 15.45T | 2% | 40 x your tokens per action | +0.8 tokens units |
| 4 | **Pirate's Booty** `pirates_booty` | JACKPOT | P90K | 250 | 701.34Qa | 0.1% | x1.6K the action, ~1 in 333 | +4.8 units |
| 4 | **Siren Song** `siren_song` | ECHO | P150K | 150 | 555.02Qa | 15% | 15% to repeat the biggest proc | x1.15 on proc payouts |
| 5 | **Leviathan's Call** `leviathans_call` | CHARGE | P500K | 100 | 261Sx | - | x10 rewards, procs x2 for 45s every 30 active actions | up 71% (active) → x7.43 average |



*Expected value per action at max level, before proc-chance boosts and enchant prestige; "units" are blocks /
crops / fish of your selected tier, so they scale with every other multiplier. Generated by Catalog.java.

## Classic enchants (restored in v25)

All 100 pre-overhaul enchants that have no new definition are back: the Token / XP / Pearl / Shard procs, the old
Blast / Detonate / Tremor / Scythe / Reaper style explosions and layers, the per-tier Key Finders, the extra Credit
enchants, the Overloads and the old Lures. They keep their id, name, tier, mechanic, max level, chance and per-level
price step, so players keep the levels they own. What changed (all generated by `sim/src/com/abyssalgens/sim/Classic.java`,
`gradlew simulate --args="classic"`):

| | Before | Classic now |
|---|---|---|
| Prestige gate | P0 → P10,000 | moved onto the new ladder next to the same ore (P0 → P800,000) |
| Level 1 price | old Token scale | 0.3 x the Token cost of one prestige at the gate (old +inc per level kept) |
| Power | each family summed to thousands of units (pickaxe Token procs: 8,537) | each family scaled to ~30 units per action at max (Shard procs 4, hoe Token procs 6, explosions / layers 15, multi-catch 6); the internal ladder is unchanged |
| Overload | rolled every other proc again | same, but never itself, a jackpot or a timed effect |

They show in the generated tables above (the ones priced with an arithmetic `+inc` step and a 2.5% cap). The 33 old
ids that now have a new definition (Token Greed, Explosive, Jackpot, Shockwave, Green Thumb, Lure …) use the new
definition and are refunded once at the price the player paid — see `docs/MIGRATION.md`.
