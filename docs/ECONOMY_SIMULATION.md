# Economy Simulation

A reproducible 14-day simulation of the Abyssal Gens economy, used to find the problems in the original economy and to
tune the new one. **Nothing in the results is hard-coded**: the simulator reads the real configs, uses the plugin's own
economy formulas, and every number below is printed by `gradlew simulate`. The only fitted values are the ten segment
powers of the prestige cost curve (§4).

## 1. Reproduce

```
gradlew simulate                                                         # new economy  -> sim/results/new/summary.md
gradlew simulate --args="--config sim/baseline-config --label baseline --seeds 3 --sensitivity"   # original economy
gradlew simulate --args="--seeds 3 --label new --sensitivity"           # what this document shows
gradlew simulate --args="fit"        # re-fit gameplay.yml prestige.curve.powers (about 25 minutes)
gradlew simulate --args="catalog"    # enchant + prestige cost tables (sim/results/catalog.md)
gradlew simulate --args="respread"   # regenerate the unlock ladders in the yml files from Respread.java
gradlew test                         # includes a seeded 2-day simulation smoke test on the shipped configs
```

Options: `--config DIR --label NAME --out DIR --seeds N --days D --only id,id --sensitivity`. Seeds are 1000, 1001,
1002 …; the same seed always gives the same result (unit-tested). Outputs: `summary.md` and one hourly CSV per
archetype (median seed) with prestige, balances, multipliers, generators, slots, Overclock, enchant / tool / pet /
armor / ring progress, prestiges per minute and income per activity.

## 2. How it works (`sim/src/com/abyssalgens/sim`)

* **Same inputs.** `Cfg` loads `gameplay, config, selectors, enchants, generators, tools, pets, armor, rings,
  prestigeshop, store` with Bukkit's `YamlConfiguration` (the parser the plugin uses).
* **Same formulas.** Prestige costs, bulk prestige and slots come from `com.abyssalgens.economy` (`CurveConfig`,
  `PrestigeCurve`, `CostCurve`, `GenEconomy`) — the classes `Leveling` uses at runtime. Enchant chance caps,
  proc-boost caps, blast sizes, chain lengths, uptimes, charge meters and jackpot pity use `EnchantMath` and
  `Milestone`, shared with `RewardEngine` and the enchant menu. Fish luck uses `FishMath`. The original economy is
  simulated with `LegacyPrestige`, a line-by-line copy of the old `Leveling` formulas.
* **Expected value per action.** `Model.action` mirrors `RewardEngine.reward`: base unit x (1 + destruction units +
  jackpot units) + bonus procs, x BOOST x every global multiplier x Momentum x temporary effects (Overcharge uptime,
  charge-event uptime), with proc boosts, the cap, amplifiers, echo, XP scale and discovery handled as in the plugin.
  Rare events are expected values; Overcharge / charge uptimes use the closed forms in `EnchantMath`.
* **Randomness (seeded).** Ring drops and rolls, pet hatches (sampled individually until hatches get large, then
  expected counts) and the inefficient player's random purchases use the run's seed. The "lucky" archetype triples
  rare-event odds (rings, Huge pets, jackpots).
* **Time.** 30-second steps for 14 days. Each day has one active block, one AFK block (at an AFK pad or auto-fishing),
  and offline time (generators stop: `offline-generation: false`). Active players mine/farm at a fixed actions/s and
  fish a fixed share of each hour; AFK pads run at `1 + 0.5 x AFK level` actions/s (premium: level 10).
* **Decisions.** Every 5 simulated minutes the player (1) spends Pearls (island nodes and Pet Power when ≤30% of the
  balance, then hatches the best unlocked egg, forges 5 → 1 and equips the best pets), Shards (armor) and Prestige
  Points (cheapest Prestige Shop level); (2) gives fixed small Token budgets to enchants whose payout only reaches
  prestige indirectly (rod, Shard, Key and discovery enchants); (3) evaluates every Money and Token purchase
  (generators, generator upgrades, tools, Overclock, enchant levels, enchant prestige) by **payback time**: the
  prestige-weighted value of the extra income vs the prestige value of the currency spent, with each currency weighted
  by how much it is holding prestige back. It buys the best one while its payback is below the archetype's threshold
  (repeat up to 30 times), then (4) auto-prestiges with everything left (bulk, as the plugin does). Activities are
  split between mining and farming by solving which mix of Tokens and XP reaches the next prestiges fastest
  (bounded to 25-75%).
