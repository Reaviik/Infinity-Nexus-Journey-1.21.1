package com.Infinity.Nexus.Farm.screen.manager.utils;

/**
 * Formatação de números para exibição na GUI do manager
 * (separador de milhares conforme o locale do cliente).
 */
public final class NumberFormatting {

    private NumberFormatting() {
    }

    public static String thousands(int value) {
        return String.format("%,d", value);
    }

    /**
     * Formatação compacta (k, m, b, t) igual à da overlay do HUD.
     */
    public static String compact(int value) {
        if (value < 1000)
            return Integer.toString(value);

        double v = value;
        char[] suffixes = {'k', 'm', 'b', 't'};
        int index = -1;
        while (v >= 1000 && index < suffixes.length - 1) {
            v /= 1000;
            index++;
        }

        // Re-checa após o arredondamento: 999.95+ promove para a próxima unidade
        // (ex.: 999_999 -> "1m", não "1000.0k").
        if (index < suffixes.length - 1 && v >= 999.95) {
            v /= 1000;
            index++;
        }

        String formatted = String.format("%.1f", v);
        if (formatted.endsWith(".0"))
            formatted = formatted.substring(0, formatted.length() - 2);
        return formatted + suffixes[index];
    }
}