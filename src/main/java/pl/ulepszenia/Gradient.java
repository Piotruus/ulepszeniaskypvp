package pl.ulepszenia;

import net.md_5.bungee.api.ChatColor;

/** Generator gradientow (hex) dla tekstu legacy - bez java.awt. */
public final class Gradient {

    private static final int[] WHITE = {255, 255, 255};

    private Gradient() {}

    public static boolean isHex(String s) {
        return s != null && s.matches("#[0-9a-fA-F]{6}");
    }

    private static int[] rgb(String hex) {
        if (!isHex(hex)) return WHITE;
        int v = Integer.parseInt(hex.substring(1), 16);
        return new int[]{(v >> 16) & 0xFF, (v >> 8) & 0xFF, v & 0xFF};
    }

    /** Tekst w gradiencie od -> do (kazdy znak osobny kolor, obsluga emoji). */
    public static String apply(String text, String fromHex, String toHex, boolean bold) {
        if (text == null || text.isEmpty()) return "";
        int[] a = rgb(fromHex);
        int[] b = rgb(toHex);
        int[] cps = text.codePoints().toArray();
        int len = cps.length;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            double ratio = len <= 1 ? 0 : (double) i / (len - 1);
            int r = (int) Math.round(a[0] + (b[0] - a[0]) * ratio);
            int g = (int) Math.round(a[1] + (b[1] - a[1]) * ratio);
            int bl = (int) Math.round(a[2] + (b[2] - a[2]) * ratio);
            sb.append(ChatColor.of(String.format("#%02x%02x%02x", r, g, bl)));
            if (bold) sb.append(ChatColor.BOLD);
            sb.appendCodePoint(cps[i]);
        }
        return sb.toString();
    }
}
