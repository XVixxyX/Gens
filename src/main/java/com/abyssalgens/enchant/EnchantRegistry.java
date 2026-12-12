package com.abyssalgens.enchant;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.tool.ToolMode;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Loads enchants.yml. (Perks live in com.abyssalgens.perk.) */
public final class EnchantRegistry {

    public static final int TIERS = 5;
    public static final int PER_TIER = 14;
    /** The "Keys" tab: Key Finder enchants live here (tier 6). */
    public static final int KEYS_TIER = 6;

    private final AbyssalGens plugin;
    private final ConfigFile enchantFile;
    private final Map<ToolMode, List<Enchant>> enchants = new EnumMap<>(ToolMode.class);
    private final Map<String, Enchant> enchantById = new HashMap<>();
    private final Map<ToolMode, Enchant> momentum = new EnumMap<>(ToolMode.class);
    private double maxProcChance = 2.5;
    private double momentumResetMinutes = 5;
    /** Economy overhaul: proc-chance boosts can multiply an enchant's own cap by at most this. */
    private double boostCap = 2;
    /** Economy overhaul: old enchant prices (id -> {cost, inc}) for the one-time v24 refund. */
    private final Map<String, double[]> oldPrices = new HashMap<>();
    private int migrationVersion = 0;
    /** Ids refunded by the migration (their id has a new definition). Empty = refund every old enchant. */
    private final java.util.Set<String> refundIds = new java.util.HashSet<>();
    private org.bukkit.configuration.ConfigurationSection feedback;

    public EnchantRegistry(AbyssalGens plugin) {
        this.plugin = plugin;
        this.enchantFile = new ConfigFile(plugin, "enchants.yml");
    }

    public void load() {
        enchants.clear();
        enchantById.clear();
        momentum.clear();
        YamlConfiguration enchantYaml = enchantFile.loadVersioned();
        maxProcChance = Math.max(0, enchantYaml.getDouble("max-proc-chance", 2.5));
        momentumResetMinutes = Math.max(0.1, enchantYaml.getDouble("momentum-reset-minutes", 5));
        boostCap = Math.max(1, enchantYaml.getDouble("proc-boost-cap", 2));
        feedback = enchantYaml.getConfigurationSection("feedback");
        oldPrices.clear();
        migrationVersion = enchantYaml.getInt("migration.version", 0);
        refundIds.clear();
        refundIds.addAll(enchantYaml.getStringList("migration.refund-ids"));
        for (Map<?, ?> m : enchantYaml.getMapList("migration.old-prices")) {
            String oid = str(m, "id", null);
            if (oid != null) oldPrices.put(oid, new double[]{num(m, "cost", 0), num(m, "inc", 0.02), num(m, "max", 1000)});
        }

        for (ToolMode mode : ToolMode.values()) {
            List<Enchant> list = new ArrayList<>();
            int[] perTier = new int[KEYS_TIER + 1];
            int index = 0;
            for (Map<?, ?> map : enchantYaml.getMapList(mode.key())) {
                String kindName = String.valueOf(map.get("kind"));
                boolean special = "MOMENTUM".equalsIgnoreCase(kindName) || "KEY_FINDER".equalsIgnoreCase(kindName);
                Enchant enchant = parseEnchant(mode, map, special ? 0 : Math.min(TIERS, index++ / PER_TIER + 1));
                if (enchant == null) continue;
                if (enchantById.containsKey(enchant.id())) {
                    plugin.getLogger().warning("Duplicate enchant id '" + enchant.id() + "' - skipped.");
                    continue;
                }
                // Momentum sits in Tier 2 (8A); keep a quick lookup for the reward engine
                if (enchant.kind() == EnchantKind.MOMENTUM) momentum.put(mode, enchant);
                if (enchant.tier() > 0 && perTier[enchant.tier()] >= PER_TIER) {
                    plugin.getLogger().warning("Tier " + enchant.tier() + " of " + mode.key() + " already has "
                            + PER_TIER + " enchants - '" + enchant.id() + "' skipped.");
                    continue;
                }
                perTier[enchant.tier()]++;
                list.add(enchant);
                enchantById.put(enchant.id(), enchant);
            }
            // 14A: inside a tier, enchants are sorted by kind so every tier of every tool looks the same
            list.sort(java.util.Comparator.comparingInt(Enchant::tier).thenComparingInt(EnchantRegistry::slotRank));
            enchants.put(mode, Collections.unmodifiableList(list));
        }
        plugin.getLogger().info("Loaded " + enchantById.size() + " enchants.");
    }

    /** 20A: the potion-effect enchants that were removed: id -> {level 1 price, inc}. */
    private static final Map<String, double[]> RETIRED = Map.of(
            "haste", new double[]{2500, 1.5},
            "swiftness", new double[]{2500, 1.0},
            "fleet_foot", new double[]{2500, 1.0},
            "spring_step", new double[]{530000, 1.0},
            "dolphins_grace", new double[]{53000, 0.02},
            "conduit_core", new double[]{2.0E16, 0.02},
            "conduit_blessing", new double[]{7.3E15, 0.02});

