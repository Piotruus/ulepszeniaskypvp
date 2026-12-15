package pl.ulepszenia;

import org.bukkit.ChatColor;

import java.util.Locale;

public final class Format {

    private Format() {}

    /** 4096000 -> $4.1M */
    public static String money(double v) {
        String[] suf = {"", "k", "M", "B", "T"};
        int i = 0;
        double x = v;
        while (x >= 1000 && i < suf.length - 1) {
            x /= 1000;
            i++;
        }
        String s = String.format(Locale.US, "%.1f", x);
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return "$" + s + suf[i];
    }

    /** Kolory &, bez kursywy (prefiks &r). */
    public static String c(String s) {
        return ChatColor.translateAlternateColorCodes('&', "&r" + (s == null ? "" : s));
    }

    /** Parsuje liczbe z opcjonalnym sufiksem k/M/B, np. 1500, 4.1M. Zwraca null przy bledzie. */
    public static Double parseMoney(String s) {
        if (s == null) return null;
        String t = s.trim().toLowerCase(Locale.ROOT).replace(",", ".").replace("$", "");
        if (t.isEmpty()) return null;
        double mult = 1;
        char last = t.charAt(t.length() - 1);
        if (last == 'k') { mult = 1e3; t = t.substring(0, t.length() - 1); }
        else if (last == 'm') { mult = 1e6; t = t.substring(0, t.length() - 1); }
        else if (last == 'b') { mult = 1e9; t = t.substring(0, t.length() - 1); }
        try {
            if (t.equals("nan") || t.contains("inf")) return null;
            double v = new java.math.BigDecimal(t).multiply(java.math.BigDecimal.valueOf(mult)).doubleValue();
            if (Double.isNaN(v) || Double.isInfinite(v) || v < 0) return null;
            return v;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Integer parseInt(String s) {
        if (s == null) return null;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
