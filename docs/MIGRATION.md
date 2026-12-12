# Economy overhaul — Migration & deployment

## TL;DR

**Deploy this at a season reset.** Everything also migrates safely mid-season (no lost Tokens, no crashes, no lost
paid items), but the new prestige curve, unlock ladders and refunds are tuned for players starting from zero. A
mid-season deploy hands long-time players a large refund and re-prices content they already passed.

## What runs automatically

| What | When | Code |
|---|---|---|
| `enchants.yml`, `selectors.yml`, `generators.yml`, `pets.yml`, `rings.yml`, `tools.yml`, `armor.yml` replaced by the new versions | first start (version bump; the old file is kept as `<name>-old.yml`) | `ConfigFile.loadVersioned` |
| `gameplay.yml` is **not** replaced (it holds your mine/farm/pond regions). The new `prestige.curve`, `prestige.slots`, `active-only` and `enchant-xp-scale` values come from the jar's defaults until you copy them in | always | `GameplaySettings`, `CurveConfig` |
| `store.yml` is **not** replaced (prices). `multi-stacking` defaults to `ADD` when missing | always | `Store` |
| Enchant refund: only the 33 old enchant ids that now have a **new** definition (`enchants.yml migration.refund-ids`, e.g. Token Greed, Explosive, Jackpot) are refunded in Tokens **at the price the player paid** (old formula, `migration.old-prices`) and cleared. The other 100 old enchants are back as **classic** enchants with the same id: players keep their levels and prestige stars | once per player, on join | `EnchantRegistry.migrateEconomy` |
| Generator slots: prestige slots are recomputed with the new curve (`genSlotsMax - oldRule(P) + newRule(P)`); slots from crates, milestones and ranks are kept | once per player, on join (same flag) | `PlayerListener.onJoin` |
| Levels: a saved level above the new band size (25) is clamped; extra XP is kept | on the next XP gain | `Leveling.levelUp` |
| Player data gets `economy.version: 25` and `generators.overclock: 0` | on save | `DataManager` |

The migration flag is `economy.version` in each player file. Players who never had enchants just get the flag.

## Mid-season deployment: consequences

* **Refunds can be large.** Old prices went up to 1e15+ Tokens per level; refunding the 33 redefined enchants lets a
  long-time player buy most of the new enchant list at once. That is intended (nobody loses what they paid) but it is a power spike.
* **Generators above the new prestige gate keep producing** but cannot be bought, upgraded or re-placed until the
  owner reaches the tier's prestige. Picking one up and putting it back will be refused.
* **Generator slots shrink** for high-prestige players (P30,000: 10,000 old slots → ~600 new). Generators already
  placed stay and keep producing; the owner just can't add more until they are under the limit. If that is
  unacceptable, raise `prestige.slots.coefficient` for the rest of the season.
* **Prestige numbers stay.** The new curve prices the *next* prestige from where the player is; nobody loses a prestige.
* **Paid products** are all kept: ranks, gamepasses, pet slots, AFK upgrades, perks, boosters. Two paid perks are
  weaker than before and should be announced:
  * Rank and gamepass multipliers now **add** inside the store family (Leviathan x3 + 2x Money = x4 Money, was x6).
    Set `multi-stacking: MULTIPLY` in `store.yml` to restore the old behaviour.
  * Pet slots beyond the 4th count at 50% and beyond the 8th at 25% (`pets.yml settings.slot-weights`). Set
    `slot-weights: []` to make every slot count fully again.
  * AFK pads still pay and roll procs (including the Credit AFK upgrades), but Momentum and CHARGE meters only build
    from active play (`gameplay.yml active-only`).

## Seasonal reset checklist

1. Stop the server, back up `plugins/AbyssalGens/` (player data, islands, configs).
2. Deploy the new jar. Start once so the versioned configs are replaced (old copies are saved as `*-old.yml`).
3. In `gameplay.yml`, replace the whole `prestige:` section with the one from this repository's
   `src/main/resources/gameplay.yml` (keep your `regions:`), set `enchant-xp-scale: 1`, add the `active-only:` block.
4. Run your normal wipe (`/wipe`): it resets prestige, enchants, Overclock, gens and balances, keeps ranks and Credits.
5. Optional: re-run the simulation against your edited configs (`gradlew simulate`) and compare with
   `docs/ECONOMY_SIMULATION.md` before opening the season.

## Rolling back

* Restore the `*-old.yml` files and the old jar. Player files keep `economy.version` and `generators.overclock`,
  which the old jar ignores. **Refunded Tokens stay refunded**: the old jar will not re-create the cleared enchant
  levels, so a rollback after players joined should be a restore from backup.

## Config reference (new keys)

| File | Key | Default | Meaning |
|---|---|---|---|
| gameplay.yml | `prestige.levels-per-prestige` | 25 | levels in one prestige band |
| gameplay.yml | `prestige.curve.scale / knots / powers / base / power-offset` | see file | the prestige cost curve |
| gameplay.yml | `prestige.slots.mode / coefficient / exponent` | POWER, 2, 0.55 | slots = 2 x P^0.55 |
| gameplay.yml | `active-only.momentum / charge` | true | AFK pads don't build Momentum / CHARGE meters |
| gameplay.yml | `enchant-xp-scale` | 1 | was 0.1 |
| generators.yml | `prestige-locks` | true | was false |
| generators.yml | `overclock.*` | see file | Generator Overclock |
| enchants.yml | `proc-boost-cap` | 2.0 | boosts can at most double an enchant's own max chance |
| enchants.yml | `feedback.*` | see file | jackpot broadcasts, event titles, milestone messages |
| enchants.yml | `migration.version / refund-ids / old-prices` | 25 | one-time refund of the redefined ids |
| pets.yml | `settings.slot-weights` | [1,1,1,1,.5,.5,.5,.5,.25] | weight of the k-th best pet |
| store.yml | `multi-stacking` | ADD | rank + gamepass bonuses add |

New player toggles (`/toggles`): **Jackpot Announcements**, **Enchant Event Titles**.
New command: `/gens overclock [max]` (also a button in `/gens`).

## Testing done

* `gradlew build` compiles the plugin and runs 30 unit tests (cost curves, bulk prestige vs brute force, enchant
  formulas, slot/overclock maths, number safety, config validation, a seeded simulation smoke test).
* The migration paths were reviewed but **not run against a real server or real player files** (no server or
  production data was accessed). Test on a copy of your data first (see the checklist).

## v25: classic enchants restored

v24 (merged first) replaced the whole old list. v25 brings every old enchant back next to the new ones:

* Same id, name, tier and mechanic, so players keep their levels and stars. Prestige gates, prices and powers were
  rebalanced for the new economy (`sim/src/com/abyssalgens/sim/Classic.java`, see the enchants.yml header).
* The enchant menu shows up to 14 enchants per tier (7 + 7) instead of 10. If you use the textured GUI skin, its
  background may only frame 10 slots; check it in game.
* A server that already ran the v24 migration (players with `economy.version: 24`) has already refunded and cleared
  every old enchant; v25 sets those players to 25 without refunding again. Their classic enchants start at level 0.
* Classic Overload enchants work again (one extra roll of every other proc; never itself, a jackpot or a timed effect).
