# Economy overhaul — Changelog (before → after)

## Prestige (`gameplay.yml prestige`, `gameplay/Leveling.java`, `economy/*`)

| | Before | After |
|---|---|---|
| Money cost | `3.5 (1+P/10)^3.5 x hardness` (~P^8.75) | piecewise `2,000 (1+P/10)^(k_j+1)` |
| Token cost | `10 x best ore Tokens x prestige multi x hardness` | piecewise `1,500 (1+P/10)^k_j` |
| XP cost | `250 x best crop XP x prestige multi x (1+P/500)^0.3 x hardness^0.5` | piecewise `600 (1+P/10)^k_j` |
| Depends on the player's unlocks / multi | yes (cancelled them) | no |
| Levels per prestige | 20 + 5P (5,000,020 at P1M) | 25 |
| Bulk prestige | loop, 1 prestige per iteration; `available()` ≤1,000 iterations after every reward | closed form, O(log n), atomic; O(1) check after rewards |
| Multiplier | +1% per prestige | unchanged |
| Generator slots | +1 every 3 prestiges | `2 x P^0.55` |
| Preview in `/prestige` and `/prestige costs` | next 1 / 10 / 100 / 1,000 | + 10,000 and 100,000 |

| P | Money before | Money after | Tokens before | Tokens after | XP before | XP after | Slots before | Slots after |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 0 | 4 | 2.61K | 25 | 1.86K | 250 | 742.11 | 0 | 0 |
| 10 | 333 | 86.84K | 289 | 31.74K | 961.82 | 12.7K | 3 | 7 |
| 100 | 187.12M | 602.26M | 1.18M | 40.88M | 100.55K | 16.35M | 33 | 25 |
| 1K | 33.06Qa | 97.9T | 2.92T | 726.63B | 860.36M | 290.65B | 333 | 89 |
| 10K | 16.31Sp | 6.2Qi | 1.43Sx | 4.65Qa | 648.27T | 1.86Qa | 3.33K | 316 |
| 100K | 9Dc | 438.18Sx | 2.48Oc | 32.86Qi | 5.29Qi | 13.14Qi | 33.33K | 1.12K |
| 1M | 5.02Td | 47.33Oc | 4.38Dc | 354.95Sx | 44.28Sx | 141.98Sx | 333.33K | 3.99K |

## Content ladders

| | Before | After |
|---|---|---|
| Ores / crops | 38, P0 → P10K, x1.25 / x1.2 per tier | 38, P0 → P800K (geometric), x1.5 per tier |
| Fish | 45, P0 → P10K, x1.2 | 45, P0 → P800K, x1.42 |
| Generators | 75, **any tier at P0** | 75, gated P0 → P900K (geometric), `prestige-locks: true`; placement of gifted gens is gated too |
| Pet eggs | 13, P0 → P15K | 13, P0 → P700K |
| Ring zones | 18, P0 → P10K | 18, P0 → P800K |
| Enchants | 5 tiers, P0 → P10K | 5 tiers, P0 / P150-800 / P5K-20K / P80K-150K / P400K-500K |

## Enchantments (`enchants.yml` v23 → v25, `enchant/*`, `gameplay/RewardEngine.java`)

* 40 new enchants with 16 mechanics (see `docs/ENCHANTMENT_CATALOG.md`), and (v25) all 100 other pre-overhaul
  enchants kept as **classic** enchants with rebalanced gates, prices and powers (140 in total); the enchant menu shows
  14 per tier. Only the 33 old ids that got a new definition are refunded.
* New kinds: JACKPOT, CHAIN, OVERCHARGE, CHARGE, ECHO, AMPLIFY, DISCOVERY, LUCK. EXPLOSION now uses a sphere radius;
  KEY_FINDER unlocks better keys with levels; OVERLOAD (classic) kept, bounded to one re-roll.
* Level prices: arithmetic `cost x (1 + inc x (L-1))` → geometric `cost x growth^(L-1)` (old formula still supported).
* Milestones (new): 9 effects, tooltip + chat + sound.
* Global proc cap 2.5% → per-enchant caps (0.01% … 20%) and `proc-boost-cap: 2` on boosts.
* Enchant prestige: Token/Pearl/XP procs only → every paying or multiplying kind.
* `enchant-xp-scale` 0.1 → 1.
* Momentum and CHARGE meters: active play only (`gameplay.yml active-only`).
* Migration: one-time refund of the 33 redefined ids at the old prices; classic enchants keep levels and stars.

## Generators (`generators.yml` v5 → v6)

* `prestige-locks` false → true; tier prestiges re-spread to P900K.
* Generator Overclock (new): x1.08 generator Money per level, price 1e7 x 1.12^L, cap +25 levels per x10 prestige from
  P250, max 150. `/gens overclock [max]`, button in `/gens`, `Overclock` in `/multi`.

## Multipliers and sinks

| | Before | After |
|---|---|---|
| Tools max cost | 9.99e20 | 1e42 (`tools.yml` v8) |
| Armor cost growth | 1.0038 | 1.0062 (`armor.yml` v4) |
| Pet slots | every slot counts fully | best 4 x1, next 4 x0.5, rest x0.25 (`pets.yml` v10 `slot-weights`) |
| Rank x Gamepasses | multiply (x3 x 2 = x6) | add inside the store family (x4), `store.yml multi-stacking` |

## Player-facing

* Enchant tooltips: what it does, how often (≈ once every N actions), blast size / chain / duration / charge, the
  milestone list, "≈ +X per proc right now", live charge meter.
* Action bar shows running effects (▲ Overcharge 12s …).
* Titles + sounds for effect starts, jackpots, milestones (toggle **Enchant Event Titles**); jackpot announcements
  (toggle **Jackpot Announcements**, `enchants.yml feedback.*`).
* Join message after the one-time migration (refund amount).

## Safety

* `PlayerData`: NaN / negative / Infinity can no longer be stored; NaN / Infinity costs are unaffordable.
* `Format.compact`: scientific notation past 1e96.
* `economy/Num` helpers.

## Tooling

* `sim/` — economy simulator (`gradlew simulate`), baseline configs, fitter, catalog generator, respread tool.
* `src/test/` — 30 JUnit tests (first tests in the project); `gradlew build` runs them.
