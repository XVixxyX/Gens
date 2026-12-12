package com.abyssalgens.sim;

import com.abyssalgens.economy.EnchantMath;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Restores every pre-overhaul ("classic") enchant next to the new ones, rebalanced for the new economy:
 *
 *   gradlew simulate --args="classic"      (rewrites the "Classic enchants" blocks and the migration list in enchants.yml)
 *
 * <ul>
 *   <li>id, name, tier, kind, reward, max, chance, cap, inc, key, flat and description are kept, so players keep the
 *       levels they own (ids that exist in both lists use the new definition and are refunded instead);</li>
 *   <li>the prestige gate moves to the new ladder: an old gate between two old ore unlocks lands between the same two
 *       ores' new unlocks (log interpolation), so an enchant still unlocks next to the ore it was designed with;</li>
 *   <li>level 1 costs COST_SHARE x the Token cost of one prestige at that gate (old arithmetic +inc per level kept);</li>
 *   <li>power: each family (tool + kind + reward) keeps its old internal ladder but is scaled so the whole family adds
 *       TARGET expected units per action at max level (the old 24 pickaxe Token procs added 8,537 units; now 30).</li>
 * </ul>
 */
public final class Classic {

    static final double COST_SHARE = 0.3;
    /** Expected units per action at max level for a whole family of classic enchants. */
    static final Map<String, Double> TARGET = Map.of(
            "PROC_BONUS:TOKENS", 30.0, "PROC_BONUS:XP", 30.0, "PROC_BONUS:PEARLS", 30.0, "PROC_BONUS:SHARDS", 4.0,
            "EXPLOSION:", 15.0, "LAYER:", 15.0, "MULTI_CATCH:", 6.0);
    static final String START = "  # ---- Classic enchants (restored, rebalanced: sim/src/com/abyssalgens/sim/Classic.java) ----";
    static final String END = "  # ---- end of classic enchants ----";

    public static void main(String[] args) throws Exception {
        File res = new File(args.length > 0 ? args[0] : "src/main/resources");
        File oldDir = new File("sim/baseline-config");
        YamlConfiguration oldE = YamlConfiguration.loadConfiguration(new File(oldDir, "enchants.yml"));
        YamlConfiguration newE = YamlConfiguration.loadConfiguration(new File(res, "enchants.yml"));
        Cfg now = new Cfg(res);
        double[] oldOre = orePrestiges(new File(oldDir, "selectors.yml")), newOre = orePrestiges(new File(res, "selectors.yml"));

        Set<String> newIds = new HashSet<>();
        for (String mode : Cfg.MODES) for (Map<?, ?> m : newE.getMapList(mode)) {
            if (!Boolean.TRUE.equals(m.get("classic"))) newIds.add(String.valueOf(m.get("id")));
        }

        Map<String, List<String>> lines = new LinkedHashMap<>();
        List<String> overlap = new ArrayList<>();
        for (String mode : Cfg.MODES) {
            List<Map<?, ?>> old = oldE.getMapList(mode);
            // family scale factors from the old numbers
            Map<String, Double> sum = new HashMap<>();
            for (Map<?, ?> m : old) {
                String id = String.valueOf(m.get("id"));
                if (newIds.contains(id)) continue;
                String fam = family(m);
                if (!TARGET.containsKey(fam)) continue;
                sum.merge(fam, ev(m), Double::sum);
            }
            List<String> out = new ArrayList<>();
            for (Map<?, ?> m : old) {
                String id = String.valueOf(m.get("id"));
                if (newIds.contains(id)) {
                    overlap.add(id);
                    continue;
                }
                String kind = str(m, "kind");
                int gate = (int) num(m, "prestige", 0);
                long newGate = remap(gate, oldOre, newOre);
                double cost = Math.max(50, COST_SHARE * now.curve.tokenCost(newGate));
                double power = num(m, "power", 1);
                String fam = family(m);
                if (TARGET.containsKey(fam) && sum.getOrDefault(fam, 0.0) > 0) power *= target(mode, fam) / sum.get(fam);
                StringBuilder sb = new StringBuilder("  - {id: ").append(id).append(", name: \"").append(str(m, "name"))
                        .append("\", tier: ").append((int) num(m, "tier", 1)).append(", kind: ").append(kind);
                if (m.get("reward") != null) sb.append(", reward: ").append(str(m, "reward"));
                if (m.get("key") != null) sb.append(", key: ").append(str(m, "key"));
                sb.append(", max: ").append((int) num(m, "max", 1000)).append(", cost: ").append(Respread.num(cost))
                        .append(", inc: ").append(num(m, "inc", 0.02));
                if (m.get("chance") != null) sb.append(", chance: ").append(num(m, "chance", 0)).append(", cap: ").append(num(m, "cap", 2.5));
                if (m.get("value") != null) sb.append(", value: ").append(num(m, "value", 0));
                if (!kind.equals("OVERLOAD") && !kind.equals("LURE")) sb.append(", power: ").append(sig(power));
                if (Boolean.TRUE.equals(m.get("flat"))) sb.append(", flat: true");
                if (newGate > 0) sb.append(", prestige: ").append(newGate);
                if (m.get("desc") != null) sb.append(", desc: \"").append(str(m, "desc").replace("\"", "'")).append("\"");
                if (m.get("icon") != null) sb.append(", icon: ").append(str(m, "icon"));
                sb.append(", classic: true}");
                out.add(sb.toString());
            }
            lines.put(mode, out);
        }
        write(res.toPath().resolve("enchants.yml"), lines, overlap);
        System.out.println("Classic enchants restored: " + lines.values().stream().mapToInt(List::size).sum()
                + " (refunded instead, defined by the new list: " + overlap.size() + ")");
    }

