package app.wishlist.md3;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Pixel-accurate Material Design 3 Outlined Text Field with notched floating label,
 * animated focus stroke, optional currency prefix, and error supporting text.
 */
final class Md3OutlinedField extends LinearLayout {
    private final Md3 md3;
    private final BoxContainer box;
    final EditText edit;
    private final TextView prefixView;
    private final TextView helperView;

    private final String labelText;
    private final boolean hasPrefix;
    private boolean hasError;
    private float floatProgress; // 0 = placeholder, 1 = floating in top notch
    private float focusProgress; // 0 = unfocused, 1 = focused
    private ValueAnimator floatAnim;
    private ValueAnimator focusAnim;

    Md3OutlinedField(Context ctx, Md3 md3, String label, String prefix,
                     boolean decimalNumber, int maxLength, int imeOptions) {
        super(ctx);
        this.md3 = md3;
        this.labelText = label;
        this.hasPrefix = prefix != null && !prefix.isEmpty();

        setOrientation(VERTICAL);

        box = new BoxContainer(ctx);
        LinearLayout.LayoutParams boxLp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, md3.dp(64));
        addView(box, boxLp);

        LinearLayout inner = new LinearLayout(ctx);
        inner.setOrientation(HORIZONTAL);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setPadding(md3.dp(16), md3.dp(8), md3.dp(16), 0);
        box.addView(inner, new FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        if (hasPrefix) {
            prefixView = new TextView(ctx);
            prefixView.setText(prefix);
            md3.typeBodyLarge(prefixView);
            prefixView.setTextColor(md3.onSurfaceVariant);
            prefixView.setPadding(0, 0, md3.dp(4), 0);
            prefixView.setAlpha(0f);
            prefixView.setVisibility(View.GONE);
            inner.addView(prefixView, new LinearLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        } else {
            prefixView = null;
        }

        edit = new EditText(ctx);
        edit.setBackground(null);
        md3.typeBodyLarge(edit);
        edit.setTextColor(md3.onSurface);
        edit.setHintTextColor(md3.onSurfaceVariant);
        edit.setSingleLine(true);
        edit.setPadding(0, 0, 0, 0);
        edit.setGravity(Gravity.CENTER_VERTICAL);
        edit.setImeOptions(imeOptions);
        edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        if (decimalNumber) {
            edit.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            edit.setFontFeatureSettings("tnum");
        } else {
            edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        }
        edit.setHighlightColor(Md3.withAlpha(md3.primary, 0.24f));
        if (Build.VERSION.SDK_INT >= 29) {
            GradientDrawable cursor = new GradientDrawable();
            cursor.setSize(Math.max(2, md3.dp(2)), md3.dp(22));
            cursor.setCornerRadius(md3.dpf(1));
            cursor.setColor(md3.primary);
            edit.setTextCursorDrawable(cursor);
        }
        edit.setOnFocusChangeListener((v, focused) -> updateState(true));
        edit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (hasError) setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateState(true);
            }
        });
        inner.addView(edit, new LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));

        // Clicking anywhere on box focuses input without capturing keyboard focus itself.
        // setFocusable(false) must follow setOnClickListener to override FOCUSABLE_AUTO.
        box.setOnClickListener(v -> {
            edit.requestFocus();
            edit.setSelection(edit.getText().length());
        });
        box.setFocusable(false);
        box.setFocusableInTouchMode(false);
        box.setDefaultFocusHighlightEnabled(false);

        helperView = new TextView(ctx);
        md3.typeBodySmall(helperView);
        helperView.setPadding(md3.dp(16), md3.dp(4), md3.dp(16), 0);
        helperView.setVisibility(View.INVISIBLE);
        addView(helperView, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        updateState(false);
    }

    String getText() {
        CharSequence cs = edit.getText();
        return cs == null ? "" : cs.toString();
    }

    void setText(String value) {
        edit.setText(value == null ? "" : value);
        updateState(false);
    }

    void setError(String msg) {
        if (msg == null || msg.isEmpty()) {
            hasError = false;
            helperView.setVisibility(View.INVISIBLE);
            helperView.setText("");
        } else {
            hasError = true;
            helperView.setText(msg);
            helperView.setTextColor(md3.error);
            helperView.setVisibility(View.VISIBLE);
            // Gentle horizontal error nudge
            animate().cancel();
            setTranslationX(0f);
            animate().translationX(md3.dpf(6)).setDuration(55).withEndAction(() ->
                    animate().translationX(-md3.dpf(5)).setDuration(60).withEndAction(() ->
                            animate().translationX(md3.dpf(3)).setDuration(55).withEndAction(() ->
                                    animate().translationX(0f).setDuration(60).start())
                                    .start())
                            .start())
                    .start();
        }
        box.invalidate();
    }

    private void updateState(boolean animate) {
        boolean focused = edit.hasFocus();
        boolean nonEmpty = edit.getText() != null && edit.getText().length() > 0;
        float targetFloat = (focused || nonEmpty) ? 1f : 0f;
        float targetFocus = focused ? 1f : 0f;

        if (prefixView != null) {
            prefixView.setVisibility(targetFloat > 0f ? View.VISIBLE : View.GONE);
        }

        if (!animate) {
            floatProgress = targetFloat;
            focusProgress = targetFocus;
            if (prefixView != null) prefixView.setAlpha(targetFloat);
            box.invalidate();
            return;
        }

        if (floatAnim != null) floatAnim.cancel();
        floatAnim = ValueAnimator.ofFloat(floatProgress, targetFloat);
        floatAnim.setDuration(160);
        floatAnim.setInterpolator(Md3.STANDARD);
        floatAnim.addUpdateListener(a -> {
            floatProgress = (float) a.getAnimatedValue();
            if (prefixView != null) prefixView.setAlpha(floatProgress);
            box.invalidate();
        });
        floatAnim.start();

        if (focusAnim != null) focusAnim.cancel();
        focusAnim = ValueAnimator.ofFloat(focusProgress, targetFocus);
        focusAnim.setDuration(150);
        focusAnim.setInterpolator(Md3.STANDARD);
        focusAnim.addUpdateListener(a -> {
            focusProgress = (float) a.getAnimatedValue();
            box.invalidate();
        });
        focusAnim.start();
    }

    private final class BoxContainer extends FrameLayout {
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final float topOffset;
        private final float cornerRadius;
        private final float largeTextPx;
        private final float smallTextPx;
        private final float sidePad;
        private final float notchPad;

        BoxContainer(Context ctx) {
            super(ctx);
            setWillNotDraw(false);
            borderPaint.setStyle(Paint.Style.STROKE);
            labelPaint.setTypeface(md3.fontRegular);
            topOffset = md3.dpf(8);
            cornerRadius = md3.dpf(4);
            largeTextPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16f,
                    ctx.getResources().getDisplayMetrics());
            smallTextPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12f,
                    ctx.getResources().getDisplayMetrics());
            sidePad = md3.dpf(16);
            notchPad = md3.dpf(4);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float strokeDp = 1f + 1f * focusProgress;
            float strokePx = md3.dpf(strokeDp);
            int borderColor = hasError
                    ? md3.error
                    : Md3.blend(md3.outline, md3.primary, focusProgress);
            int labelColor = hasError
                    ? md3.error
                    : Md3.blend(md3.onSurfaceVariant, md3.primary, focusProgress);

            borderPaint.setStrokeWidth(strokePx);
            borderPaint.setColor(borderColor);

            float half = strokePx * 0.5f;
            float top = topOffset + half;
            float bottom = getHeight() - half;
            float left = half;
            float right = getWidth() - half;
            rect.set(left, top, right, bottom);

            // Compute floating label geometry
            float curSize = largeTextPx + (smallTextPx - largeTextPx) * floatProgress;
            labelPaint.setTextSize(curSize);
            labelPaint.setColor(labelColor);
            labelPaint.setTypeface(floatProgress > 0.5f && focusProgress > 0.5f
                    ? md3.fontMedium : md3.fontRegular);
            float labelW = labelPaint.measureText(labelText);

            Paint.FontMetrics fm = labelPaint.getFontMetrics();
            float restBaseline = (top + bottom) * 0.5f - (fm.ascent + fm.descent) * 0.5f;
            float floatBaseline = topOffset - (fm.ascent + fm.descent) * 0.5f;
            float baseline = restBaseline + (floatBaseline - restBaseline) * floatProgress;
            float labelX = sidePad;

            // Clip out top notch cleanly where floating label sits
            canvas.save();
            if (floatProgress > 0.02f) {
                float gapL = labelX - notchPad;
                float gapR = labelX + labelW * Math.min(1f, floatProgress + 0.15f) + notchPad;
                canvas.clipOutRect(gapL, topOffset - md3.dpf(4), gapR, topOffset + md3.dpf(6));
            }
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint);
            canvas.restore();

            canvas.drawText(labelText, labelX, baseline, labelPaint);
        }
    }
}
