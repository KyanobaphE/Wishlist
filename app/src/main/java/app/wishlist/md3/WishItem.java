package app.wishlist.md3;

import android.content.Context;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Calendar;
import java.util.Locale;

final class WishItem {
    final long id;
    String name;
    long priceCents;
    boolean purchased;
    final long createdAt;

    WishItem(long id, String name, long priceCents, boolean purchased, long createdAt) {
        this.id = id;
        this.name = name;
        this.priceCents = priceCents;
        this.purchased = purchased;
        this.createdAt = createdAt;
    }

    static String formatPrice(long cents, String currency) {
        boolean neg = cents < 0;
        long abs = neg ? -cents : cents;
        long whole = abs / 100L;
        long frac = abs % 100L;
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.US);
        DecimalFormat fmt = new DecimalFormat("#,##0", sym);
        StringBuilder sb = new StringBuilder(16);
        if (neg) sb.append('-');
        sb.append(currency).append(fmt.format(whole));
        if (frac != 0) {
            sb.append('.');
            if (frac < 10) sb.append('0');
            sb.append(frac);
        }
        return sb.toString();
    }

    static String formatInputPrice(long cents) {
        long whole = cents / 100L;
        long frac = cents % 100L;
        if (frac == 0) return Long.toString(whole);
        if (frac % 10 == 0) return whole + "." + (frac / 10);
        return whole + "." + (frac < 10 ? "0" : "") + frac;
    }

    /**
     * Parses a user-entered decimal price string into non-negative cents.
     * Returns -1 if empty, malformed, negative, or exceeds 99,999,999.99.
     */
    static long parsePriceToCents(String raw) {
        if (raw == null) return -1;
        String s = raw.trim()
                .replace(",", "")
                .replace("，", "")
                .replace("。", ".")
                .replace(" ", "");
        if (s.startsWith("¥") || s.startsWith("￥") || s.startsWith("$")
                || s.startsWith("€") || s.startsWith("£")) {
            s = s.substring(1).trim();
        }
        if (s.isEmpty() || s.startsWith("-")) return -1;
        if (s.startsWith("+")) s = s.substring(1);
        if (s.isEmpty() || ".".equals(s)) return -1;

        int dot = s.indexOf('.');
        if (dot >= 0 && s.indexOf('.', dot + 1) >= 0) return -1;

        String wholeStr = dot >= 0 ? s.substring(0, dot) : s;
        String fracStr = dot >= 0 ? s.substring(dot + 1) : "";
        if (wholeStr.isEmpty()) wholeStr = "0";
        if (fracStr.length() > 2) return -1;

        for (int i = 0; i < wholeStr.length(); i++) {
            char c = wholeStr.charAt(i);
            if (c < '0' || c > '9') return -1;
        }
        for (int i = 0; i < fracStr.length(); i++) {
            char c = fracStr.charAt(i);
            if (c < '0' || c > '9') return -1;
        }
        if (wholeStr.length() > 8) {
            // Allow leading zeros only if numeric value <= 99999999
            int firstNonZero = 0;
            while (firstNonZero < wholeStr.length() && wholeStr.charAt(firstNonZero) == '0') {
                firstNonZero++;
            }
            if (wholeStr.length() - firstNonZero > 8) return -1;
            wholeStr = firstNonZero == wholeStr.length() ? "0" : wholeStr.substring(firstNonZero);
        }

        long whole = Long.parseLong(wholeStr);
        long frac = 0;
        if (fracStr.length() == 1) {
            frac = (fracStr.charAt(0) - '0') * 10L;
        } else if (fracStr.length() == 2) {
            frac = Long.parseLong(fracStr);
        }
        return whole * 100L + frac;
    }

    static String formatDate(Context ctx, long timeMs) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(timeMs);

        if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) {
            int dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR);
            if (dayDiff == 0) return ctx.getString(R.string.date_today);
            if (dayDiff == 1) return ctx.getString(R.string.date_yesterday);
        }
        return ctx.getString(R.string.date_format_short,
                then.get(Calendar.MONTH) + 1,
                then.get(Calendar.DAY_OF_MONTH));
    }
}