    /** The hoe's Token procs are a side income (Token Seedling pays ~1 unit): their family gets 6, not 30. */
    static double target(String mode, String fam) {
        if (mode.equals("hoe") && fam.equals("PROC_BONUS:TOKENS")) return 6;
        return TARGET.get(fam);
    }

    /** The old 1-based EXPLOSION/LAYER/MULTI_CATCH power is units; PROC_BONUS power is units of its reward. */
    static String family(Map<?, ?> m) {
        String kind = str(m, "kind");
        if (kind.equals("PROC_BONUS")) {
            if (Boolean.TRUE.equals(m.get("flat")) || "CREDITS".equals(str(m, "reward"))) return "credits";
            return kind + ":" + str(m, "reward");
        }
        return kind + ":";
    }

    static double ev(Map<?, ?> m) {
        double chance = EnchantMath.chanceAt(num(m, "chance", 0), (int) num(m, "max", 1000), Math.min(2.5, num(m, "cap", 2.5)));
        return chance / 100 * num(m, "power", 1);
    }

    static long remap(int gate, double[] oldOre, double[] newOre) {
        if (gate <= 0) return 0;
        for (int i = 0; i + 1 < oldOre.length; i++) {
            if (gate < oldOre[i + 1]) {
                double f = (gate - oldOre[i]) / (oldOre[i + 1] - oldOre[i]);
                double a = Math.max(1, newOre[i]), b = newOre[i + 1];
                return Respread.nice(a * Math.pow(b / a, f));
            }
        }
        return Respread.nice(newOre[newOre.length - 1] * gate / oldOre[oldOre.length - 1]);
    }

    static double[] orePrestiges(File selectors) {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(selectors);
        var s = y.getConfigurationSection("ore");
        List<Double> out = new ArrayList<>();
        for (String id : s.getKeys(false)) out.add((double) s.getInt(id + ".prestige"));
        out.sort(Double::compare);
        double[] a = new double[out.size()];
        for (int i = 0; i < a.length; i++) a[i] = out.get(i);
        return a;
    }

    static void write(Path file, Map<String, List<String>> classic, List<String> refund) throws Exception {
        List<String> in = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<String> out = new ArrayList<>();
        boolean skipping = false, skipRefund = false;
        String section = null;
        for (int i = 0; i < in.size(); i++) {
            String line = in.get(i);
            if (line.equals(START)) { skipping = true; continue; }
            if (skipping) { if (line.equals(END)) skipping = false; continue; }
            if (skipRefund) {
                if (line.startsWith("    - ")) continue;
                skipRefund = false;
            }
            if (line.startsWith("  refund-ids:")) { skipRefund = true; continue; }
            if (line.matches("^(pickaxe|hoe|rod):\\s*$")) section = line.replace(":", "").trim();
            // insert the classic block at the end of each tool section (before the next top-level key / blank + key)
            boolean sectionEnds = section != null && classic.containsKey(section)
                    && (i + 1 >= in.size() || (!in.get(i + 1).startsWith(" ") && !in.get(i + 1).isBlank())
                        || (in.get(i + 1).isBlank() && i + 2 < in.size() && !in.get(i + 2).startsWith(" ")));
            out.add(line);
            if (sectionEnds && !line.isBlank()) {
                out.add(START);
                out.addAll(classic.get(section));
                out.add(END);
                section = null;
            }
            if (line.startsWith("  version: ") && out.size() > 1 && out.get(out.size() - 2).startsWith("migration:")) {
                out.add("  # only these enchants are refunded and cleared (their id now has a new definition); every other old");
                out.add("  # enchant came back as a classic enchant and players keep its levels");
                out.add("  refund-ids:");
                for (String id : refund) out.add("    - " + id);
            }
        }
        Files.write(file, out, StandardCharsets.UTF_8);
    }

    static String sig(double v) {
        if (v == 0) return "0";
        double mag = Math.pow(10, Math.floor(Math.log10(Math.abs(v))) - 2);
        double r = Math.round(v / mag) * mag;
        String s = String.format(Locale.ROOT, "%.6f", r).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }

    static String str(Map<?, ?> m, String k) {
        Object v = m.get(k);
        return v == null ? null : String.valueOf(v);
    }

    static double num(Map<?, ?> m, String k, double def) {
        return m.get(k) instanceof Number n ? n.doubleValue() : def;
    }
}
