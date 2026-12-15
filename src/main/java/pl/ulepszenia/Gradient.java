package pl.ulepszenia;

import net.md_5.bungee.api.ChatColor;

import java.awt.Color;

/** Generator gradientow (hex) dla tekstu legacy. */
public final class Gradient {

    private Gradient() {}

    public static boolean isHex(String s) {
        return s != null && s.matches("#[0-9a-fA-F]{6}");
    }

    public static Color parse(String hex, Color fallback) {
        if (!isHex(hex)) return fallback;
        return Color.decode(hex);
    }

    public static String apply(String text, String fromHex, String toHex, boolean bold) {
        return apply(text, parse(fromHex, Color.WHITE), parse(toHex, Color.WHITE), bold);
    }

    public static String apply(String text, Color from, Color to, boolean bold) {
        if (text == null || text.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        int len = text.length();
        for (int i = 0; i < len; i++) {
            double ratio = len <= 1 ? 0 : (double) i / (len - 1);
            int r = (int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * ratio);
            int g = (int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * ratio);
            int b = (int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * ratio);
            sb.append(ChatColor.of(new Color(r, g, b)));
            if (bold) sb.append(ChatColor.BOLD);
            sb.append(text.charAt(i));
        }
        return sb.toString();
    }

    public static String color(Color c) {
        return ChatColor.of(c).toString();
    }
}
