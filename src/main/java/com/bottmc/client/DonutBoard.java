package com.bottmc.client;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;
import java.util.*;

// original classic-style sidebar, filled from the server's own scoreboard lines
public final class DonutBoard {
    private static final String[] KEYS = {"money", "shard", "kill", "death", "playtime"};
    private static final String[] LABELS = {"$ Money", "\u2605 Shards", "\u2694 Kills", "\u2620 Deaths", "\u231A Playtime"};
    private static final int[] COLORS = {0xFF00FF00, 0xFFA503FC, 0xFFFF0000, 0xFFFC7703, 0xFFFFE600};
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡʏᴢ", PLAIN = "abcdefghijklmnopqrstuvwyz";
    private static String logged = "";

    private static String plain(String s) {
        StringBuilder out = new StringBuilder();
        for (char ch : s.replaceAll("§.", "").toCharArray()) {
            int i = SMALL.indexOf(ch);
            out.append(i < 0 ? ch : PLAIN.charAt(i));
        }
        return out.toString();
    }

    public static boolean draw(GuiGraphicsExtractor g) {
        Minecraft c = Minecraft.getInstance();
        if (c.level == null || c.player == null) return false;
        var board = c.level.getScoreboard();
        var objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return false;
        // Parsing and classic colors ported from "Old Donut SMP Scoreboard" by CodNotAFish (MIT)
        var entries = new ArrayList<>(board.listPlayerScores(objective));
        entries.sort((l, r) -> Integer.compare(r.value(), l.value()));
        String[] values = new String[KEYS.length];
        List<String> lines = new ArrayList<>();
        for (var e : entries) {
            var name = e.ownerName() != null ? e.ownerName() : net.minecraft.network.chat.Component.literal(e.owner());
            String line = PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()), name).getString();
            if (e.numberFormatOverride() != null) line += " " + e.formatValue(e.numberFormatOverride()).getString();
            line = java.text.Normalizer.normalize(plain(line), java.text.Normalizer.Form.NFKC).replaceAll("[\\p{Cf}]", "").trim();
            if (line.chars().anyMatch(Character::isLetterOrDigit)) lines.add(line);
        }
        int found = 0;
        for (String line : lines) {
            String low = line.toLowerCase(Locale.ROOT);
            for (int i = 0; i < KEYS.length; i++)
                if (values[i] == null && low.contains(KEYS[i])) {
                    values[i] = number(line.substring(low.indexOf(KEYS[i]) + KEYS[i].length()));
                    found++;
                }
        }
        var server = c.getCurrentServer();
        boolean donut = server != null && server.ip.toLowerCase(Locale.ROOT).contains("donut");
        String all = String.join(" / ", lines);
        if (!all.equals(logged)) System.out.println("[BOTT] scoreboard: " + (logged = all));
        if (!donut && found < 2) return false;
        // labels not recognised: read the lines by position, skipping a heading with no number
        if (found < 2) {
            int start = !lines.isEmpty() && !lines.get(0).matches(".*\\d.*") ? 1 : 0;
            for (int i = 0; i < KEYS.length && start + i < lines.size(); i++) values[i] = number(lines.get(start + i));
        }
        // same boxes and rows as the original: 3px padding, 9px rows, white labels, colored values
        String[] icons = {"$", "\u2605", "\uD83D\uDDE1", "\u2620", "\u231A"};
        String[] names = {"Money", "Shards", "Kills", "Deaths", "Playtime"};
        List<net.minecraft.network.chat.Component> rows = new ArrayList<>();
        for (int i = 0; i < KEYS.length; i++) {
            int color = COLORS[i] & 0xFFFFFF;
            boolean bold = i == 0;
            if (!Bott.stats[i]) continue;
            rows.add(net.minecraft.network.chat.Component.empty()
                    .append(net.minecraft.network.chat.Component.literal(icons[i]).withStyle(st -> st.withColor(color).withBold(bold)))
                    .append(net.minecraft.network.chat.Component.literal(" " + names[i] + " ").withColor(0xFFFFFF))
                    .append(net.minecraft.network.chat.Component.literal(values[i] == null ? "0" : values[i]).withColor(color)));
        }
        if (Bott.stats[5]) {
        rows.add(net.minecraft.network.chat.Component.empty());
        rows.add(net.minecraft.network.chat.Component.empty()
                .append(net.minecraft.network.chat.Component.literal("Ping (").withColor(0xAAAAAA))
                .append(net.minecraft.network.chat.Component.literal(Ping.get() + "ms").withColor(0x00A6FF))
                .append(net.minecraft.network.chat.Component.literal(")").withColor(0xAAAAAA)));
        }
        String title = "DonutSMP";
        int widest = c.font.width(title);
        for (var row : rows) widest = Math.max(widest, c.font.width(row));
        int w = widest + 6, top = 17, body = rows.size() * 9 + 3;
        int x = g.guiWidth() - w - 2, y = (g.guiHeight() - top - body) / 2;
        g.fill(x, y, x + w, y + top, 0x80000000);
        g.fill(x, y + top, x + w, y + top + body, 0x60000000);
        int tx = x + (w - c.font.width(title)) / 2;
        for (int i = 0; i < title.length(); i++) {
            String ch = title.substring(i, i + 1);
            g.text(c.font, ch, tx, y + 4, 0xFF007CFC + i * 11 * 256);
            tx += c.font.width(ch);
        }
        for (int i = 0; i < rows.size(); i++) g.text(c.font, rows.get(i), x + 3, y + top + 2 + i * 9, 0xFFFFFFFF);
        return true;
    }

    private static String number(String s) {
        for (int i = 0; i < s.length(); i++) if (Character.isDigit(s.charAt(i))) return s.substring(i).trim();
        return "0";
    }
}
