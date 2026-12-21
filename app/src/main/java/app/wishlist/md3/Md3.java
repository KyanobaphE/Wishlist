package app.wishlist.md3;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

/**
 * Lightweight, zero-dependency Material Design 3 token & component helper.
 * Supports Android 14+ semantic dynamic roles, Android 12-13 dynamic tonal
 * palettes, and exact Material 3 Baseline tonal tokens (seed #6750A4) on API 26-30
 * or if an OEM ROM is missing any dynamic color resource.
 */
final class Md3 {
    static final Interpolator EMPHASIZED_DECEL = new PathInterpolator(0.05f, 0.7f, 0.1f, 1.0f);
    static final Interpolator EMPHASIZED_ACCEL = new PathInterpolator(0.3f, 0.0f, 0.8f, 0.15f);
    static final Interpolator STANDARD = new PathInterpolator(0.2f, 0.0f, 0.0f, 1.0f);

    static final int DUR_MEDIUM = 250;
    static final int DUR_SHEET_IN = 340;
    static final int DUR_SHEET_OUT = 220;

    final boolean isDark;
    final int primary;
    final int onPrimary;
    final int primaryContainer;
    final int onPrimaryContainer;
    final int secondary;
    final int onSecondary;
    final int secondaryContainer;
    final int onSecondaryContainer;
    final int error;
    final int onError;
    final int errorContainer;
    final int onErrorContainer;
    final int surface;
    final int surfaceContainerLowest;
    final int surfaceContainerLow;
    final int surfaceContainer;
    final int surfaceContainerHigh;
    final int surfaceContainerHighest;
    final int onSurface;
    final int onSurfaceVariant;
    final int outline;
    final int outlineVariant;
    final int inverseSurface;
    final int inverseOnSurface;
    final int inversePrimary;
    final int scrim;

    final Typeface fontRegular;
    final Typeface fontMedium;

    private final float density;

    private Md3(Context ctx) {
        this.density = ctx.getResources().getDisplayMetrics().density;
        this.isDark = (ctx.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

        Typeface reg = Typeface.create("sans-serif", Typeface.NORMAL);
        Typeface med;
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                med = Typeface.create(reg, 500, false);
            } catch (Throwable ignored) {
                med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
            }
        } else {
            med = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        }
        this.fontRegular = reg;
        this.fontMedium = med;

        int[] p = null;
        if (Build.VERSION.SDK_INT >= 34) {
            try {
                p = loadApi34(ctx, isDark);
            } catch (Throwable ignored) {
            }
        }
        if (p == null && Build.VERSION.SDK_INT >= 31) {
            try {
                p = loadApi31(ctx, isDark);
            } catch (Throwable ignored) {
            }
        }
        if (p == null) {
            p = baseline(isDark);
        }

