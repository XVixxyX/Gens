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
each new tier as it unlocks; by the end of the season the median competitive player has bought 127 of the 140 enchants
(classic and new; regular 124) and has 5 prestige stars on 64 of them — see the enchant table in
`sim/results/new/summary.md`. A weakness found there: by day 14 many enchants are maxed with 5 prestige stars, so
enchant prestige (4^N x the level cost) is a weak late-season sink.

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
| 1 | **Token Magnet** `coin_greed` | PROC_BONUS | P0 | 1000 | 6.14M | 2.5% | +3.73 / +3.73 tokens units | +0.0933 units |
| 1 | **Token Sense** `experienced` | PROC_BONUS | P0 | 1000 | 6.14M | 2.5% | +4.49 / +4.49 tokens units | +0.112 units |
| 1 | **Token Finder** `token_finder` | PROC_BONUS | P0 | 2000 | 23.47M | 2.5% | +5.38 / +5.38 tokens units | +0.135 units |
| 2 | **Token Wisdom** `wisdom` | PROC_BONUS | P10 | 2000 | 428.2M | 2.5% | +7.75 / +7.75 tokens units | +0.194 units |
| 2 | **Gem Vein** `ruby_vein` | PROC_BONUS | P15 | 2000 | 1.11B | 2.5% | +9.33 / +9.33 tokens units | +0.233 units |
| 2 | **Token Vein** `token_vein` | PROC_BONUS | P33 | 2000 | 11.33B | 2.5% | +11.2 / +11.2 tokens units | +0.28 units |
| 2 | **Blast** `blast` | EXPLOSION | P47 | 500 | 2.72B | 2.5% | radius 0 (1 blocks) / radius 0 (1) x1 | +0.0908 units |
| 2 | **Token Hoarder** `token_hoarder` | PROC_BONUS | P99 | 1000 | 164.85B | 2.5% | +13.4 / +13.4 tokens units | +0.335 units |
| 2 | **Crystal Roots** `ruby_root` | PROC_BONUS | P99 | 2000 | 629.7B | 2.5% | +19.7 / +19.7 shards units | +0.493 units |
| 3 | **Lucky Strike** `lucky_strike` | PROC_BONUS | P210 | 500 | 682.86B | 2.5% | +19.3 / +19.3 tokens units | +0.483 units |
| 3 | **Merchant's Eye** `merchants_eye` | PROC_BONUS | P310 | 1000 | 10.67T | 2.5% | +23.2 / +23.2 tokens units | +0.58 units |
| 3 | **Detonate** `detonate` | EXPLOSION | P430 | 500 | 9.43T | 2.5% | radius 0 (1 blocks) / radius 0 (1) x1 | +0.333 units |
| 3 | **Token Scholar** `scholar` | PROC_BONUS | P630 | 1000 | 138.47T | 2.5% | +27.9 / +27.9 tokens units | +0.698 units |
| 3 | **Token Geyser** `token_geyser` | PROC_BONUS | P940 | 2000 | 2.28Qa | 2.5% | +33.4 / +33.4 tokens units | +0.835 units |
| 3 | **Tremor** `tremor` | LAYER | P1.4K | 250 | 184.1T | 2.5% | 59.5 / 59.5 blocks | +1.49 units |
| 3 | **Token Enlightenment** `enlightenment` | PROC_BONUS | P2.1K | 2000 | 34.63Qa | 2.5% | +40.2 / +40.2 tokens units | +1.01 units |
| 3 | **Abyssal Greed** `abyssal_greed` | PROC_BONUS | P2.9K | 1000 | 26.93Qa | 2.5% | +48.1 / +48.1 tokens units | +1.2 units |
| 3 | **Shard Harvest** `gold_rush` | PROC_BONUS | P2.1K | 2000 | 34.63Qa | 2.5% | +29.5 / +29.5 shards units | +0.738 units |
| 4 | **Gem Sense** `gem_sense` | PROC_BONUS | P4.2K | 2000 | 353.05Qa | 2.5% | +57.8 / +57.8 tokens units | +1.45 units |
| 4 | **Mega Jackpot** `mega_jackpot` | PROC_BONUS | P6K | 500 | 82.36Qa | 2.5% | +69.3 / +69.3 tokens units | +1.73 units |
| 4 | **Sunken Treasure** `sunken_treasure` | PROC_BONUS | P8.9K | 2000 | 4.28Qi | 2.5% | +83.3 / +83.3 tokens units | +2.08 units |
| 4 | **Overload** `overload` | OVERLOAD | P14K | 100 | 187.3Qa | 2.5% |  |  |
| 4 | **Depth Charge** `depth_charge` | EXPLOSION | P19K | 500 | 5.15Qi | 2.5% | radius 0 (1 blocks) / radius 0 (1) x1 | +2.48 units |
| 4 | **Sunken Merchant** `sunken_merchant` | PROC_BONUS | P25K | 1000 | 53.63Qi | 2.5% | +99.8 / +99.8 tokens units | +2.5 units |
| 4 | **Token Tsunami** `token_tsunami` | PROC_BONUS | P41K | 2000 | 1.48Sx | 2.5% | +120 / +120 tokens units | +3 units |
| 4 | **Deep Token Scholar** `deep_scholar` | PROC_BONUS | P56K | 1000 | 1.4Sx | 2.5% | +144 / +144 tokens units | +3.6 units |
| 4 | **Prism Bloom** `sage` | PROC_BONUS | P4.2K | 2000 | 353.05Qa | 2.5% | +44.3 / +44.3 shards units | +1.11 units |
| 5 | **Credit Surge** `credit_surge` | PROC_BONUS | P89K | 500 | 2.55Sx | 0.01% | +1 / +1 credits units | 0.00055 Credits |
| 5 | **Seismic Collapse** `seismic_collapse` | LAYER | P120K | 250 | 2.62Sx | 2.5% | 541 / 541 blocks | +13.5 units |
| 5 | **Leviathan's Greed** `leviathans_greed` | PROC_BONUS | P190K | 1000 | 237.38Sx | 2.5% | +172 / +172 tokens units | +4.3 units |
| 5 | **Riptide Overload** `riptide_overload` | OVERLOAD | P270K | 100 | 33.81Sx | 2.5% |  |  |
| 5 | **Poseidon's Fortune** `poseidons_fortune` | PROC_BONUS | P390K | 500 | 1.43Sp | 2.5% | +207 / +207 tokens units | +5.18 units |
| 5 | **Kraken's Wrath** `krakens_wrath` | EXPLOSION | P800K | 500 | 32.05Sp | 2.5% | radius 0 (1 blocks) / radius 0 (1) x1 | +12.1 units |
| 5 | **Shard Storm** `ancient_knowledge` | PROC_BONUS | P120K | 2000 | 125.94Sx | 2.5% | +66.5 / +66.5 shards units | +1.66 units |
| 2 | **Rare Key Finder** `pickaxe_rare_keys` | KEY_FINDER | P12 | 500 | 103.08M | 0.25% | 1 key, better keys unlock at levels | 90 keys / active hour |
| 3 | **Epic Key Finder** `pickaxe_epic_keys` | KEY_FINDER | P210 | 500 | 1.54T | 0.125% | 1 key, better keys unlock at levels | 45 keys / active hour |
| 4 | **Legendary Key Finder** `pickaxe_legendary_keys` | KEY_FINDER | P4.2K | 500 | 56.66Qa | 0.0625% | 1 key, better keys unlock at levels | 22.5 keys / active hour |
| 5 | **Abyssal Key Finder** `pickaxe_abyssal_keys` | KEY_FINDER | P89K | 500 | 5.73Sx | 0.03% | 1 key, better keys unlock at levels | 10.8 keys / active hour |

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
| 1 | **Harvest Wisdom** `token_harvest` | PROC_BONUS | P0 | 1000 | 6.14M | 2.5% | +1.82 / +1.82 xp units | +0.0455 units |
| 1 | **Growth Spurt** `market_value` | PROC_BONUS | P0 | 1000 | 6.14M | 2.5% | +2.28 / +2.28 xp units | +0.057 units |
| 1 | **Wisdom Seed** `token_seed` | PROC_BONUS | P0 | 2000 | 23.47M | 2.5% | +2.89 / +2.89 xp units | +0.0723 units |
| 1 | **Lucky Harvest** `lucky_harvest` | PROC_BONUS | P0 | 500 | 1.67M | 2.5% | +4.56 / +4.56 xp units | +0.114 units |
| 2 | **Knowledge Crop** `coin_crop` | PROC_BONUS | P10 | 2000 | 428.2M | 2.5% | +5.63 / +5.63 xp units | +0.141 units |
| 2 | **Scythe** `scythe` | EXPLOSION | P33 | 500 | 808.65M | 2.5% | radius 0 (1 blocks) / radius 0 (1) x1 | +0.13 units |
| 2 | **Plow** `plow` | LAYER | P47 | 250 | 792.23M | 2.5% | 88.9 / 88.9 blocks | +2.22 units |
| 2 | **Token Roots** `token_roots` | PROC_BONUS | P99 | 2000 | 629.7B | 2.5% | +12.7 / +12.7 tokens units | +0.318 units |
| 2 | **Enlightened Harvest** `enlightened_harvest` | PROC_BONUS | P150 | 2000 | 2.78T | 2.5% | +13.7 / +13.7 xp units | +0.343 units |
| 3 | **Farmer's Insight** `farmers_market` | PROC_BONUS | P310 | 1000 | 10.67T | 2.5% | +21.3 / +21.3 xp units | +0.533 units |
| 3 | **Sage Crop** `token_crop` | PROC_BONUS | P430 | 1000 | 34.62T | 2.5% | +26.6 / +26.6 xp units | +0.665 units |
| 3 | **Reaper** `reaper` | EXPLOSION | P630 | 500 | 37.74T | 2.5% | radius 0 (1 blocks) / radius 0 (1) x1 | +0.615 units |
| 3 | **Scholar Sprout** `token_sprout` | PROC_BONUS | P940 | 2000 | 2.28Qa | 2.5% | +41.8 / +41.8 xp units | +1.05 units |
| 3 | **Tractor** `tractor` | LAYER | P1.4K | 250 | 184.1T | 2.5% | 511 / 511 blocks | +12.8 units |
| 3 | **Token Orchard** `token_orchard` | PROC_BONUS | P2.1K | 2000 | 34.63Qa | 2.5% | +37.8 / +37.8 tokens units | +0.945 units |
| 4 | **Token Blossom** `token_blossom` | PROC_BONUS | P4.2K | 2000 | 353.05Qa | 2.5% | +54.4 / +54.4 tokens units | +1.36 units |
| 4 | **Ripe Wisdom** `cash_crop` | PROC_BONUS | P8.9K | 1000 | 1.12Qi | 2.5% | +106 / +106 xp units | +2.65 units |
| 4 | **Overgrowth** `overgrowth` | OVERLOAD | P14K | 100 | 187.3Qa | 2.5% |  |  |
| 4 | **Crimson Bloom** `crimson_bloom` | PROC_BONUS | P19K | 2000 | 72.21Qi | 2.5% | +129 / +129 xp units | +3.23 units |
| 4 | **Whirlwind** `whirlwind` | EXPLOSION | P25K | 500 | 14.62Qi | 2.5% | radius 0 (1 blocks) / radius 0 (1) x1 | +2.93 units |
| 4 | **Wisdom Bloom** `token_bloom` | PROC_BONUS | P41K | 2000 | 1.48Sx | 2.5% | +198 / +198 xp units | +4.95 units |
| 4 | **Golden Field** `golden_field` | PROC_BONUS | P56K | 1000 | 1.4Sx | 2.5% | +251 / +251 xp units | +6.28 units |
| 5 | **Credit Grove** `credit_grove` | PROC_BONUS | P89K | 500 | 2.55Sx | 0.01% | +1 / +1 credits units | 0.00055 Credits |
| 5 | **Token Rain** `token_rain` | PROC_BONUS | P120K | 2000 | 125.94Sx | 2.5% | +135 / +135 tokens units | +3.38 units |
| 5 | **Gaia's Blessing** `gaias_blessing` | PROC_BONUS | P270K | 1000 | 1.07Sp | 2.5% | +395 / +395 xp units | +9.88 units |
| 5 | **Wild Growth** `wild_growth` | OVERLOAD | P390K | 100 | 165.41Sx | 2.5% |  |  |
| 5 | **Monsoon** `monsoon` | EXPLOSION | P800K | 500 | 32.05Sp | 2.5% | radius 0 (1 blocks) / radius 0 (1) x1 | +11.3 units |
| 2 | **Rare Key Finder** `hoe_rare_keys` | KEY_FINDER | P12 | 500 | 103.08M | 0.25% | 1 key, better keys unlock at levels | 90 keys / active hour |
| 3 | **Epic Key Finder** `hoe_epic_keys` | KEY_FINDER | P210 | 500 | 1.54T | 0.125% | 1 key, better keys unlock at levels | 45 keys / active hour |
| 4 | **Legendary Key Finder** `hoe_legendary_keys` | KEY_FINDER | P4.2K | 500 | 56.66Qa | 0.0625% | 1 key, better keys unlock at levels | 22.5 keys / active hour |
| 5 | **Abyssal Key Finder** `hoe_abyssal_keys` | KEY_FINDER | P89K | 500 | 5.73Sx | 0.03% | 1 key, better keys unlock at levels | 10.8 keys / active hour |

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
| 1 | **Chum** `chum` | LURE | P0 | 20 | 32.42K | - | -10% wait | x1.11 catches |
| 1 | **Pearl Lure** `token_lure` | PROC_BONUS | P0 | 1000 | 6.14M | 2.5% | +0.966 / +0.966 pearls units | +0.0242 units |
| 1 | **Fishmonger** `fishmonger` | PROC_BONUS | P0 | 1000 | 6.14M | 2.5% | +1.21 / +1.21 pearls units | +0.0303 units |
| 1 | **Pearl Finder** `ruby_finder` | PROC_BONUS | P0 | 2000 | 23.47M | 2.5% | +1.53 / +1.53 pearls units | +0.0383 units |
| 2 | **Angler's Wisdom** `anglers_wisdom` | PROC_BONUS | P15 | 1000 | 290.14M | 2.5% | +2.98 / +2.98 pearls units | +0.0745 units |
| 2 | **Pearl Catch** `token_catch` | PROC_BONUS | P22 | 2000 | 3.19B | 2.5% | +3.74 / +3.74 pearls units | +0.0935 units |
| 2 | **Wisdom Pearl** `wisdom_pearl` | PROC_BONUS | P47 | 2000 | 38.12B | 2.5% | +6.04 / +6.04 pearls units | +0.151 units |
| 2 | **Quick Bite** `quick_bite` | LURE | P99 | 50 | 2.59B | - | -25% wait | x1.33 catches |
| 2 | **Violet Tide** `crimson_tide` | PROC_BONUS | P150 | 1000 | 728.64B | 2.5% | +7.24 / +7.24 pearls units | +0.181 units |
| 3 | **Golden Catch** `golden_catch` | PROC_BONUS | P210 | 500 | 682.86B | 2.5% | +9.26 / +9.26 pearls units | +0.232 units |
| 3 | **Pearl Geyser** `ruby_geyser` | PROC_BONUS | P430 | 2000 | 132.24T | 2.5% | +14.1 / +14.1 pearls units | +0.353 units |
| 3 | **Market Fresh** `market_fresh` | PROC_BONUS | P630 | 1000 | 138.47T | 2.5% | +17.7 / +17.7 pearls units | +0.443 units |
| 3 | **Pearl Current** `token_current` | PROC_BONUS | P940 | 1000 | 595.66T | 2.5% | +22.1 / +22.1 pearls units | +0.553 units |
| 3 | **Deep Knowledge** `deep_knowledge` | PROC_BONUS | P1.4K | 1000 | 2.32Qa | 2.5% | +27.8 / +27.8 pearls units | +0.695 units |
| 3 | **Pearl Whirlpool** `token_whirlpool` | PROC_BONUS | P2.9K | 2000 | 102.85Qa | 2.5% | +35 / +35 pearls units | +0.875 units |
| 4 | **Pearl Reef** `ruby_reef` | PROC_BONUS | P4.2K | 1000 | 92.43Qa | 2.5% | +44.3 / +44.3 pearls units | +1.11 units |
| 4 | **Legendary Catch** `legendary_catch` | PROC_BONUS | P8.9K | 500 | 305.49Qa | 2.5% | +68.4 / +68.4 pearls units | +1.71 units |
| 4 | **Trawler** `trawler` | MULTI_CATCH | P14K | 500 | 1.61Qi | 2.5% | +58.6 / +58.6 fish | +1.47 fish |
| 4 | **Pearl Tsunami** `ruby_tsunami` | PROC_BONUS | P25K | 2000 | 204.86Qi | 2.5% | +105 / +105 pearls units | +2.63 units |
| 4 | **Sage of the Sea** `sage_of_the_sea` | PROC_BONUS | P41K | 2000 | 1.48Sx | 2.5% | +133 / +133 pearls units | +3.33 units |
| 4 | **Credit Trench** `credit_trench` | PROC_BONUS | P56K | 500 | 380.36Qi | 0.01% | +1 / +1 credits units | 0.00055 Credits |
| 5 | **Abyssal Call** `abyssal_call` | LURE | P89K | 50 | 146.8Qi | - | -25% wait | x1.33 catches |
| 5 | **Leviathan's Hoard** `leviathans_hoard` | PROC_BONUS | P120K | 1000 | 32.97Sx | 2.5% | +165 / +165 pearls units | +4.13 units |
| 5 | **Riptide** `riptide` | OVERLOAD | P190K | 100 | 7.51Sx | 2.5% |  |  |
| 5 | **Poseidon's Blessing** `poseidons_blessing` | PROC_BONUS | P270K | 500 | 291.41Sx | 2.5% | +209 / +209 pearls units | +5.23 units |
| 5 | **Kraken's Grasp** `krakens_grasp` | MULTI_CATCH | P580K | 500 | 7.97Sp | 2.5% | +181 / +181 fish | +4.53 fish |
| 5 | **Heart of the Sea** `heart_of_the_sea` | PROC_BONUS | P800K | 2000 | 449.19Sp | 2.5% | +326 / +326 pearls units | +8.15 units |
| 2 | **Rare Key Finder** `rod_rare_keys` | KEY_FINDER | P12 | 500 | 103.08M | 0.25% | 1 key, better keys unlock at levels | 90 keys / active hour |
| 3 | **Epic Key Finder** `rod_epic_keys` | KEY_FINDER | P210 | 500 | 1.54T | 0.125% | 1 key, better keys unlock at levels | 45 keys / active hour |
| 4 | **Legendary Key Finder** `rod_legendary_keys` | KEY_FINDER | P4.2K | 500 | 56.66Qa | 0.0625% | 1 key, better keys unlock at levels | 22.5 keys / active hour |
| 5 | **Abyssal Key Finder** `rod_abyssal_keys` | KEY_FINDER | P89K | 500 | 5.73Sx | 0.03% | 1 key, better keys unlock at levels | 10.8 keys / active hour |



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