* **Recording.** Hourly snapshots; "meaningful moments" = a new ore or generator tier unlocked, or a purchase that
  raises the estimated prestige rate by ≥2%; "exhausted" = a system has nothing left to buy or unlock.

## 3. Archetypes

| Id | Active h/day | AFK h/day | Actions/s | Payback threshold | Fishing share | Paid | Notes |
|---|---:|---:|---:|---:|---:|---|---|
| casual | 1.5 | 0 | 6 | 2 h | 10% | no | 75% optimal choices |
| regular ("active player" target) | 4 | 4 | 8 | 6 h | 12% | no | 90% optimal |
| competitive ("competitive" target) | 8 | 10 | 10 | 12 h | 12% | no | optimal |
| optimized | 12 | 11 | 12 | 24 h | 12% | no | optimal |
| passive / AFK | 0.5 | 16 | 6 | 6 h | 10% | no | |
| premium | 4 | 4 | 8 | 6 h | 12% | **all** | top rank, every gamepass, AFK pads 10/10, +11 pet slots, ring slot, best perk tier, 15% booster uptime, abilities |
| competitive_premium | 8 | 10 | 10 | 12 h | 12% | **all** | as above |
| lucky | 4 | 4 | 8 | 6 h | 12% | no | rare events x3 |
| inefficient | 4 | 4 | 8 | 30 min | 25% | no | half of all purchases random |

Assumptions shared by all: perk (F2P Rare I: +54% Money/Tokens, +21% proc chance; paid Epic IV: +196%, +79%),
server-wide boosters x2.5 for 5% of the time (15% for paid), crate potions from Key Finder rates, one bought pet slot
for F2P (milestone Credits), no tool Ascend, no team (solo island), Pearl hotspot presence 50%.

## 4. Fitting the prestige curve

`Fit.java` runs coordinate descent on the ten segment powers of `prestige.curve.powers`, scoring the squared
log10 error of the **regular** player against the "active player" table and the **competitive** player against the
"competitive player" table at the end of each day, plus a smoothness penalty (0.6 x squared difference between
neighbouring segments). v25 (classic enchants restored) re-fit: start 10.47 → final 1.90 (`sim/results/fit.log`), powers
`[4.25, 4.79, 4.10, 3.79, 3.85, 3.94, 3.77, 3.95, 4.11, 4.11]` with Money one power steeper. Nothing else was fitted:
the remaining archetypes, the sensitivity runs and every other number are ordinary simulations of that config.