    /**
     * 20A: takes away levels of the removed potion-effect enchants and pays back the Tokens they cost.
     * Returns the Tokens paid back (0 if the player had none of them).
     */
    public double refundRetired(com.abyssalgens.data.PlayerData data) {
        double refund = 0;
        for (Map.Entry<String, double[]> e : RETIRED.entrySet()) {
            if (enchantById.containsKey(e.getKey())) continue; // still in someone's custom enchants.yml
            int level = data.enchant(e.getKey());
            if (level <= 0) continue;
            double cost = e.getValue()[0], inc = e.getValue()[1];
            refund += cost * level + cost * inc * (level * (level - 1) / 2.0);
            data.enchant(e.getKey(), 0);
        }
        // set(), not add(): a refund isn't "earned" (island top)
        if (refund > 0) data.set(com.abyssalgens.currency.Currency.TOKENS, data.get(com.abyssalgens.currency.Currency.TOKENS) + refund);
        return refund;
    }

    /**
     * Economy overhaul (enchants.yml migration.version): the old enchant ids that now have a NEW definition
     * (migration.refund-ids) are refunded at the price the player paid (the old arithmetic formula from
     * migration.old-prices, stars at 4^N x the full cost) and cleared. Every other old enchant came back as a
     * "classic" enchant with the same id (v25), so its levels and stars are kept. An empty refund-ids list refunds
     * every old enchant (the v24 behaviour). Runs once per player. Returns the Tokens refunded (0 if there was nothing
     * to refund, -1 if the player was already migrated).
     */
    public double migrateEconomy(com.abyssalgens.data.PlayerData data) {
        if (migrationVersion <= 0 || data.economyVersion() >= migrationVersion) return -1;
        double refund = 0;
        // every id with levels or prestige stars (a prestiged enchant can be back at level 0)
        java.util.Set<String> ids = new java.util.HashSet<>(data.enchants().keySet());
        ids.addAll(data.enchantPrestiges().keySet());
        for (String id : ids) {
            boolean kept = !refundIds.isEmpty() && !refundIds.contains(id) && enchantById.containsKey(id);
            if (kept) continue;
            double[] old = oldPrices.get(id);
            int level = data.enchant(id);
            if (old != null && level > 0) refund += oldCost(old, 0, level);
            int stars = data.enchantPrestige(id);
            if (old != null && stars > 0) {
                double full = oldCost(old, 0, (int) old[2]);
                for (int s = 1; s <= Math.min(5, stars); s++) refund += full * Math.pow(4, s);
            }
            data.enchant(id, 0);
            data.enchantPrestige(id, 0);
        }
        data.economyVersion(migrationVersion);
        refund = com.abyssalgens.economy.Num.amount(refund);
        // set(), not add(): a refund isn't "earned" (island top)
        if (refund > 0) data.set(com.abyssalgens.currency.Currency.TOKENS, data.get(com.abyssalgens.currency.Currency.TOKENS) + refund);
        return refund;
    }

    /** Old arithmetic price of levels from+1 .. from+count: cost x count + cost x inc x steps. */
    private static double oldCost(double[] old, int from, int count) {
        double steps = (double) count * from + (double) count * (count - 1) / 2.0;
        return old[0] * count + old[0] * old[1] * steps;
    }

    public int migrationVersion() { return migrationVersion; }

    public List<Enchant> enchants(ToolMode mode) { return enchants.getOrDefault(mode, List.of()); }

    /** The enchants of one tier, in file order (at most 8). */
    public List<Enchant> enchants(ToolMode mode, int tier) {
        List<Enchant> out = new ArrayList<>();
        for (Enchant e : enchants(mode)) if (e.tier() == tier) out.add(e);
        return out;
    }
    public Enchant enchant(String id) { return enchantById.get(id); }
    /** The Momentum enchant of this tool, or null. */
    public Enchant momentum(ToolMode mode) { return momentum.get(mode); }
    public double maxProcChance() { return maxProcChance; }
    public double boostCap() { return boostCap; }
    /** enchants.yml feedback.KEY (true if missing). */
    public boolean feedback(String key) { return feedback == null || feedback.getBoolean(key, true); }
    public double feedbackNumber(String key, double def) { return feedback == null ? def : feedback.getDouble(key, def); }
    public double momentumResetMinutes() { return momentumResetMinutes; }

    /** Menu order inside a tier: boosts, bonus procs, area procs, multipliers, then the rest. Key Finder last. */
    private static int slotRank(Enchant e) {
        return switch (e.kind()) {
            case BOOST, LUCK -> 0;
            case PROC_BONUS -> e.reward() == com.abyssalgens.currency.Reward.CREDITS ? 2 : 1;
            case EXPLOSION, MULTI_CATCH -> 3;
            case LAYER, CHAIN -> 4;
            case MULTIPLIER, JACKPOT -> 5;
            case DISCOVERY -> 2;
            case OVERCHARGE, CHARGE -> 7;
            case ECHO, AMPLIFY -> 8;
            case LURE -> 6;
            case OVERLOAD, CHARITY, DISCOUNT -> 8;
            case MOMENTUM -> 9;
            case KEY_FINDER -> 10;
        };
    }

