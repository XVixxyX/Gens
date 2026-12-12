package com.abyssalgens.economy;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Economy overhaul: reads gameplay.yml {@code prestige:} into a {@link PrestigeCurve}. Shared by the plugin and the
 * simulator so both price prestige from the same file the same way.
 *
 * <pre>
 * prestige:
 *   levels-per-prestige: 25
 *   level-growth: 2
 *   curve:
 *     scale: 10
 *     knots:  [0, 100, 1000, ...]       one prestige at P costs base x (1 + P/scale)^power, power per segment
 *     powers: [2.1, 2.4, ...]
 *     base: {money: 2000, tokens: 1500, xp: 600}
 *     # or, instead of knots/powers/base: money/tokens/xp: [{base, scale, power, ladder ...}, ...] (sums of terms)
 * </pre>
 */
public final class CurveConfig {

    private CurveConfig() {}

    /** Default shape if gameplay.yml has no curve (the shipped values). */
    public static final double[] DEFAULT_KNOTS = {0, 100, 300, 1000, 3000, 10000, 30000, 100000, 300000, 1000000};
    public static final double[] DEFAULT_POWERS = {4.25, 4.79, 4.10, 3.91, 3.85, 3.82, 3.89, 4.07, 4.11, 4.11};

    public static PrestigeCurve parse(ConfigurationSection prestige) {
        int levels = prestige == null ? 25 : prestige.getInt("levels-per-prestige", 25);
        double growth = prestige == null ? 2 : prestige.getDouble("level-growth", 2);
        long max = prestige == null ? 0 : prestige.getLong("max", 0);
        ConfigurationSection c = prestige == null ? null : prestige.getConfigurationSection("curve");
        // tuning hooks for the simulator / fitter only (-Dcurve.powers=..., -Dcurve.money-offset=...); unset on a server
        String pw = System.getProperty("curve.powers");
        if (c == null || c.isList("knots") || !c.isList("money")) {
            double scale = val(c, "scale", 10);
            double[] knots = c == null ? DEFAULT_KNOTS : doubles(c.getDoubleList("knots"), DEFAULT_KNOTS);
            double[] powers = c == null ? DEFAULT_POWERS : doubles(c.getDoubleList("powers"), DEFAULT_POWERS);
            if (pw != null) powers = parseList(pw);
            if (powers.length != knots.length) {
                double[] fixed = new double[knots.length];
                for (int i = 0; i < knots.length; i++) fixed[i] = powers[Math.min(i, powers.length - 1)];
                powers = fixed;
            }
            double bm = val(c, "base.money", 2000);
            double bt = val(c, "base.tokens", 1500);
            double bx = val(c, "base.xp", 600);
            // money can be steeper or flatter than Tokens / XP (its income has its own ladder: generators + Overclock)
            double om = val(c, "power-offset.money", 0);
            double ot = val(c, "power-offset.tokens", 0);
            double ox = val(c, "power-offset.xp", 0);
            String off = System.getProperty("curve.money-offset");
            if (off != null) om = Double.parseDouble(off);
            return new PrestigeCurve(seg(bm, scale, knots, shift(powers, om)), seg(bt, scale, knots, shift(powers, ot)),
                    seg(bx, scale, knots, shift(powers, ox)), levels, growth, max);
        }
        return new PrestigeCurve(terms(c.getMapList("money")), terms(c.getMapList("tokens")), terms(c.getMapList("xp")),
                levels, growth, max);
    }

    private static double[] shift(double[] powers, double by) {
        double[] out = powers.clone();
        for (int i = 0; i < out.length; i++) out[i] = Math.max(-0.9, out[i] + by);
        return out;
    }

    private static CostCurve seg(double base, double scale, double[] knots, double[] powers) {
        return new CostCurve(List.of(), List.of(new CostCurve.Segments(base, scale, knots, powers)));
    }

    private static CostCurve terms(List<Map<?, ?>> list) {
        List<CostCurve.Term> out = new ArrayList<>();
        for (Map<?, ?> m : list) {
            out.add(new CostCurve.Term(num(m, "base", 0), num(m, "scale", 1), num(m, "power", 1), num(m, "ladder", 0),
                    num(m, "ladder-scale", 1), num(m, "ladder-power", 1), num(m, "ladder-cap", Double.MAX_VALUE)));
        }
        return new CostCurve(out);
    }

    private static double[] doubles(List<Double> list, double[] fallback) {
        if (list == null || list.isEmpty()) return fallback;
        double[] out = new double[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i);
        return out;
    }

    static double[] parseList(String s) {
        String[] parts = s.split(",");
        double[] out = new double[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = Double.parseDouble(parts[i].trim());
        return out;
    }

    /** A value from the file, else from the jar copy (defaults), else the fallback. */
    private static double val(ConfigurationSection c, String path, double fallback) {
        return c != null && c.contains(path) ? c.getDouble(path) : fallback;
    }

    private static double num(Map<?, ?> m, String k, double def) {
        return m.get(k) instanceof Number n ? n.doubleValue() : def;
    }
}
