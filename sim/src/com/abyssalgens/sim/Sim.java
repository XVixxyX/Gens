package com.abyssalgens.sim;

import com.abyssalgens.util.Format;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Abyssal Gens economy simulator.
 *
 * <pre>
 *   gradlew simulate                                   (new economy, src/main/resources)
 *   gradlew simulate --args="--config sim/baseline-config --label baseline"
 *   options: --config DIR  --label NAME  --out DIR  --seeds N  --days D  --only id,id  --sensitivity
 * </pre>
 * Every run is seeded (seed = 1000 + index), so results are reproducible. Writes sim/results/LABEL/summary.md and one
 * hourly CSV per archetype (the median seed).
 */
public final class Sim {

    static final int[] DAYS = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14};
    static final long[] TARGET_ACTIVE = {100, 500, 1500, 3000, 5000, 8000, 12000, 20000, 30000, 45000, 60000, 80000, 110000, 150000};
    static final long[] TARGET_COMP = {500, 2000, 5000, 12000, 25000, 50000, 85000, 125000, 190000, 280000, 400000, 550000, 750000, 1000000};

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("classic")) { Classic.main(Arrays.copyOfRange(args, 1, args.length)); return; }
        if (args.length > 0 && args[0].equals("catalog")) { Catalog.main(Arrays.copyOfRange(args, 1, args.length)); return; }
        if (args.length > 0 && args[0].equals("fit")) { Fit.main(Arrays.copyOfRange(args, 1, args.length)); return; }
        if (args.length > 0 && args[0].equals("calibrate")) { Calibrate.main(Arrays.copyOfRange(args, 1, args.length)); return; }
        if (args.length > 0 && args[0].equals("respread")) { Respread.main(Arrays.copyOfRange(args, 1, args.length)); return; }
        String config = "src/main/resources", label = "new", out = "sim/results", only = null;
        int seeds = 3;
        double days = 14;
        boolean sensitivity = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--config" -> config = args[++i];
                case "--label" -> label = args[++i];
                case "--out" -> out = args[++i];
                case "--seeds" -> seeds = Integer.parseInt(args[++i]);
                case "--days" -> days = Double.parseDouble(args[++i]);
                case "--only" -> only = args[++i];
                case "--sensitivity" -> sensitivity = true;
                default -> { }
            }
        }
        Cfg cfg = new Cfg(new File(config));
        File dir = new File(out, label);
        dir.mkdirs();
        long start = System.currentTimeMillis();
        Map<Archetype, List<Run>> runs = new LinkedHashMap<>();
        for (Archetype a : Archetype.all()) {
            if (only != null && !Arrays.asList(only.split(",")).contains(a.id())) continue;
            List<Run> list = new ArrayList<>();
            for (int s = 0; s < seeds; s++) {
                Run r = new Run(cfg, a, 1000 + s, days, 1);
                r.run();
                list.add(r);
            }
            list.sort((x, y) -> Double.compare(x.pl.prestige, y.pl.prestige));
            runs.put(a, list);
            System.out.println(label + " " + a.id() + ": P" + Format.full(list.get(list.size() / 2).pl.prestige)
                    + " after " + days + " days (" + (System.currentTimeMillis() - start) / 1000 + "s)");
        }
        Map<Double, Run> sens = new LinkedHashMap<>();
        if (sensitivity) {
            Archetype comp = Archetype.all().stream().filter(a -> a.id().equals("competitive")).findFirst().orElseThrow();
            for (double k : new double[]{1, 2, 3, 5}) {
                Run r = new Run(cfg, comp, 1000, days, k);
                r.run();
                sens.put(k, r);
                System.out.println(label + " sensitivity x" + k + ": P" + Format.full(r.pl.prestige));
            }
        }
        write(dir, label, cfg, runs, sens, days);
    }

    private static void write(File dir, String label, Cfg cfg, Map<Archetype, List<Run>> runs, Map<Double, Run> sens, double days) throws IOException {
        for (Map.Entry<Archetype, List<Run>> e : runs.entrySet()) {
            Run med = e.getValue().get(e.getValue().size() / 2);
            try (PrintWriter w = new PrintWriter(new File(dir, "hourly_" + e.getKey().id() + ".csv"), StandardCharsets.UTF_8)) {
                w.println(String.join(",", Run.HOURLY_COLUMNS));
                for (double[] row : med.hourly) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < row.length; i++) {
                        if (i > 0) sb.append(',');
                        sb.append(String.format(Locale.ROOT, "%.6g", row[i]));
                    }
                    w.println(sb);
                }
            }
        }
        try (PrintWriter w = new PrintWriter(new File(dir, "summary.md"), StandardCharsets.UTF_8)) {
            w.println("# Simulation: " + label);
            w.println();
            w.println("Config: `" + cfg.dir.getPath().replace('\\', '/') + "` (" + (cfg.legacy ? "original prestige formulas" : "new prestige curve")
                    + "). " + runs.values().iterator().next().size() + " seeds per archetype, median shown (min - max in brackets).");
            w.println();
            w.println("## Prestige at the end of each day");
            w.println();
            StringBuilder head = new StringBuilder("| Archetype |");
            StringBuilder sep = new StringBuilder("|---|");
            for (int d : DAYS) if (d <= days) { head.append(" D").append(d).append(" |"); sep.append("---:|"); }
            w.println(head);
            w.println(sep);
            for (Map.Entry<Archetype, List<Run>> e : runs.entrySet()) {
                StringBuilder row = new StringBuilder("| " + e.getKey().label() + " |");
                for (int d : DAYS) {
                    if (d > days) continue;
                    List<Run> l = e.getValue();
                    double med = l.get(l.size() / 2).prestigeAtDay(d), lo = l.get(0).prestigeAtDay(d), hi = l.get(l.size() - 1).prestigeAtDay(d);
                    row.append(' ').append(Format.compact(med));
                    if (l.size() > 1 && hi > lo) row.append(" <sub>(").append(Format.compact(lo)).append("-").append(Format.compact(hi)).append(")</sub>");
                    row.append(" |");
                }
                w.println(row);
            }
            StringBuilder t1 = new StringBuilder("| *Target: active* |"), t2 = new StringBuilder("| *Target: competitive* |");
            for (int i = 0; i < DAYS.length; i++) if (DAYS[i] <= days) {
                t1.append(' ').append(Format.compact(TARGET_ACTIVE[i])).append(" |");
                t2.append(' ').append(Format.compact(TARGET_COMP[i])).append(" |");
            }
            w.println(t1);
            w.println(t2);
            w.println();

            w.println("## Prestiges per minute while online (median seed, average over the day)");
            w.println();
            w.println(head);
            w.println(sep);
            for (Map.Entry<Archetype, List<Run>> e : runs.entrySet()) {
                Run r = e.getValue().get(e.getValue().size() / 2);
                double online = (r.a.activeHours() + r.a.afkHours()) * 60;
                StringBuilder row = new StringBuilder("| " + e.getKey().id() + " |");
                for (int d : DAYS) {
                    if (d > days) continue;
                    double gained = r.prestigeAtDay(d) - r.prestigeAtDay(d - 1);
                    row.append(' ').append(Format.compact(gained / Math.max(1, online))).append(" |");
                }
                w.println(row);
            }
            w.println();

            w.println("## Combined multipliers (median seed)");
            w.println();
            w.println("| Archetype | Day | Money | Tokens | XP | Pearls | Gens owned / slots | Best gen tier | Overclock | Enchant levels | Pet multi | Armor lv |");
            w.println("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|");
            for (Map.Entry<Archetype, List<Run>> e : runs.entrySet()) {
                Run r = e.getValue().get(e.getValue().size() / 2);
                for (int d : new int[]{1, 3, 7, 14}) {
                    if (d > days) continue;
                    double[] h = r.hourly.get(Math.min(r.hourly.size() - 1, d * 24));
                    w.println("| " + e.getKey().id() + " | " + d + " | x" + Format.compact(h[7]) + " | x" + Format.compact(h[8]) + " | x"
                            + Format.compact(h[9]) + " | x" + Format.compact(h[10]) + " | " + Format.full(h[11]) + " / " + Format.full(h[12])
                            + " | " + Format.full(h[13]) + " | " + Format.full(h[14]) + " | " + Format.full(h[15]) + " | x" + Format.compact(h[17])
                            + " | " + Format.full(h[18]) + " |");
                }
            }
            w.println();

            w.println("## Where prestige currencies came from (median seed; Money, Tokens and XP weighted equally)");
            w.println();
            w.println("| Archetype | Mining | Farming | Fishing* | Generators | AFK pads |");
            w.println("|---|---:|---:|---:|---:|---:|");
            for (Map.Entry<Archetype, List<Run>> e : runs.entrySet()) {
                Run r = e.getValue().get(e.getValue().size() / 2);
                double[] sh = r.sourceShares();
                w.println("| " + e.getKey().id() + " | " + pct(sh[0]) + " | " + pct(sh[1]) + " | "
                        + pct(sh[2]) + " | " + pct(sh[3]) + " | " + pct(sh[4]) + " |");
            }
            w.println();
            w.println("*Fishing pays Pearls (pets, island upgrades) and, with Sunken Chest, some Tokens. Money only comes from generators, so generators are always at least a third.");
            w.println();

            w.println("## Final multiplier breakdown, Tokens (median seed)");
            w.println();
            boolean header = false;
            for (Map.Entry<Archetype, List<Run>> e : runs.entrySet()) {
                Run r = e.getValue().get(e.getValue().size() / 2);
                Map<String, Double> b = r.m.breakdown(r.pl, Model.TOKENS);
                if (!header) {
                    w.println("| Archetype | " + String.join(" | ", b.keySet()) + " |");
                    w.println("|---|" + "---:|".repeat(b.size()));
                    header = true;
                }
                StringBuilder row = new StringBuilder("| " + e.getKey().id() + " |");
                for (double v : b.values()) row.append(" x").append(Format.compact(v)).append(" |");
                w.println(row);
            }
            w.println();

            w.println("## Pacing: online time between meaningful moments (new ore / gen tier unlocked, or an upgrade worth +2% prestige rate)");
            w.println();
            w.println("| Archetype | Moments | Median gap | 90th percentile gap | Longest gap | Purchases |");
            w.println("|---|---:|---:|---:|---:|---:|");
            for (Map.Entry<Archetype, List<Run>> e : runs.entrySet()) {
                Run r = e.getValue().get(e.getValue().size() / 2);
                List<Double> g = new ArrayList<>(r.gaps);
                g.sort(Double::compare);
                String medGap = g.isEmpty() ? "-" : time(g.get(g.size() / 2));
                String p90 = g.isEmpty() ? "-" : time(g.get((int) (g.size() * 0.9)));
                String max = g.isEmpty() ? "-" : time(g.get(g.size() - 1));
                w.println("| " + e.getKey().id() + " | " + g.size() + " | " + medGap + " | " + p90 + " | " + max + " | " + r.pl.purchases + " |");
            }
            w.println();

            w.println("## When systems run out (median seed, days)");
            w.println();
            for (Map.Entry<Archetype, List<Run>> e : runs.entrySet()) {
                Run r = e.getValue().get(e.getValue().size() / 2);
                StringBuilder sb = new StringBuilder("- **" + e.getKey().id() + "**: ");
                if (r.exhausted.isEmpty()) sb.append("nothing exhausted");
                boolean first = true;
                for (Map.Entry<String, Double> x : r.exhausted.entrySet()) {
                    if (!first) sb.append("; ");
                    sb.append(x.getKey()).append(" d").append(String.format(Locale.ROOT, "%.1f", x.getValue() / 86400));
                    first = false;
                }
                w.println(sb);
            }
            w.println();

            // which enchants the simulated players actually invested in (decision space check)
            w.println("## Enchant levels at the end of the season (median seed)");
            w.println();
            List<Archetype> shown = new ArrayList<>();
            for (Archetype a : runs.keySet()) if (a.id().equals("regular") || a.id().equals("competitive") || a.id().equals("optimized")) shown.add(a);
            StringBuilder eh = new StringBuilder("| Enchant | Max |"), es = new StringBuilder("|---|---:|");
            for (Archetype a : shown) { eh.append(' ').append(a.id()).append(" |"); es.append("---:|"); }
            w.println(eh);
            w.println(es);
            for (String mode : Cfg.MODES) for (Cfg.Ench e : cfg.enchants.get(mode)) {
                StringBuilder row = new StringBuilder("| " + mode + " " + e.name() + " | " + e.max() + " |");
                for (Archetype a : shown) {
                    Run r = runs.get(a).get(runs.get(a).size() / 2);
                    int stars = r.pl.enchPrestige.getOrDefault(e.id(), 0);
                    row.append(' ').append(r.pl.lvl(e.id())).append(stars > 0 ? " ★" + stars : "").append(" |");
                }
                w.println(row);
            }
            w.println();

            if (!sens.isEmpty()) {
                w.println("## Sensitivity: competitive player whose active play is k times more efficient");
                w.println();
                w.println("| k | D1 | D3 | D7 | D14 |");
                w.println("|---:|---:|---:|---:|---:|");
                for (Map.Entry<Double, Run> e : sens.entrySet()) {
                    Run r = e.getValue();
                    w.println("| x" + Format.compact(e.getKey()) + " | " + Format.compact(r.prestigeAtDay(1)) + " | " + Format.compact(r.prestigeAtDay(3))
                            + " | " + Format.compact(r.prestigeAtDay(7)) + " | " + Format.compact(r.prestigeAtDay(Math.min(14, (int) days))) + " |");
                }
                w.println();
            }
        }
    }

    private static String pct(double v) {
        return String.format(Locale.ROOT, "%.0f%%", v * 100);
    }

    private static String time(double seconds) {
        if (seconds < 120) return Math.round(seconds) + "s";
        if (seconds < 7200) return Math.round(seconds / 60) + "m";
        return String.format(Locale.ROOT, "%.1fh", seconds / 3600);
    }
}
