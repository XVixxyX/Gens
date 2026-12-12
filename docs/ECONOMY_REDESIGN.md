# Abyssal Gens — Economy Redesign

The goal: a modern incremental game inside Minecraft. Players start weak, every prestige matters early, and by the
end of a 14-day season they buy thousands of prestiges at a time with almost unimaginable multipliers — without
being able to clear the whole game on day one, and without turning it into a slow grind.

What did **not** change: every independent multiplier still multiplies (prestige x tools x armor x pets x rings x
…); numbers are still huge; prestige is uncapped; there are no daily limits, stamina or earning caps.

What changed is *how power is acquired*: what each prestige costs, when content unlocks, how sinks scale, and how
enchants behave. Every number below is in the configs and was tuned with the simulator (`docs/ECONOMY_SIMULATION.md`).

## 1. Prestige

### Formula (`economy/PrestigeCurve`, `economy/CostCurve`, `gameplay.yml prestige.curve`)

```
one prestige at P costs   base_c x (1 + P/10)^k_j        for knots[j] <= P < knots[j+1]
c = money / tokens / xp   base = 2,000 / 1,500 / 600      money is steeper: k_j + 1.0 (power-offset)
knots = 0, 100, 300, 1K, 3K, 10K, 30K, 100K, 300K, 1M     (one power per segment, continuous at every knot)
XP: one band of 25 levels per prestige; the last level of a band costs 3x the first (level-growth 2)
```

* **Costs are independent of the player.** The old Token and XP costs were multiplied by the player's best ore/crop
  and by their prestige multiplier, which silently cancelled every ore unlock and the whole 1%-per-prestige multi
  (`docs/ECONOMY_AUDIT.md` §3). Now every unlock and multiplier is a real speed-up.
* **The 1% per prestige multiplier is kept** (P100 x2, P1K x11, P10K x101, P100K x1,001, P1M x10,001).
* **Bulk prestige is exact and O(log n).** Each segment's cumulative cost is closed form, so n prestiges cost
  `C(P+n) - C(P)`; buying one at a time telescopes to the same total (unit-tested), `/prestige max` sizes the bulk
  with a binary search (≈60 curve evaluations even for millions of prestiges) and pays it atomically. The auto-prestige
  check after each reward is a constant-time "can I afford one?" test.
* **Shape.** The segment powers were fitted by the simulator (`gradlew simulate --args="fit"`) to the active and
  competitive pacing tables at the same time, with a smoothness penalty (no walls followed by run-aways). Early
  segments are steep (each early prestige is a goal), the middle flattens (prestige counts start to accelerate),
  late segments steepen again as all ladders compound, and past P1M the curve keeps rising (no hard wall, a soft
  slope once the last unlocks are reached).

### Rewards per prestige

| Reward | Before | After |
|---|---|---|
| Multiplier | +1% | +1% (unchanged) |
| Prestige Points | 1 / 10 prestiges | unchanged |
| Generator slots | 1 / 3 prestiges (333,333 at P1M) | `2 x P^0.55`: 25 at P100, 89 at P1K, 317 at P10K, 1,124 at P100K, 3,990 at P1M |
| Unlocks | ores/crops/fish/enchants/rings ended at P10K | every ladder spread geometrically to P700K-900K |

## 2. Content ladders (`selectors.yml`, `generators.yml`, `pets.yml`, `rings.yml`; `sim/.../Respread.java`)

Every ladder now unlocks **geometrically** — the same number of unlocks in every x10 of prestige — instead of on a
power curve. A power-curve spacing packs more unlocks into every later decade, which makes income grow faster than
any polynomial cost (the first simulation of the redesign ran away to P400,000,000). Geometric spacing makes each
ladder a clean power of prestige.

| Ladder | Tiers | First → last unlock | Reward step | Unlocks per x10 prestige |
|---|---:|---|---|---:|
| Ores / crops | 38 | P10 → P800K | x1.5 per tier | ~7.6 |
| Fish | 45 | P8 → P800K | x1.42 per tier | ~8.7 |
| Generators | 75 (3 free) | P3 → P900K (`prestige-locks: true`) | value x1.92 per tier | ~13 |
| Pet eggs | 13 | P50 → P700K | unchanged pets | ~3 |
| Ring zones | 18 | P120 → P800K | unchanged rings | ~4.5 |
| Enchant tiers | 5 | P0 / P150-800 / P5K-20K / P80K-150K / P400K-500K | | |

A traded or gifted generator can no longer be placed below its prestige gate.

## 3. Enchantments

The full list, mechanics and numbers are in `docs/ENCHANTMENT_CATALOG.md`. Every pre-overhaul enchant is still there as
a **classic** enchant (v25: same ids, so levels are kept; gates, prices and powers rebalanced so the old procs add up to
about as much as the new families instead of x19,000). Summary of the new enchants:

* **16 mechanics instead of 1.** Reliable (BOOST, PROC_BONUS), destruction (EXPLOSION sphere, LAYER, CHAIN cascade),
  jackpot (JACKPOT with bad-luck protection), temporary (OVERCHARGE timed / action-counted, CHARGE meters and
  ultimates), synergy (ECHO, AMPLIFY), utility & cross-system (DISCOVERY, KEY_FINDER, LUCK), momentum (active only).
* **Distinct tools.** Pickaxe = destruction + jackpots; hoe = growth, charge meters, temporary booms; rod = luck,
  catches, rarity.
* **Milestones** change mechanics at levels (bigger radius, second detonation, longer chains, double jackpot, faster
  charge, twin echo …), shown in tooltips and announced when reached.