        primary = p[0];
        onPrimary = p[1];
        primaryContainer = p[2];
        onPrimaryContainer = p[3];
        secondary = p[4];
        onSecondary = p[5];
        secondaryContainer = p[6];
        onSecondaryContainer = p[7];
        error = p[8];
        onError = p[9];
        errorContainer = p[10];
        onErrorContainer = p[11];
        surface = p[12];
        surfaceContainerLowest = p[13];
        surfaceContainerLow = p[14];
        surfaceContainer = p[15];
        surfaceContainerHigh = p[16];
        surfaceContainerHighest = p[17];
        onSurface = p[18];
        onSurfaceVariant = p[19];
        outline = p[20];
        outlineVariant = p[21];
        inverseSurface = p[22];
        inverseOnSurface = p[23];
        inversePrimary = p[24];
        scrim = 0x52000000;
    }

    private static int[] loadApi34(Context ctx, boolean dark) {
        if (dark) {
            return new int[]{
                    c(ctx, android.R.color.system_primary_dark),
                    c(ctx, android.R.color.system_on_primary_dark),
                    c(ctx, android.R.color.system_primary_container_dark),
                    c(ctx, android.R.color.system_on_primary_container_dark),
                    c(ctx, android.R.color.system_secondary_dark),
                    c(ctx, android.R.color.system_on_secondary_dark),
                    c(ctx, android.R.color.system_secondary_container_dark),
                    c(ctx, android.R.color.system_on_secondary_container_dark),
                    c(ctx, android.R.color.system_error_dark),
                    c(ctx, android.R.color.system_on_error_dark),
                    c(ctx, android.R.color.system_error_container_dark),
                    c(ctx, android.R.color.system_on_error_container_dark),
                    c(ctx, android.R.color.system_surface_dark),
                    c(ctx, android.R.color.system_surface_container_lowest_dark),
                    c(ctx, android.R.color.system_surface_container_low_dark),
                    c(ctx, android.R.color.system_surface_container_dark),
                    c(ctx, android.R.color.system_surface_container_high_dark),
                    c(ctx, android.R.color.system_surface_container_highest_dark),
                    c(ctx, android.R.color.system_on_surface_dark),
                    c(ctx, android.R.color.system_on_surface_variant_dark),
                    c(ctx, android.R.color.system_outline_dark),
                    c(ctx, android.R.color.system_outline_variant_dark),
                    c(ctx, android.R.color.system_on_surface_dark),
                    c(ctx, android.R.color.system_neutral1_800),
                    c(ctx, android.R.color.system_primary_light)
            };
        }
        return new int[]{
                c(ctx, android.R.color.system_primary_light),
                c(ctx, android.R.color.system_on_primary_light),
                c(ctx, android.R.color.system_primary_container_light),
                c(ctx, android.R.color.system_on_primary_container_light),
                c(ctx, android.R.color.system_secondary_light),
                c(ctx, android.R.color.system_on_secondary_light),
                c(ctx, android.R.color.system_secondary_container_light),
                c(ctx, android.R.color.system_on_secondary_container_light),
                c(ctx, android.R.color.system_error_light),
                c(ctx, android.R.color.system_on_error_light),
                c(ctx, android.R.color.system_error_container_light),
                c(ctx, android.R.color.system_on_error_container_light),
                c(ctx, android.R.color.system_surface_light),
                c(ctx, android.R.color.system_surface_container_lowest_light),
                c(ctx, android.R.color.system_surface_container_low_light),
                c(ctx, android.R.color.system_surface_container_light),
                c(ctx, android.R.color.system_surface_container_high_light),
                c(ctx, android.R.color.system_surface_container_highest_light),
                c(ctx, android.R.color.system_on_surface_light),
                c(ctx, android.R.color.system_on_surface_variant_light),
                c(ctx, android.R.color.system_outline_light),
                c(ctx, android.R.color.system_outline_variant_light),
                c(ctx, android.R.color.system_neutral1_800),
                c(ctx, android.R.color.system_neutral1_50),
                c(ctx, android.R.color.system_primary_dark)
        };
    }

    private static int[] loadApi31(Context ctx, boolean dark) {
        int a1_0 = c(ctx, android.R.color.system_accent1_0);
        int a1_100 = c(ctx, android.R.color.system_accent1_100);
        int a1_200 = c(ctx, android.R.color.system_accent1_200);
        int a1_600 = c(ctx, android.R.color.system_accent1_600);
        int a1_700 = c(ctx, android.R.color.system_accent1_700);
        int a1_800 = c(ctx, android.R.color.system_accent1_800);
        int a1_900 = c(ctx, android.R.color.system_accent1_900);

        int a2_0 = c(ctx, android.R.color.system_accent2_0);
        int a2_100 = c(ctx, android.R.color.system_accent2_100);
        int a2_200 = c(ctx, android.R.color.system_accent2_200);
        int a2_600 = c(ctx, android.R.color.system_accent2_600);
        int a2_700 = c(ctx, android.R.color.system_accent2_700);
        int a2_800 = c(ctx, android.R.color.system_accent2_800);
        int a2_900 = c(ctx, android.R.color.system_accent2_900);

        int n1_0 = c(ctx, android.R.color.system_neutral1_0);
        int n1_10 = c(ctx, android.R.color.system_neutral1_10);
        int n1_50 = c(ctx, android.R.color.system_neutral1_50);
        int n1_100 = c(ctx, android.R.color.system_neutral1_100);
        int n1_700 = c(ctx, android.R.color.system_neutral1_700);
        int n1_800 = c(ctx, android.R.color.system_neutral1_800);
        int n1_900 = c(ctx, android.R.color.system_neutral1_900);
        int n1_1000 = c(ctx, android.R.color.system_neutral1_1000);

        int n2_200 = c(ctx, android.R.color.system_neutral2_200);
        int n2_400 = c(ctx, android.R.color.system_neutral2_400);
        int n2_500 = c(ctx, android.R.color.system_neutral2_500);
        int n2_700 = c(ctx, android.R.color.system_neutral2_700);

        if (dark) {
            return new int[]{
                    a1_200, a1_800, a1_700, a1_100,
                    a2_200, a2_800, a2_700, a2_100,
                    0xFFF2B8B5, 0xFF601410, 0xFF8C1D18, 0xFFF9DEDC,
                    blend(n1_900, n1_1000, 0.4f),
                    blend(n1_900, n1_1000, 0.6f),
                    n1_900,
                    blend(n1_800, n1_900, 0.8f),
                    blend(n1_800, n1_900, 0.3f),
                    blend(n1_700, n1_800, 0.8f),
                    n1_100, n2_200, n2_400, n2_700,
                    n1_100, n1_800, a1_600
            };
        }
        return new int[]{
                a1_600, a1_0, a1_100, a1_900,
                a2_600, a2_0, a2_100, a2_900,
                0xFFB3261E, 0xFFFFFFFF, 0xFFF9DEDC, 0xFF410E0B,
                blend(n1_10, n1_50, 0.25f),
                n1_0,
                blend(n1_10, n1_50, 0.75f),
                blend(n1_50, n1_100, 0.2f),
                blend(n1_50, n1_100, 0.6f),
                n1_100,
                n1_900, n2_700, n2_500, n2_200,
                n1_800, n1_50, a1_200
        };
    }

    private static int[] baseline(boolean dark) {
        if (dark) {
            return new int[]{
                    0xFFD0BCFF, 0xFF381E72, 0xFF4F378B, 0xFFEADDFF,
                    0xFFCCC2DC, 0xFF332D41, 0xFF4A4458, 0xFFE8DEF8,
                    0xFFF2B8B5, 0xFF601410, 0xFF8C1D18, 0xFFF9DEDC,
                    0xFF141218, 0xFF0F0D13, 0xFF1D1B20, 0xFF211F26, 0xFF2B2930, 0xFF36343B,
                    0xFFE6E0E9, 0xFFCAC4D0, 0xFF938F99, 0xFF49454F,
                    0xFFE6E0E9, 0xFF322F35, 0xFF6750A4
            };
        }
        return new int[]{
                0xFF6750A4, 0xFFFFFFFF, 0xFFEADDFF, 0xFF21005D,
                0xFF625B71, 0xFFFFFFFF, 0xFFE8DEF8, 0xFF1D192B,
                0xFFB3261E, 0xFFFFFFFF, 0xFFF9DEDC, 0xFF410E0B,
                0xFFFEF7FF, 0xFFFFFFFF, 0xFFF7F2FA, 0xFFF3EDF7, 0xFFECE6F0, 0xFFE6E0E9,
                0xFF1D1B20, 0xFF49454F, 0xFF79747E, 0xFFCAC4D0,
                0xFF322F35, 0xFFF5EFF7, 0xFFD0BCFF
        };
    }

    static Md3 of(Context ctx) {
        return new Md3(ctx);
    }

    private static int c(Context ctx, int resId) {
        return ctx.getColor(resId);
    }

    int dp(float v) {
        return Math.round(v * density);
    }

    float dpf(float v) {
        return v * density;
    }

    static int withAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return (color & 0x00FFFFFF) | (a << 24);
    }

    static int blend(int c1, int c2, float t) {
        float u = 1f - t;
        int a = Math.round(Color.alpha(c1) * u + Color.alpha(c2) * t);
        int r = Math.round(Color.red(c1) * u + Color.red(c2) * t);
        int g = Math.round(Color.green(c1) * u + Color.green(c2) * t);
        int b = Math.round(Color.blue(c1) * u + Color.blue(c2) * t);
        return Color.argb(a, r, g, b);
    }

    // ---- MD3 Typography Scale ----

    void typeDisplaySmall(TextView tv) {
        applyType(tv, 34f, 40f, -0.007f, fontRegular);
        tv.setFontFeatureSettings("tnum");
    }

    void typeHeadlineMedium(TextView tv) {
        applyType(tv, 28f, 36f, 0f, fontRegular);
    }

    void typeHeadlineSmall(TextView tv) {
        applyType(tv, 24f, 32f, 0f, fontRegular);
    }

    void typeTitleLarge(TextView tv) {
        applyType(tv, 22f, 28f, 0f, fontRegular);
    }

    void typeTitleMedium(TextView tv) {
        applyType(tv, 16f, 24f, 0.0094f, fontMedium);
    }

    void typeBodyLarge(TextView tv) {
        applyType(tv, 16f, 24f, 0.031f, fontRegular);
    }

    void typeBodyMedium(TextView tv) {
        applyType(tv, 14f, 20f, 0.018f, fontRegular);
    }

    void typeBodySmall(TextView tv) {
        applyType(tv, 12f, 16f, 0.033f, fontRegular);
    }

    void typeLabelLarge(TextView tv) {
        applyType(tv, 14f, 20f, 0.0071f, fontMedium);
    }

    void typeLabelMedium(TextView tv) {
        applyType(tv, 12f, 16f, 0.042f, fontMedium);
    }

    private void applyType(TextView tv, float sizeSp, float lineHeightSp, float letterSpacing, Typeface tf) {
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTypeface(tf);
        tv.setLetterSpacing(letterSpacing);
        if (Build.VERSION.SDK_INT >= 28) {
            int lhPx = Math.round(TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP, lineHeightSp, tv.getResources().getDisplayMetrics()));
            tv.setLineHeight(lhPx);
        }
    }

    // ---- MD3 Shape & State Layer Drawables ----

    GradientDrawable roundedRect(int fill, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fill);
        gd.setCornerRadius(dpf(radiusDp));
        return gd;
    }

    GradientDrawable roundedRectStroke(int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable gd = roundedRect(fill, radiusDp);
        gd.setStroke(Math.max(1, dp(strokeDp)), stroke);
        return gd;
    }

    Drawable topRoundedSheet(int fill, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fill);
        float r = dpf(radiusDp);
        gd.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return gd;
    }

    Drawable rippleRounded(int fill, int rippleBase, float radiusDp) {
        GradientDrawable content = roundedRect(fill, radiusDp);
        GradientDrawable mask = roundedRect(Color.WHITE, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(withAlpha(rippleBase, 0.12f)), content, mask);
    }

    Drawable rippleRoundedStroke(int fill, int stroke, float strokeDp, int rippleBase, float radiusDp) {
        GradientDrawable content = roundedRectStroke(fill, stroke, strokeDp, radiusDp);
        GradientDrawable mask = roundedRect(Color.WHITE, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(withAlpha(rippleBase, 0.12f)), content, mask);
    }

    Drawable rippleBorderless(int rippleBase, float radiusDp) {
        GradientDrawable mask = roundedRect(Color.WHITE, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(withAlpha(rippleBase, 0.12f)), null, mask);
    }

    Drawable filledButton() {
        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{-android.R.attr.state_enabled},
                roundedRect(withAlpha(onSurface, 0.12f), 999f));
        sld.addState(new int[]{}, roundedRect(primary, 999f));
        GradientDrawable mask = roundedRect(Color.WHITE, 999f);
        return new RippleDrawable(ColorStateList.valueOf(withAlpha(onPrimary, 0.12f)), sld, mask);
    }

    Drawable textButton(int rippleBase) {
        return rippleBorderless(rippleBase, 999f);
    }

    Drawable circleBadge(int fill) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(fill);
        return gd;
    }
}