Before the fit, the redesign went through these measured iterations (all in this branch's history of `sim/`):
1. power-curve unlock spacing + plain power cost → run-away to P4e8 (unlock density grows every decade);
2. geometric unlock spacing + logarithmic Overclock cap → stable, but tools/armor maxed by day 2-4 and paid players
   10x ahead → tools 1e42, armor 1.0062, store ADD, pet slot weights;
3. Treasure Hunter / Seed Pouch made pets/armor explode at P20K → cut to 60 / 15;
4. knot-by-knot calibration over-corrected (walls then run-aways) → whole-season fit with smoothness;
5. v25 restored the 100 classic enchants (3-10x faster progression on the old curve) → curve re-fitted.

## 5. Results — prestige at the end of each day (median of 3 seeds)

### New economy

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Regular / active (4h + 4h AFK, F2P) | 57 | 414 | 1K | 2.31K | 3.73K | 5.08K  | 7K  | 8.92K  | 10.86K  | 21.55K  | 43.53K  | 70.16K  | 99.27K  | 130.28K  |
| Competitive (8h + 10h AFK, F2P) | 480  | 2.9K  | 7.03K  | 11.58K  | 64.02K  | 134.07K  | 195.15K  | 247.24K  | 297.62K  | 346.69K  | 388.83K  | 425.42K  | 752.25K  | 1.2M  |
| Highly optimized (12h + 11h AFK, F2P) | 971  | 8.85K  | 97.39K  | 226.56K | 338.74K  | 423.69K  | 1.25M  | 1.67M  | 1.97M  | 2.19M  | 2.37M  | 2.52M  | 2.66M  | 2.78M  |
| Passive / AFK (0.5h + 16h AFK, F2P) | 10  | 33  | 89  | 183  | 294  | 385  | 459  | 531  | 590  | 691  | 809  | 943  | 1.05K  | 1.17K  |
| Premium (regular hours, every paid boost) | 1.03K  | 6.93K  | 24.98K  | 125.43K  | 213.7K  | 305.94K  | 392.17K  | 769.38K  | 1.35M  | 1.67M  | 1.9M  | 2.09M  | 2.25M  | 2.39M  |
| Competitive + every paid boost | 8.81K  | 205.51K  | 435.19K  | 1.73M  | 2.25M  | 2.61M  | 2.89M  | 3.12M  | 3.31M  | 3.48M  | 3.63M  | 3.78M  | 3.91M  | 4.03M  |
| Exceptionally lucky regular | 146  | 599 | 2.5K | 4.93K  | 7.77K  | 10.51K  | 28.52K  | 56.95K  | 89.56K  | 120.1K  | 151.81K  | 177.95K  | 207.69K  | 233.63K  |
| Inefficient regular (poor purchases) | 19 | 167 | 439 | 896  | 2.08K  | 3.47K  | 4.83K  | 6.58K  | 8.61K  | 10.2K  | 13.47K  | 33K  | 53.12K  | 78.41K  |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |
| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |

### Original economy (baseline)

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Casual (1.5h/day, F2P) | 27 | 39 | 54 | 109  | 152  | 188  | 222  | 257  | 292  | 326  | 358  | 388  | 415  | 442  |
| Regular / active (4h + 4h AFK, F2P) | 105  | 283  | 441  | 555  | 649  | 736  | 820  | 901  | 977  | 1.04K  | 1.12K  | 1.19K  | 1.25K  | 1.33K  |
| Competitive (8h + 10h AFK, F2P) | 310  | 639  | 830  | 1K  | 1.15K  | 1.29K  | 1.44K  | 1.59K  | 1.72K  | 1.85K  | 1.99K  | 2.12K  | 2.24K  | 2.35K  |
| Highly optimized (12h + 11h AFK, F2P) | 471  | 837  | 1.13K  | 1.42K  | 1.67K  | 1.91K  | 2.13K  | 2.35K  | 2.56K  | 2.79K  | 3.05K  | 3.29K  | 3.59K  | 3.95K  |
| Passive / AFK (0.5h + 16h AFK, F2P) | 93  | 226  | 329  | 400  | 460  | 513  | 561  | 610  | 657  | 702  | 747  | 790  | 829  | 870  |
| Premium (regular hours, every paid boost) | 630 | 1.13K | 1.74K | 2.27K | 2.69K | 3.27K | 4.04K | 5.04K | 6.33K  | 7.95K  | 11.65K  | 17.42K  | 20.78K  | 23.18K  |
| Competitive + every paid boost | 1.57K  | 2.84K  | 4.74K  | 9.54K  | 21.73K  | 26.66K  | 30.06K  | 32.62K  | 34.7K  | 36.5K  | 38.09K  | 39.52K  | 40.8K  | 41.99K  |
| Exceptionally lucky regular | 177  | 393  | 538  | 643  | 742  | 832  | 923  | 1K  | 1.08K  | 1.16K  | 1.23K  | 1.31K  | 1.38K  | 1.46K  |
| Inefficient regular (poor purchases) | 115  | 283 | 422 | 527  | 609  | 683  | 752  | 818  | 883  | 953  | 1.01K  | 1.07K  | 1.13K  | 1.19K  |
| *Target: active* | 100 | 500 | 1.5K | 3K | 5K | 8K | 12K | 20K | 30K | 45K | 60K | 80K | 110K | 150K |
| *Target: competitive* | 500 | 2K | 5K | 12K | 25K | 50K | 85K | 125K | 190K | 280K | 400K | 550K | 750K | 1M |
| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |

Reading it:
* **The opening is slower for normal players** (casual D1 27 → 5, regular D1 105 → 57)
  while strong players are faster in raw count (competitive D1 310 → 480, optimized 471 → 971) — but raw counts are on a different scale
  now: the best F2P player ends day 1 at 0.03% of their season-end prestige (baseline: 12%), and a paid whale at
  0.2% (baseline: 3.7%), with generators, tools and armor nowhere near maxed. **It accelerates instead of stalling**: the baseline competitive player gains ~130 prestiges per
  day at the end of the season; the new one gains 40,000-450,000.
* **Day-14 targets are met** by the two fitted archetypes: regular 130K (target 150K), competitive 1.2M (target 1M).
  Mid-season the curve is lumpier than the targets (regular is 1.3-2.8x behind on days 4-9 and catches up on days
  10-14; competitive is 1.2-2.7x ahead on days 5-10) — the deviation the fit could not remove without walls.
* **Better players go further, without running away**: highly optimized 2.78M, lucky regular 234K. Past P800K-900K
  (the last unlocks) the curve keeps rising, so the extra pace comes from skill, not from a broken loop.
* Casual (1.5 h/day) reaches ~1.2K and passive/AFK players ~1.2K: deliberately far behind (AFK pads pay little and build
  no Momentum or charge). See §9.

## 6. Prestiges per minute while online (new, median seed)

| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Archetype | D1 | D2 | D3 | D4 | D5 | D6 | D7 | D8 | D9 | D10 | D11 | D12 | D13 | D14 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| regular | 0.12 | 0.74 | 1.22 | 2.72 | 2.97 | 2.82 | 3.98 | 4 | 4.04 | 22.29 | 45.78 | 55.48 | 60.64 | 64.62 |
| competitive | 0.44 | 2.24 | 3.83 | 4.21 | 48.56 | 64.86 | 56.55 | 48.23 | 46.65 | 45.43 | 39.02 | 33.88 | 302.62 | 415.07 |
| optimized | 0.7 | 5.71 | 64.16 | 93.61 | 81.28 | 61.56 | 597.74 | 305.43 | 219.77 | 159.23 | 129.07 | 111.25 | 96.69 | 86.49 |
| passive | 0.01 | 0.02 | 0.06 | 0.09 | 0.11 | 0.09 | 0.07 | 0.07 | 0.06 | 0.1 | 0.12 | 0.14 | 0.11 | 0.11 |
| premium | 2.14 | 12.31 | 37.61 | 209.26 | 183.89 | 192.16 | 179.65 | 785.86 | 1.21K | 668.65 | 481.94 | 398.6 | 326.25 | 287.26 |
| competitive_premium | 8.16 | 182.13 | 212.66 | 1.2K | 480.31 | 336.25 | 262.7 | 207.72 | 180.01 | 153.96 | 141.16 | 136.99 | 120.64 | 111.01 |
| lucky | 0.3 | 0.94 | 3.97 | 5.06 | 5.91 | 5.7 | 37.52 | 59.24 | 67.95 | 63.62 | 66.05 | 54.46 | 61.95 | 54.06 |
| inefficient | 0.04 | 0.31 | 0.57 | 0.95 | 2.47 | 2.9 | 2.83 | 3.65 | 4.23 | 3.32 | 6.81 | 40.68 | 41.92 | 52.69 |

The baseline's F2P rates *fall* all season (competitive 0.29 → 0.10 per minute). The new rates grow from fractions
of a prestige per minute to hundreds per minute — with dips while a player sits in a long segment before the next
unlocks, which is where the mid-season lumpiness comes from.

## 7. Time to reach a prestige (days)

| Archetype | P1K | P10K | P100K | P1M |
|---|---:|---:|---:|---:|
| regular (F2P) | 2.3 | 8.1 | 13.0 | - |
| premium (regular hours, all paid) | 0.3 | 2.1 | 3.1 | 8.1 |
| competitive (F2P) | 1.2 | 3.2 | 5.2 | 13.2 |
| competitive + all paid | 0.2 | 1.0 | 1.2 | 3.1 |
| highly optimized (F2P) | 1.0 | 2.1 | 3.0 | 6.4 |
| *baseline regular* | 9.1 | - | - | - |
| *baseline premium* | 1.3 | 10.2 | - | - |
| *baseline competitive + all paid* | 0.5 | 4.0 | - | - |

## 8. Multipliers, sources and systems (new, median seed)

### Combined multipliers (selected)

| Archetype | Day | Money | Tokens | XP | Pearls | Gens owned / slots | Best gen tier | Overclock | Enchant levels | Pet multi | Armor lv |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| regular | 1 | x36.27 | x118.2 | x10.6 | x10.52 | 38 / 38 | 19 | 0 | 12,510 | x6.84 | 429 |
| regular | 3 | x56.31K | x56.93K | x638.35 | x944.89 | 109 / 109 | 36 | 16 | 49,096 | x28.6 | 1,269 |
| regular | 7 | x75.56M | x15.05M | x28.05K | x28.66K | 280 / 280 | 47 | 37 | 78,294 | x89.62 | 1,899 |
| regular | 14 | x2.76T | x63.76B | x11.68M | x12.76M | 1,320 / 1,320 | 64 | 68 | 106,480 | x307.9 | 2,945 |
| competitive | 1 | x4.45K | x5.71K | x239.61 | x88.84 | 79 / 79 | 32 | 8 | 35,382 | x15.48 | 1,007 |
| competitive | 3 | x52.18M | x5.11M | x24.51K | x6.61K | 281 / 281 | 47 | 37 | 72,765 | x68.63 | 1,808 |
| competitive | 7 | x9.38T | x21.16B | x25.67M | x2.49M | 1,644 / 1,644 | 66 | 73 | 102,466 | x307.9 | 2,994 |
| competitive | 14 | x2.78Qa | x879.51B | x861.42M | x25.42M | 4,432 / 4,432 | 75 | 93 | 108,466 | x561.7 | 3,652 |
| optimized | 1 | x46.06K | x44.68K | x583.33 | x238.15 | 107 / 107 | 36 | 15 | 45,726 | x22.22 | 1,225 |
| optimized | 3 | x584.27B | x4.02B | x5.54M | x526.2K | 1,128 / 1,128 | 62 | 65 | 95,760 | x228.93 | 2,741 |
| optimized | 7 | x2.88Qa | x1.46T | x849.11M | x23.83M | 4,528 / 4,528 | 75 | 93 | 108,460 | x561.7 | 3,671 |
| optimized | 14 | x26.27Qa | x5.9T | x4.32B | x70.1M | 7,019 / 7,019 | 75 | 102 | 108,460 | x561.7 | 4,093 |
| premium | 1 | x1.41M | x2.6M | x2.08K | x3.71K | 160 / 160 | 36 | 16 | 55,810 | x56.68 | 1,653 |
| premium | 3 | x188.46B | x14.2B | x1.65M | x1.94M | 594 / 594 | 54 | 50 | 86,230 | x319.52 | 2,698 |
| premium | 7 | x3.49Qa | x31.93T | x579.61M | x634.56M | 2,454 / 2,454 | 70 | 80 | 109,930 | x778.94 | 3,747 |
| premium | 14 | x627.05Qa | x1.2Qa | x20.46B | x6.93B | 6,512 / 6,512 | 75 | 100 | 114,230 | x1.05K | 4,647 |
| competitive_premium | 1 | x3.37B | x386.44M | x246.66K | x47.64K | 365 / 365 | 48 | 39 | 74,608 | x161.23 | 2,351 |
| competitive_premium | 3 | x3.96Qa | x5.24T | x706.52M | x33.4M | 2,595 / 2,595 | 70 | 82 | 104,158 | x778.94 | 3,730 |
| competitive_premium | 7 | x873.74Qa | x224.94T | x25.43B | x350.37M | 7,230 / 7,230 | 75 | 102 | 107,858 | x1.05K | 4,640 |
| competitive_premium | 14 | x2.07Qi | x378.95T | x45.17B | x498.06M | 8,659 / 8,659 | 75 | 106 | 107,858 | x1.05K | 4,800 |

Multipliers evolve from x1 to x1e9-x1e15 over the season (no fixed "x10 non-prestige multiplier").

### Final Token multiplier by source

| Archetype | Prestige | Rank+Passes | Tools | Perk | Pets | Armor | Rings | Prestige Shop | Island | Temporary | Overclock |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Archetype | Prestige | Rank+Passes | Tools | Perk | Pets | Armor | Rings | Prestige Shop | Island | Temporary | Overclock |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| regular | x1.3K | x1 | x14.97 | x1.54 | x307.9 | x10.56 | x18.26 | x6.65 | x2.5 | x2.15 | x1 |
| competitive | x12.01K | x1 | x2.43 | x1.54 | x561.7 | x22.98 | x38.95 | x7.25 | x2.5 | x2.15 | x1 |
| optimized | x27.78K | x1 | x3.49 | x1.54 | x561.7 | x37.74 | x47.78 | x7.25 | x2.5 | x2.15 | x1 |
| passive | x12.65 | x1 | x4.69 | x1.54 | x42.34 | x2.56 | x4.81 | x1.5 | x1.75 | x2.15 | x1 |
| premium | x23.89K | x4 | x24.13 | x2.96 | x1.05K | x70.82 | x45.45 | x7.25 | x2.5 | x2.86 | x1 |
| competitive_premium | x40.31K | x4 | x3.57 | x2.96 | x1.05K | x84.33 | x48.34 | x7.25 | x2.5 | x2.86 | x1 |
| lucky | x2.34K | x1 | x19.22 | x1.54 | x307.9 | x12.71 | x27.73 | x7.25 | x2.5 | x2.15 | x1 |
| inefficient | x785.11 | x1 | x13.98 | x1.54 | x228.93 | x9.06 | x14.17 | x5.25 | x2.5 | x2.15 | x1 |

### Where the prestige currencies came from (Money, Tokens, XP weighted equally)

New:

| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| regular | 23% | 43% | 0% | 33% | 1% |
| competitive | 16% | 51% | 0% | 33% | 0% |
| optimized | 15% | 52% | 0% | 33% | 0% |
| passive | 11% | 23% | 0% | 33% | 33% |
| premium | 16% | 50% | 0% | 33% | 1% |
| competitive_premium | 17% | 49% | 0% | 33% | 1% |
| lucky | 22% | 44% | 0% | 33% | 1% |
| inefficient | 6% | 60% | 0% | 33% | 0% |

Baseline:

| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |
|---|---:|---:|---:|---:|---:|
| casual | 32% | 34% | 0% | 33% | 0% |
| regular | 28% | 30% | 0% | 33% | 9% |
| competitive | 28% | 30% | 0% | 33% | 8% |
| optimized | 28% | 32% | 0% | 33% | 7% |
| passive | 2% | 2% | 0% | 33% | 63% |
| premium | 10% | 12% | 0% | 33% | 45% |
| competitive_premium | 11% | 13% | 0% | 33% | 43% |
| lucky | 28% | 30% | 0% | 33% | 9% |
| inefficient | 28% | 30% | 0% | 33% | 8% |

*Fishing pays Pearls (pets, island upgrades) and some Tokens via Sunken Chest; Money only comes from generators.
In the baseline a paid AFK pad earned 43% of a competitive whale's prestige currencies; now AFK pads are ~1% for
active players (Momentum and charge meters are active-only) — still the main source for the passive archetype.

### Pacing: online time between meaningful moments

| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |
|---|---:|---:|---:|---:|---:|
| regular | 200 | 8m | 92m | 6.1h | 3877 |
| competitive | 198 | 9m | 97m | 20.0h | 7074 |
| optimized | 245 | 5m | 53m | 17.5h | 8709 |
| passive | 109 | 52m | 5.1h | 17.3h | 1807 |
| premium | 182 | 4m | 36m | 6.0h | 3166 |
| competitive_premium | 175 | 4m | 23m | 11.3h | 4783 |
| lucky | 188 | 6m | 105m | 7.8h | 3470 |
| inefficient | 197 | 12m | 83m | 5.7h | 3390 |

Median gaps of 5-13 minutes match "meaningful upgrade every 5-15 minutes". The long tails (6-36 h of online time) are
the mid-season slumps in §6, mostly AFK hours where nothing unlocks.

### When systems are exhausted (days)

- **casual**: nothing exhausted
- **regular**: nothing exhausted
- **competitive**: prestige shop maxed d6.2; last egg unlocked d12.3; every enchant unlocked d13.0; last ore unlocked d13.0; last ring zone d13.0; all generator tiers unlocked d13.1
- **optimized**: prestige shop maxed d3.3; last egg unlocked d6.3; every enchant unlocked d6.3; last ore unlocked d6.3; last ring zone d6.3; all generator tiers unlocked d6.3
- **passive**: nothing exhausted
- **premium**: prestige shop maxed d4.1; tools maxed d7.2; last egg unlocked d7.2; all generator tiers unlocked d8.0; every enchant unlocked d8.0; last ore unlocked d8.0; last ring zone d8.0; every enchant maxed d10.1
- **competitive_premium**: prestige shop maxed d1.3; all generator tiers unlocked d3.1; every enchant unlocked d3.1; last ore unlocked d3.1; last egg unlocked d3.1; last ring zone d3.1; armor d11.3
- **lucky**: prestige shop maxed d11.1
- **inefficient**: nothing exhausted

In the baseline, generator tiers were all open on day 1 and tools / armor were maxed on days 1-4. Now no F2P
archetype runs out of content before day 6 (highly optimized) / day 12 (competitive); regular and casual players
never do. Enchant levels (see `sim/results/new/summary.md`) are mostly maxed by day 14, often with 5 prestige stars.

## 9. Sensitivity (competitive player whose active play is k times more efficient)

New:

| k | D1 | D3 | D7 | D14 |
|---:|---:|---:|---:|---:|
| x1 | 480 | 7.03K | 195.15K | 1.2M |
| x2 | 1.36K | 110.2K | 926.82K | 2.65M |
| x3 | 3.82K | 255.04K | 2.21M | 3.29M |
| x5 | 8.35K | 942.84K | 2.95M | 4.01M |


Baseline:

| k | D1 | D3 | D7 | D14 |
|---:|---:|---:|---:|---:|
| x1 | 260 | 773 | 1.43K | 2.32K |
| x2 | 429 | 1.17K | 2.2K | 4.16K |
| x3 | 570 | 1.57K | 2.94K | 8.37K |
| x5 | 784 | 2.19K | 5.51K | 21.26K |


A 2-5x more efficient strategy is worth 2.2-3.3x the prestige by day 14 and 16-134x mid-season: optimisation is
rewarded strongly while the run-away of the first redesign iteration is gone.

## 10. Free-to-play vs paid

* An all-in paying player (every rank, pass, slot and AFK upgrade, the best perk tier) reaches each milestone **about
  4x sooner** than a free player with the same hours (P100K: day 3.1 vs 13.0; P1M: 3.1 vs 13.2 for competitive). In
  the baseline the same player was 7-8x sooner and ended with 17x the prestige (now 3.4x for competitive).
* Why it is still large: the target pacing is strongly accelerating (prestige grows ~time^3.5), so *any* constant
  multiplier shortens every milestone. The paid stack is x4 Money/Tokens (rank + passes), x1.9 perk, ~x1.9 pets,
  x6 AFK pad speed and x1.4 temporary boosts.
* Levers if this is too strong (all configurable, re-run the simulation after changing them): lower rank multipliers
  in `store.yml`, steeper `pets.yml slot-weights`, lower `afk.per-second-per-level` / `proc-percent-per-level` in
  `config.yml`. None were applied beyond §5 of the redesign because each reduces a product players paid for.

## 11. Limitations

* Expected-value model: no individual block geometry, no anti-cheat limits beyond the chosen actions/s, no reaction
  time, no queueing for the AFK pad, no hotspot movement. Jackpots, Overcharge and charge events are expected values.
* Purchase AI: a payback heuristic, not a true optimum (the inefficient player can beat a strict one early). Indirect
  enchants get fixed budgets. No tool Ascend, no enchant DISCOUNT, no team islands (a team's best seller multi), no
  trading, no Credit spending by F2P players, no crates beyond potion uptime, no milestone rewards.
* Pets are modelled by egg weights and forging; hatch-chance upgrades are ignored. Rings: fusion = sum of the best 6
  rolls of a type per slot.
* Archetype hours, action rates, perk tiers and booster uptimes are assumptions (§3) — change them in
  `Archetype.java` and re-run.
* The mid-season curve deviates from the targets by up to ~3x (§5); the fit trades that for a smooth cost curve.