* **Decisions.** Different cost growth per enchant (1.01-1.05 per level), different caps (0.05% → 20%), staggered
  unlocks, and synergies (Demolition Expert x destruction, Bountiful x temporary, Echo x many procs) make the optimal
  buy order change over the season (the simulated players add each tier as it unlocks and skip different utility
  enchants depending on their play style).
* **Bounded.** Proc boosts can at most double an enchant's own cap; chains have a hard link cap; Echo never repeats
  itself or a jackpot; every enchant rolls once per action; blasts are virtual with a small capped visual.
* **Active play matters.** Momentum and CHARGE meters only build from active actions (AFK pads still roll procs).
* **XP scale.** `enchant-xp-scale` 0.1 → 1: the hoe's destruction now pays XP (its numbers were set for that).

## 4. Generators

* **Prestige gates are back** and spread to P900K, so maxing generators is a season-long goal.
* **Slots** follow `2 x P^0.55` (concave): new slots stay frequent early, the late-game physical count stays small.
* **Generator Overclock** (`generators.yml overclock`, `/gens overclock`, button in `/gens`): a Money sink that
  multiplies *all* generator Money by 1.08 per level. Prices grow 1.12x per level (slower payback each level), and
  the level cap grows by 25 levels per x10 prestige from P250 (logarithmic on purpose: a linear cap made generator
  income exponential in prestige). Max level 150 (x1.0e5). This is the "generator advancement" layer: once your
  slots hold the best unlocked tier, Overclock keeps generators relevant without thousands of extra blocks and
  without another currency or menu tree.
* Values, prices and the x2.5 upgrade multiplier are unchanged (players keep the big generator numbers).

## 5. Multipliers & sinks

| Source | Change | Reason |
|---|---|---|
| Prestige | unchanged (+1%) | now actually reduces prestige time (costs no longer cancel it) |
| Tools | last upgrade 9.99e20 → 1e42 Money (x1.9 per level) | tools were maxed on day 1-3 once generator money scaled; now a multi-day goal |
| Armor | cost growth 1.0038 → 1.0062 per level (last level ~2e14 Shards) | armor maxed on day 2-4 for strong players; now late-season |
| Pets | extra slots weighted (best 4 x1, next 4 x0.5, rest x0.25) | 14 paid slots were 3.5x the pet multi of a F2P player |
| Rank + gamepasses | bonuses ADD within the store family (x3 + 2x = x4) | they multiplied to x6 |
| Treasure Hunter / Seed Pouch | cross-system finds kept small (60 / 15 actions' worth) | at 400 / 60 they made pets / armor explode mid-season |
| Overclock | new | late generator growth (see above) |
| Everything else | unchanged values | ring zones and eggs moved later instead |

All independent sources still multiply. Intentional additive stacking is kept inside a system (pets across slots,
rings within a type, Prestige Shop levels, island branches) and added inside the store family.

## 6. Activities

| Activity | Pays | Why you do it |
|---|---|---|
| Mining | Tokens (+ XP, Shards, Pearls via Treasure Hunter) | Token prestige cost, enchants, Shards → armor |
| Farming | XP (+ Tokens via Token Seedling, Shards via Seed Pouch) | XP prestige cost |
| Fishing | Pearls (+ Tokens via Sunken Chest) | pets and island upgrades; Rare Bait luck changes the fish |
| Generators | Money | Money prestige cost, tools, Overclock |
| AFK pads | everything at a lower rate | procs still roll; no Momentum/charge build-up |

Players can specialise (in the simulation mining supplies ~27% and farming ~39% of the prestige currencies, with
~12% of active time spent fishing for pets) but the cross-system enchants reward investing a little in the other
activities.

## 7. Monetisation

No paid product was removed and none was added. Two paid perks are weaker (store stacking, pet slot weights) and the
AFK upgrade no longer builds Momentum/charge on the pad — see `docs/MIGRATION.md`. Because the target pacing is
strongly accelerating (prestige ∝ time^~3.5), any constant multiplier has an outsized effect on the *prestige count*:
see the premium numbers in `docs/ECONOMY_SIMULATION.md` and the recommendations there.

## 8. Numerical safety & performance

* Balances: NaN / negative → 0, Infinity → 1e300 cap (`economy/Num`, `PlayerData.set/add/has/xp`). A cost that is NaN
  or Infinity is unaffordable.
* Number formatting falls back to scientific notation past 1e96 (`Format.compact`).
* Prestige bulk purchases: O(log n), exact, atomic. Overclock bulk: O(1) price, O(log n) size. Enchant bulk: O(1).
* Destruction is virtual (pays a block count); the visual area is capped (radius ≤ 4) and runs at most once per action.
* Temporary enchant state is in memory per player, cleared on quit; the auto-prestige check is O(1).

## 9. Deviations from the brief (and why)

* **Pacing targets are approximate, not forced.** The curve is fitted to two archetypes; other archetypes and the
  sensitivity runs come out of the same fixed config. The targets are matched closely late in the season and
  loosely early (see the simulation doc for the exact deviation).
* **No "generator compression" or new currency.** Overclock covers the same need with one menu and Money.
* **No daily caps, no earnings caps.** Past the last unlocks (P800K-900K) the cost curve keeps rising: that is a
  slope, not a cap; players who out-optimise the targets still go faster (sensitivity runs).
* **Spreadsheet not regenerated.** The workbook's formulas encode the old prestige formulas; the simulator and its
  CSV/markdown outputs replace it (see `docs/ECONOMY_SIMULATION.md`).
