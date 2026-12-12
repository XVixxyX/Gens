package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.enchant.EnchantRegistry;
import com.abyssalgens.gameplay.RewardEngine;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The Omnitool menu. Mode tabs on top, 5 tier tabs below them, the 8 enchants of the selected tier
 * in the middle, and Tool Upgrades / Attributes / Perks buttons at the bottom.
 * Left = +1, Right = +10, Shift = as many as you can afford.
 */
public final class EnchantMenu extends Menu {

    private static final int[] MODE_SLOTS = {1, 4, 7};
    private static final int[] TIER_SLOTS = {11, 12, 13, 14, 15};
    /** 24C: the enchant spots in reading order (7 on top, 7 below); every tier has 14 at most (classic + new enchants). */
    private static final int[] GRID = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    private static final Material[] TIER_PANES = {Material.LIME_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE,
            Material.YELLOW_STAINED_GLASS_PANE, Material.ORANGE_STAINED_GLASS_PANE, Material.PURPLE_STAINED_GLASS_PANE};
    private static final String[] TIER_COLORS = {"<green>", "<aqua>", "<yellow>", "<gold>", "<light_purple>"};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    private ToolMode mode;
    private int tier;

    public EnchantMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        this(plugin, viewer, mode, 1);
    }

    public EnchantMenu(AbyssalGens plugin, Player viewer, ToolMode mode, int tier) {
        super(plugin, viewer, 6, plugin.models().gui().title("enchants", "Enchants"), Text.parse("<dark_aqua>⚒ <aqua><bold>Enchants"));
        this.mode = mode;
        this.tier = tier;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        double discount = plugin.rewards().mods(data, mode).discount();

        drawModes(data);
        drawTiers(data);

        // 24C: left to right, top row then bottom row, from the lowest prestige requirement to the highest
        // (ties keep their enchants.yml order). No gaps: the slots fill up in order.
        List<Enchant> list = new ArrayList<>(plugin.enchants().enchants(mode, tier));
        list.sort(java.util.Comparator.comparingInt(Enchant::prestige));
        for (int i = 0; i < list.size() && i < GRID.length; i++) {
            Enchant e = list.get(i);
            set(GRID[i], icon(data, e, discount), click -> buy(click, e));
        }
        drawButtons(data, discount);

        // Background: dark border, light inside (44: or the textured background, which needs no glass).
        if (skinned) return;
        ItemStack border = Items.filler(Material.GRAY_STAINED_GLASS_PANE);
        for (int slot = 0; slot < 54; slot++) {
            int row = slot / 9, col = slot % 9;
            if ((row == 0 || row == 5 || col == 0 || col == 8) && getInventory().getItem(slot) == null) set(slot, border);
        }
        fill(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
    }

    // ------------------------------------------------------------------ tabs

    private void drawModes(PlayerData data) {
        ToolMode[] modes = ToolMode.values();
        for (int i = 0; i < modes.length && i < MODE_SLOTS.length; i++) {
            ToolMode m = modes[i];
            boolean viewing = m == mode;
            boolean held = data.mode() == m;
            List<String> lore = new ArrayList<>();
            lore.add(switch (m) {
                case PICKAXE -> "<gray>Gives <#4FC3F7>Tokens";
                case HOE -> "<gray>Gives <#B388FF>XP <gray>(no Tokens)";
                case ROD -> "<gray>Gives <#C77DFF>Pearls";
            });
            lore.add("<gray>Used at the <white>" + m.area());
            lore.add("");
            lore.add(held ? "<green>✔ Your Omnitool is in this mode" : "<#00B4FF>Click <gray>to switch your Omnitool");
            lore.add(viewing ? "<aqua>✓ Viewing its enchants" : "<gray>(and view its enchants)");
            set(MODE_SLOTS[i], plugin.tools().skinIcon(plugin.toolUpgrades().worn(data, m),
                    (viewing ? "<aqua><bold>" : "<white>") + m.display() + " Enchants", lore, viewing), e -> {
                click();
                if (data.mode() != m) plugin.tools().setMode(viewer, m, true);
                mode = m;
                redraw();
            });
        }
    }

    private void drawTiers(PlayerData data) {
        for (int t = 1; t <= EnchantRegistry.TIERS; t++) {
            int tierNumber = t;
            boolean selected = t == tier;
            List<Enchant> list = plugin.enchants().enchants(mode, t);
            int minPrestige = list.stream().mapToInt(Enchant::prestige).min().orElse(0);
            int owned = (int) list.stream().filter(e -> data.enchant(e.id()) > 0).count();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + list.size() + " enchants <dark_gray>· <gray>" + owned + " owned");
            if (minPrestige > 0) {
                lore.add(data.prestige() >= minPrestige
                        ? "<gray>Unlocks from <green>Prestige " + minPrestige
                        : "<gray>Unlocks from <red>Prestige " + minPrestige);
            }
            lore.add("");
            lore.add(selected ? "<green>✓ Selected" : "<yellow>➜ Click to select");
            ItemStack tab = plugin.models().apply(Items.icon(TIER_PANES[t - 1], TIER_COLORS[t - 1] + "<bold>Tier " + t, lore, selected),
                    plugin.models().guiIcon("tier_" + t + (selected ? "_on" : "")));
            set(TIER_SLOTS[t - 1], tab, e -> {
                if (tier == tierNumber) return;
                click();
                tier = tierNumber;
                redraw();
            });
        }
        // ---- Keys tab: the Key Finder enchants ----
        List<Enchant> finders = plugin.enchants().enchants(mode, EnchantRegistry.KEYS_TIER);
        if (!finders.isEmpty()) {
            boolean selected = tier == EnchantRegistry.KEYS_TIER;
            long totalKeys = data.allKeys().values().stream().mapToLong(Long::longValue).sum();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + finders.size() + " Key Finder enchants");
            lore.add("<gray>Find crate keys while you " + switch (mode) {
                case PICKAXE -> "mine";
                case HOE -> "farm";
                case ROD -> "fish";
            } + ".");
            lore.add("<gray>Your keys: <white>" + Format.full(totalKeys) + " <dark_gray>(/crates)");
            lore.add("");
            lore.add(selected ? "<green>✓ Selected" : "<yellow>➜ Click to select");
            ItemStack keys = plugin.models().apply(Items.icon(Material.TRIPWIRE_HOOK, "<#FFD740><bold>Keys", lore, selected),
                    plugin.models().guiIcon(selected ? "keys_on" : "keys"));
            set(16, keys, e -> {
                if (tier == EnchantRegistry.KEYS_TIER) return;
                click();
                tier = EnchantRegistry.KEYS_TIER;
                redraw();
            });
        }
    }

    /** The old Attributes button text: your currencies and this tool's bonuses (shown in the Abilities menu now). */
    public static List<String> attributes(AbyssalGens plugin, PlayerData data, ToolMode mode) {
        RewardEngine.Mods mods = plugin.rewards().mods(data, mode);
        double discount = mods.discount();
        List<String> attributes = new ArrayList<>();
        attributes.add(LINE);
        for (Currency c : Currency.values()) {
            attributes.add(c.tag() + c.symbol() + " <gray>" + c.displayName() + ": <white>" + Format.compact(data.get(c)));
        }
        attributes.add("");
        attributes.add("<gray>" + mode.display() + " bonuses:");
        boolean any = false;
        for (Reward r : Reward.values()) {
            double b = mods.boost(r);
            if (b <= 0) continue;
            any = true;
            attributes.add(" <dark_gray>• " + r.tag() + r.displayName() + " <white>+" + Format.full(Math.round(b * 10) / 10.0) + "%");
        }
        if (mods.enchantMulti() > 0) {
            any = true;
            attributes.add(" <dark_gray>• <aqua>Enchant Multi <white>+" + Format.full(Math.round(mods.enchantMulti() * 1000) / 10.0)
                    + "% <dark_gray>(procs more often)");
        }
        if (mods.lure() > 0) {
            any = true;
            attributes.add(" <dark_gray>• <aqua>Bite speed <white>+" + Format.full(Math.round(mods.lure() * 10) / 10.0) + "%");
        }
        if (discount > 0) {
            any = true;
            attributes.add(" <dark_gray>• <green>Enchant discount <white>" + Format.full(discount * 100) + "%");
        }
        if (!any) attributes.add(" <dark_gray>None yet - buy some enchants!");
        attributes.add(LINE);
        return attributes;
    }

    // ------------------------------------------------------------------ bottom row

    private void drawButtons(PlayerData data, double discount) {
        var up = plugin.toolUpgrades();
        int toolLevel = data.toolLevel(mode);
        var skin = up.worn(data, mode);
        List<String> toolLore = new ArrayList<>();
        toolLore.add(LINE);
        toolLore.add("<gray>Current: " + up.skins(mode).get(up.skinIndex(mode, toolLevel)).styled()
                + " <gray>Tier <white>" + up.tierOn(mode, toolLevel) + "<dark_gray>/" + com.abyssalgens.tool.ToolUpgrades.TIERS_PER_TOOL);
        for (Reward r : up.boosts(mode)) {
            toolLore.add("<gray>" + r.displayName() + " multi: " + r.tag() + "x" + Format.compact(up.multi(mode, toolLevel, r)));
        }
        if (toolLevel < up.maxLevel(mode)) toolLore.add("<gray>Next tier: <#3DDC84>$" + Format.compact(up.price(data, mode, toolLevel + 1)));
        toolLore.add("");
        toolLore.add("<gray>New tools, new looks, bigger multis.");
        toolLore.add(LINE);
        toolLore.add("<yellow>➜ Click to open");
        set(38, plugin.tools().skinIcon(skin, "<gradient:#FFD54F:#00E5FF><bold>Tool Upgrades", toolLore, true), e -> {
            click();
            new ToolUpgradeMenu(plugin, viewer, mode).open();
        });

        // 17A: the Abilities menu sits where Attributes was (the attributes moved into it)
        var abilities = com.abyssalgens.ability.Ability.of(mode);
        var equipped = com.abyssalgens.ability.Ability.parse(data.equippedAbility(mode));
        List<String> abilityLore = new ArrayList<>();
        abilityLore.add(LINE);
        abilityLore.add("<gray>Two abilities per tool, won from");
        abilityLore.add("<gray>the <#FFD740>Monthly Crate<gray>. Equip one and");
        abilityLore.add("<gray>it fires by itself when ready.");
        abilityLore.add("");
        for (var a : abilities) {
            abilityLore.add((data.hasAbility(a.id()) ? "<green>✔ " : "<red>✘ ") + a.styled()
                    + (a == equipped ? " <gray>(equipped)" : ""));
        }
        abilityLore.add(LINE);
        abilityLore.add("<yellow>➜ Click to open <dark_gray>(also your Attributes)");
        ItemStack abilityIcon = plugin.models().apply(Items.icon(equipped == null ? Material.BLAZE_POWDER : equipped.icon,
                "<#FF6D00><bold>⚡ Abilities", abilityLore, equipped != null),
                equipped == null ? plugin.models().guiIcon("abilities") : plugin.models().ability(equipped.id()));
        set(40, abilityIcon, e -> {
            click();
            new AbilityMenu(plugin, viewer, mode).open();
        });

        com.abyssalgens.perk.Perks.Rolled perk = plugin.perks().equipped(data, mode);
        set(42, plugin.models().apply(Items.icon(Material.EMERALD, "<green><bold>◆ Perks", List.of(
                LINE,
                "<gray>Roll a random perk (works on every tool)",
                "<gray>with <light_purple>Perk Tickets <gray>(bought with <#FFD54F>Credits<gray>).",
                "",
                "<gray>Current: " + (perk == null ? "<dark_gray>None" : plugin.perks().display(perk)),
                "<gray>Tickets: <white>" + data.perkRolls(),
                LINE,
                "<yellow>➜ Click to open"), perk != null), plugin.models().guiIcon("perks")), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
        drawProcButton(data);
    }

    /** 19C: proc messages on / off for every enchant; right-click turns this tool's muted enchants back on. */
    private void drawProcButton(PlayerData data) {
        boolean on = data.on(com.abyssalgens.data.Toggle.PROC_MESSAGES);
        boolean server = plugin.gameplay().procMessages;
        List<String> muted = new ArrayList<>();
        for (Enchant e : plugin.enchants().enchants(mode)) if (data.procMuted(e.id())) muted.add(e.id());
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.add("<gray>A chat line when your enchants proc,");
        lore.add("<gray>showing how much each one gave you:");
        lore.add("<dark_gray>  e.g. ✦ Procs » <#4FC3F7>Token Blast +1.2M ⛃");
        lore.add("");
        lore.add("<gray>At most one line a second. Hover the");
        lore.add("<gray>line to see every enchant in full.");
        if (!muted.isEmpty()) {
            lore.add("");
            lore.add("<gray>Turned off for <white>" + muted.size() + " <gray>" + mode.display().toLowerCase()
                    + " enchant" + (muted.size() == 1 ? "" : "s") + ".");
        }
        lore.add("<dark_gray>Turn one off: click it, then its bell.");
        if (!server) lore.add("<red>Proc messages are off on this server.");
        lore.add(LINE);
        lore.add("<yellow>➜ Click to turn " + (on ? "off" : "on"));
        if (!muted.isEmpty()) lore.add("<yellow>➜ Right-click: turn all " + mode.display().toLowerCase() + " enchants back on");
        ItemStack bell = plugin.models().apply(Items.icon(on ? Material.BELL : Material.GRAY_DYE,
                on ? "<green><bold>✉ Proc Messages: ON" : "<red><bold>✉ Proc Messages: OFF", lore, on && server),
                plugin.models().guiIcon(on ? "bell_on" : "bell_off"));
        set(49, bell, e -> {
            click();
            if (e.isRightClick() && !muted.isEmpty()) {
                for (String id : muted) data.procMuted(id, false);
                Text.send(plugin, viewer, "<green>Proc messages are back on for every " + mode.display().toLowerCase() + " enchant.");
            } else {
                ToggleMenu.set(plugin, viewer, com.abyssalgens.data.Toggle.PROC_MESSAGES, !on);
            }
            redraw();
        });
    }

    // ------------------------------------------------------------------ enchants

    private ItemStack icon(PlayerData data, Enchant e, double discount) {
        int level = data.enchant(e.id());
        boolean locked = data.prestige() < e.prestige();
        boolean maxed = level >= e.max();
        String color = locked ? "<red>" : maxed ? "<gold>" : e.tier() <= 0 ? "<#FF9E40>"
                : e.tier() > TIER_COLORS.length ? "<#FFD740>" : TIER_COLORS[e.tier() - 1];

        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.addAll(e.describe(level, plugin.rewards().mods(data, mode).enchantMulti(), plugin.enchants().boostCap()));
        // economy overhaul: what one proc is worth right now, and live charge / effect state
        String worth = level > 0 ? payNow(data, e) : null;
        if (worth != null) lore.add(worth);
        if (e.kind() == com.abyssalgens.enchant.EnchantKind.CHARGE && level > 0) {
            double secs = plugin.rewards().secondsLeft(viewer.getUniqueId(), e);
            double pct = plugin.rewards().chargeProgress(viewer.getUniqueId(), e);
            lore.add(secs > 0 ? "<#B388FF>▲ Running: " + Format.compact(Math.ceil(secs)) + "s left"
                    : "<gray>Charge: " + bar(pct) + " <white>" + Math.round(pct * 100) + "%");
        }
        if (e.kind() == com.abyssalgens.enchant.EnchantKind.KEY_FINDER) {
            var key = plugin.crates().key(e.key());
            lore.add("<dark_gray>You have " + (key == null ? 0 : Format.full(data.keys(key.id()))) + " " + (key == null ? "" : key.name()) + "s · open them in /crates");
        }
        if (e.kind() == com.abyssalgens.enchant.EnchantKind.MOMENTUM) {
            var m = plugin.momentum();
            lore.add("");
            lore.add("<gray>Right now: <#FF9E40>⚡x" + Format.compact(Math.floor(m.multiplier(data, viewer.getUniqueId(), mode) * 100) / 100)
                    + " <dark_gray>(" + Format.full(Math.floor(m.minutes(viewer.getUniqueId(), mode) * 10) / 10)
                    + "/" + Format.full(e.power()) + " min)");
            lore.add("<dark_gray>Pauses when you stop, resets after");
            lore.add("<dark_gray>" + Format.full(plugin.enchants().momentumResetMinutes()) + " min without using this tool.");
        }
        lore.add("");
        lore.add("<gray>Level: <white>" + Format.full(level) + "<dark_gray>/" + Format.full(e.max()));
        lore.add("<aqua>✦ <gray>Max level <white>" + Format.full(e.max()));
        if (e.kind().proc() && data.procMuted(e.id())) lore.add("<dark_gray>✉ Proc message turned off");
        // Phase 12C: enchant prestige
        int ep = data.enchantPrestige(e.id());
        boolean canPrestige = com.abyssalgens.enchant.EnchantPrestige.eligible(e);
        if (canPrestige) {
            lore.add("<gray>Prestige: " + com.abyssalgens.enchant.EnchantPrestige.stars(ep)
                    + (ep > 0 ? " <#FFD54F>+" + Format.full(Math.round(ep * com.abyssalgens.enchant.EnchantPrestige.PER_PRESTIGE * 100)) + "%" : ""));
        }
        lore.add(LINE);
        if (locked) {
            lore.add("<red>🔒 Requires Prestige " + e.prestige());
            lore.add("<dark_gray>Keep prestiging to unlock!");
        } else if (maxed) {
            lore.add("<gold>✔ Maxed out");
            if (canPrestige && ep < com.abyssalgens.enchant.EnchantPrestige.MAX) {
                lore.add("<#FFD54F>★ Ready to prestige! <yellow>Click");
            }
        } else {
            lore.add("<gray>Next level: <#4FC3F7>⛃ " + Format.compact(e.priceFor(level, 1, discount)));
            int ten = Math.min(10, e.max() - level);
            lore.add("<gray>Next " + ten + ": <#4FC3F7>⛃ " + Format.compact(e.priceFor(level, ten, discount)));
            lore.add("");
            lore.add("<yellow>➜ Click to upgrade <dark_gray>(pick how many)");
        }
        // Phase 12B: every enchant shows its own item (EnchantIcons / enchants.yml icon)
        Material material = e.icon() != null ? e.icon() : Material.ENCHANTED_BOOK;
        String name = color + (locked ? "🔒 " : e.mark() + " ") + "<bold>" + e.name() + "</bold>" + (level > 0 ? " <white>" + Format.full(level) : "");
        // custom picture from resourcepack/custom/enchants (custom-models.yml)
        return plugin.models().apply(Items.icon(material, name, lore, maxed), plugin.models().enchant(e.id()));
    }

    /**
     * "≈ +2.6K Tokens per proc right now": what one proc of a paying enchant is worth with every current multi
     * (economy overhaul: covers blasts, layers, chains, jackpots, discovery and temporary effects).
     */
    private String payNow(PlayerData data, Enchant e) {
        int level = Math.max(1, data.enchant(e.id()));
        double pf = com.abyssalgens.enchant.EnchantPrestige.factor(data, e) * e.milestonePower(level);
        Reward main = switch (mode) {
            case PICKAXE -> Reward.TOKENS;
            case HOE -> Reward.XP;
            case ROD -> Reward.PEARLS;
        };
        Reward r = main;
        double units;
        switch (e.kind()) {
            case PROC_BONUS -> {
                if (e.flat() || e.reward() == null || e.reward() == Reward.CREDITS) return null;
                r = e.reward();
                units = e.power() * pf;
            }
            case EXPLOSION -> units = e.blastBlocks(level) * pf * (1 + e.repeats(level));
            case LAYER, MULTI_CATCH -> units = e.power() * pf;
            case CHAIN -> units = e.power() * pf * com.abyssalgens.economy.EnchantMath.chainExpected(e.spreadAt(level), e.linksAt(level));
            case JACKPOT -> units = e.power() * pf * (1 + e.repeats(level));
            case DISCOVERY -> {
                if (e.reward() == null) return null;
                double amount = e.power() * pf * plugin.rewards().discoveryWorth(data, e.reward()) * plugin.multipliers().total(data, e.reward());
                return amount <= 0 ? null : "<dark_gray>≈ " + e.reward().tag() + "+" + Format.compact(amount) + " " + e.reward().displayName() + " <dark_gray>per find right now";
            }
            case OVERCHARGE, CHARGE -> {
                double x = 1 + (e.power() * pf - 1);
                return "<dark_gray>≈ every reward <white>x" + Format.compact(x) + " <dark_gray>while it runs";
            }
            default -> { return null; }
        }
        double amount = plugin.rewards().unitWorth(data, mode, r) * units * plugin.rewards().mods(data, mode).factor(r)
                * plugin.multipliers().total(data, r);
        if (amount <= 0) return null;
        return "<dark_gray>≈ " + r.tag() + "+" + Format.compact(amount) + " " + r.displayName() + " <dark_gray>per proc right now";
    }

    private static String bar(double pct) {
        int filled = (int) Math.round(Math.max(0, Math.min(1, pct)) * 10);
        return "<#B388FF>" + "■".repeat(filled) + "<dark_gray>" + "■".repeat(10 - filled);
    }

    /** Phase 12B: clicking an enchant opens the upgrade picker (+1 ... +250 and Max). */
    private void buy(InventoryClickEvent click, Enchant e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        if (data.prestige() < e.prestige()) {
            deny();
            Text.send(plugin, viewer, "<red>" + e.name() + " unlocks at Prestige " + e.prestige() + ".");
            return;
        }
        click();
        new EnchantUpgradeMenu(plugin, viewer, e, tier).open();
    }

    /**
     * Buys `amount` levels of `e` (Integer.MAX_VALUE = as many as you can afford), paying Tokens.
     * Returns the levels bought (0 = nothing; a message was sent).
     */
    public static int upgrade(AbyssalGens plugin, Player viewer, Enchant e, int wanted) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return 0;
        int level = data.enchant(e.id());
        int room = e.max() - level;
        if (room <= 0) return 0;
        double discount = plugin.rewards().mods(data, e.mode()).discount();
        double tokens = data.get(Currency.TOKENS);
        int amount = Math.min(wanted, room);
        if (e.priceFor(level, amount, discount) > tokens) amount = e.maxAffordable(level, amount, tokens, discount);
        if (amount <= 0) {
            Text.send(plugin, viewer, "<red>You need <#4FC3F7>⛃ <cost><red> Tokens for the next level.",
                    Text.ph("cost", Format.compact(e.priceFor(level, 1, discount))));
            return 0;
        }
        double price = e.priceFor(level, amount, discount);
        if (!data.take(Currency.TOKENS, price)) return 0;
        data.enchant(e.id(), level + amount);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.7f, 1.3f);
        Text.send(plugin, viewer, "<gray>Upgraded <#4FC3F7><name><gray> to level <white><level> <dark_gray>(-⛃<cost>)",
                Text.ph("name", e.name()), Text.ph("level", level + amount), Text.ph("cost", Format.compact(price)));
        // economy overhaul: a milestone reached changes how the enchant works: say so
        if (plugin.enchants().feedback("milestone-messages")) {
            for (com.abyssalgens.economy.Milestone m : e.milestones()) {
                if (m.level() <= level || m.level() > level + amount) continue;
                Text.send(plugin, viewer, "<gradient:#FFD54F:#FF6D00><bold>MILESTONE!</bold></gradient> " + e.mark() + " <white>" + e.name()
                        + " <gray>Lv " + m.level() + ": <#FFD54F>" + m.name() + " <dark_gray>(" + Enchant.milestoneText(m) + ")");
                if (data.on(com.abyssalgens.data.Toggle.ENCHANT_EVENTS)) viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.5f);
            }
        }
        plugin.tools().refresh(viewer);
        return amount;
    }

    /** The enchant's item with its full lore (used by the upgrade picker too). */
    ItemStack enchantIcon(PlayerData data, Enchant e) {
        return icon(data, e, plugin.rewards().mods(data, e.mode()).discount());
    }
}
