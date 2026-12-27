package ua.trillion;

import java.util.Locale;

public final class Num {
    private static final String[] SUFFIX = {"", "K", "M", "B", "T", "Q"};

    private Num() {}

    public static String fmt(double v) {
        int i = 0;
        while (Math.abs(v) >= 999.995 && i < SUFFIX.length - 1) {
            v /= 1000;
            i++;
        }
        String s = String.format(Locale.ROOT, "%.2f", v);
        s = s.replaceAll("\\.?0+$", "");
        return s + SUFFIX[i];
    }
}
