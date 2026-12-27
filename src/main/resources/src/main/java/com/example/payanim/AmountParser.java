package com.example.payanim;

import java.util.regex.*;

public class AmountParser {
    // Beispiel: "Steve paid you $2M" oder "Steve paid you $1,500.5K"
    private static final Pattern P = Pattern.compile(
        "^(\\w{1,16}) paid you \\$([\\d,]+(?:\\.\\d+)?)([KMBT]?)$", Pattern.CASE_INSENSITIVE);

    public record Payment(String player, double amount, String raw) {}

    public static Payment parse(String msg) {
        Matcher m = P.matcher(msg.trim());
        if (!m.matches()) return null;
        double v = Double.parseDouble(m.group(2).replace(",", ""));
        v *= switch (m.group(3).toUpperCase()) {
            case "K" -> 1e3; case "M" -> 1e6; case "B" -> 1e9; case "T" -> 1e12;
            default -> 1.0;
        };
        return new Payment(m.group(1), v, "$" + m.group(2) + m.group(3).toUpperCase());
    }

    // 0 unter 100K, 1 ab 100K, 2 ab 1M, 3 ab 10M, 4 ab 100M, 5 ab 1B
    public static int tier(double a) {
        if (a >= 1e9) return 5;
        if (a >= 1e8) return 4;
        if (a >= 1e7) return 3;
        if (a >= 1e6) return 2;
        if (a >= 1e5) return 1;
        return 0;
    }
}