    // ------------------------------------------------------------------

    private Enchant parseEnchant(ToolMode mode, Map<?, ?> map, int defaultTier) {
        String id = str(map, "id", null);
        EnchantKind kind;
        try {
            kind = EnchantKind.valueOf(str(map, "kind", "").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Enchant '" + id + "' has an unknown kind: " + map.get("kind"));
            return null;
        }
        if (id == null) return null;

        Reward reward = Reward.parse(str(map, "reward", null));
        if ((kind == EnchantKind.BOOST || kind == EnchantKind.PROC_BONUS || kind == EnchantKind.MOMENTUM) && reward == null) {
            plugin.getLogger().warning("Enchant '" + id + "' needs a reward.");
            return null;
        }
        Material icon = Material.matchMaterial(str(map, "icon", ""));
        if (icon == null) icon = EnchantIcons.get(id);
        if (icon == null) icon = defaultIcon(kind, reward);

        // 14A: Momentum has its own button (tier 0); Key Finders sit inside the tiers (old files: Keys tab)
        // Momentum now sits in Tier 1's free 9th spot (no longer its own button at the bottom)
        int tier = kind == EnchantKind.MOMENTUM ? 1
                : kind == EnchantKind.KEY_FINDER ? (map.get("tier") instanceof Number n ? Math.max(1, Math.min(TIERS, n.intValue())) : KEYS_TIER)
                : Math.max(1, Math.min(TIERS, (int) num(map, "tier", defaultTier)));
        // no proc can ever go over max-proc-chance (2.5%)
        double cap = Math.min(maxProcChance, num(map, "cap", maxProcChance));
        // economy overhaul: mechanic fields and milestones
        java.util.List<com.abyssalgens.economy.Milestone> milestones = new ArrayList<>();
        if (map.get("milestones") instanceof List<?> list) {
            for (Object o : list) {
                if (!(o instanceof Map<?, ?> mm)) continue;
                var effect = com.abyssalgens.economy.Milestone.Effect.parse(str(mm, "effect", ""));
                if (effect == null) {
                    plugin.getLogger().warning("Enchant '" + id + "' has a milestone with an unknown effect: " + mm.get("effect"));
                    continue;
                }
                milestones.add(new com.abyssalgens.economy.Milestone((int) num(mm, "level", 1), effect, num(mm, "value", 1), str(mm, "name", "Milestone")));
            }
        }
        Map<String, Integer> keys = new HashMap<>();
        if (map.get("keys") instanceof Map<?, ?> km) {
            for (Map.Entry<?, ?> e : km.entrySet()) if (e.getValue() instanceof Number n) keys.put(String.valueOf(e.getKey()), n.intValue());
        }
        Enchant.Mechanics mech = new Enchant.Mechanics(num(map, "growth", 0), num(map, "radius", 0), (int) num(map, "links", 0),
                num(map, "spread", 0), num(map, "duration", 0), num(map, "actions", 0), num(map, "threshold", 0),
                num(map, "charge", 0), num(map, "proc-boost", 1), str(map, "target", null), num(map, "pity", 0),
                num(map, "pity-max", 1), keys, milestones);
        return new Enchant(id, str(map, "name", id), mode, tier, kind, reward,
                (int) num(map, "max", 1000), num(map, "cost", 100), num(map, "inc", 0.02),
                num(map, "value", 0), num(map, "chance", 0), cap, num(map, "power", 1),
                Boolean.TRUE.equals(map.get("flat")), (int) num(map, "prestige", 0), icon,
                str(map, "key", null), str(map, "type", null), str(map, "desc", null),
                str(map, "symbol", EnchantSymbols.get(id, kind)), mech);
    }

    private static Material defaultIcon(EnchantKind kind, Reward reward) {
        if (reward != null && kind == EnchantKind.BOOST) {
            return switch (reward) {
                case TOKENS -> Material.PRISMARINE_CRYSTALS;
                case MONEY -> Material.GOLD_INGOT;
                case PEARLS -> Material.ENDER_PEARL;
                case SHARDS -> Material.QUARTZ;
                case CREDITS -> Material.NETHER_STAR;
                case XP -> Material.EXPERIENCE_BOTTLE;
            };
        }
        if (reward != null && kind == EnchantKind.PROC_BONUS) {
            return switch (reward) {
                case TOKENS -> Material.AMETHYST_SHARD;
                case MONEY -> Material.GOLD_NUGGET;
                case PEARLS -> Material.AMETHYST_CLUSTER;
                case SHARDS -> Material.ECHO_SHARD;
                case CREDITS -> Material.NETHER_STAR;
                case XP -> Material.LAPIS_LAZULI;
            };
        }
        return kind.defaultIcon();
    }

    private static String str(Map<?, ?> map, String key, String fallback) {
        Object value = map.get(key);
        return value != null ? String.valueOf(value) : fallback;
    }

    private static double num(Map<?, ?> map, String key, double fallback) {
        return map.get(key) instanceof Number n ? n.doubleValue() : fallback;
    }
}
