package app.wishlist.md3;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

/**
 * Material Design 3 Modal Bottom Sheet for adding and editing wishlist items.
 * Features scrim fade, drag-to-dismiss, notched outlined text fields,
 * validation, IME inset adjustment, and MD3 emphasized motion.
 */
final class WishSheet extends FrameLayout {
    interface Callback {
        void onSubmit(WishItem editing, String name, long priceCents);
        void onDelete(WishItem editing);
        void onDismissed();
    }

    private final Md3 md3;
    private final WishItem editing;
    private final Callback callback;
    private final View scrimView;
    private final LinearLayout sheet;
    private final Md3OutlinedField nameField;
    private final Md3OutlinedField priceField;
    private final int touchSlop;
    private final int minFlingVel;

    private int navInsetBottom;
    private int imeInsetBottom;
    private float dragStartY;
    private float dragStartTranslation;
    private boolean dragging;
    private VelocityTracker velocityTracker;
    private boolean closing;

    WishSheet(Context ctx, Md3 md3, WishItem editing, int navInsetBottom, int imeInsetBottom,
              Callback callback) {
        super(ctx);
        this.md3 = md3;
        this.editing = editing;
        this.callback = callback;
        this.navInsetBottom = navInsetBottom;
        this.imeInsetBottom = imeInsetBottom;
        this.touchSlop = ViewConfiguration.get(ctx).getScaledTouchSlop();
        this.minFlingVel = ViewConfiguration.get(ctx).getScaledMinimumFlingVelocity() * 4;

        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);

        // Backdrop scrim
        scrimView = new View(ctx);
        scrimView.setBackgroundColor(md3.scrim);
        scrimView.setAlpha(0f);
        scrimView.setOnClickListener(v -> dismiss());
        addView(scrimView, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Modal bottom sheet container (28dp top corners, surfaceContainerLow)
        sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(md3.topRoundedSheet(md3.surfaceContainerLow, 28f));
        sheet.setElevation(md3.dpf(10));
        sheet.setClickable(true);
        sheet.setFocusable(true);

        // Limit sheet width nicely on tablets/foldables (MD3 max 640dp)
        LayoutParams sheetLp = new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        sheet.setPadding(md3.dp(24), md3.dp(12), md3.dp(24), md3.dp(20) + effectiveBottomInset());
        addView(sheet, sheetLp);

        // Drag handle area (generous touch target around 32x4dp handle)
        FrameLayout handleWrap = new FrameLayout(ctx);
        LinearLayout.LayoutParams hwLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, md3.dp(24));
        handleWrap.setLayoutParams(hwLp);
        View handle = new View(ctx);
        handle.setBackground(md3.roundedRect(Md3.withAlpha(md3.onSurfaceVariant, 0.4f), 999f));
        handleWrap.addView(handle, new LayoutParams(md3.dp(32), md3.dp(4), Gravity.CENTER));
        sheet.addView(handleWrap);

        // Header title
        TextView title = new TextView(ctx);
        title.setText(editing == null ? R.string.add_wish : R.string.edit_wish);
        md3.typeHeadlineSmall(title);
        title.setTextColor(md3.onSurface);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = md3.dp(8);
        titleLp.bottomMargin = md3.dp(18);
        sheet.addView(title, titleLp);

        // Drag-to-dismiss touch listener on handle + title
        OnTouchListener dragListener = this::handleDragTouch;
        handleWrap.setOnTouchListener(dragListener);
        title.setOnTouchListener(dragListener);

        // Item name field
        nameField = new Md3OutlinedField(
                ctx, md3,
                ctx.getString(R.string.field_name),
                null,
                false,
                60,
                EditorInfo.IME_ACTION_NEXT);
        LinearLayout.LayoutParams nfLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nfLp.bottomMargin = 0;
        sheet.addView(nameField, nfLp);

        // Price field
        priceField = new Md3OutlinedField(
                ctx, md3,
                ctx.getString(R.string.field_price),
                ctx.getString(R.string.currency_symbol),
                true,
                12,
                EditorInfo.IME_ACTION_DONE);
        LinearLayout.LayoutParams pfLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pfLp.bottomMargin = md3.dp(12);
        sheet.addView(priceField, pfLp);

        // Pre-populate when editing
        if (editing != null) {
            nameField.setText(editing.name);
            priceField.setText(WishItem.formatInputPrice(editing.priceCents));
        }

        // IME actions
        nameField.edit.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT) {
                priceField.edit.requestFocus();
                priceField.edit.setSelection(priceField.edit.getText().length());
                return true;
            }
            return false;
        });
        priceField.edit.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });

        // Action buttons row
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actLp.topMargin = md3.dp(4);
        sheet.addView(actions, actLp);

        if (editing != null) {
            TextView deleteBtn = makeTextButton(ctx, R.string.action_delete, md3.error);
            deleteBtn.setOnClickListener(v -> {
                hideKeyboard();
                WishItem target = editing;
                dismiss(() -> callback.onDelete(target));
            });
            actions.addView(deleteBtn, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, md3.dp(44)));
        }

        Space spacer = new Space(ctx);
        actions.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView cancelBtn = makeTextButton(ctx, R.string.action_cancel, md3.primary);
        cancelBtn.setOnClickListener(v -> dismiss());
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, md3.dp(44));
        cancelLp.rightMargin = md3.dp(8);
        actions.addView(cancelBtn, cancelLp);

        TextView confirmBtn = new TextView(ctx);
        confirmBtn.setText(editing == null ? R.string.action_add : R.string.action_save);
        md3.typeLabelLarge(confirmBtn);
        confirmBtn.setTextColor(md3.onPrimary);
        confirmBtn.setGravity(Gravity.CENTER);
        confirmBtn.setMinWidth(md3.dp(88));
        confirmBtn.setPadding(md3.dp(24), 0, md3.dp(24), 0);
        confirmBtn.setBackground(md3.filledButton());
        confirmBtn.setClickable(true);
        confirmBtn.setFocusable(true);
        confirmBtn.setOnClickListener(v -> submit());
        actions.addView(confirmBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, md3.dp(40)));

        // Constrain max width cleanly on large screens
        int maxW = md3.dp(600);
        addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int w = r - l;
            ViewGroup.LayoutParams lp = sheet.getLayoutParams();
            int desired = w > maxW ? maxW : ViewGroup.LayoutParams.MATCH_PARENT;
            if (lp.width != desired) {
                lp.width = desired;
                sheet.setLayoutParams(lp);
            }
        });
    }

    private TextView makeTextButton(Context ctx, int textRes, int color) {
        TextView tv = new TextView(ctx);
        tv.setText(textRes);
        md3.typeLabelLarge(tv);
        tv.setTextColor(color);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(md3.dp(14), 0, md3.dp(14), 0);
        tv.setBackground(md3.textButton(color));
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    private int effectiveBottomInset() {
        return Math.max(navInsetBottom, imeInsetBottom);
    }

    void updateInsets(int navBottom, int imeBottom) {
        this.navInsetBottom = navBottom;
        this.imeInsetBottom = imeBottom;
        sheet.setPadding(md3.dp(24), md3.dp(12), md3.dp(24), md3.dp(20) + effectiveBottomInset());
    }

    void show() {
        sheet.setTranslationY(md3.dpf(420));
        scrimView.setAlpha(0f);
        post(() -> {
            int startY = Math.max(sheet.getHeight(), md3.dp(320));
            sheet.setTranslationY(startY);
            scrimView.animate()
                    .alpha(1f)
                    .setDuration(260)
                    .setInterpolator(Md3.STANDARD)
                    .start();
            sheet.animate()
                    .translationY(0f)
                    .setDuration(Md3.DUR_SHEET_IN)
                    .setInterpolator(Md3.EMPHASIZED_DECEL)
                    .withEndAction(() -> {
                        if (editing == null && !closing) {
                            nameField.edit.requestFocus();
                            showKeyboard(nameField.edit);
                        }
                    })
                    .start();
        });
    }

    void dismiss() {
        dismiss(null);
    }

    private void dismiss(Runnable after) {
        if (closing) return;
        closing = true;
        hideKeyboard();
        int targetY = Math.max(sheet.getHeight(), md3.dp(360));
        scrimView.animate()
                .alpha(0f)
                .setDuration(Md3.DUR_SHEET_OUT)
                .setInterpolator(Md3.STANDARD)
                .start();
        sheet.animate()
                .translationY(targetY)
                .setDuration(Md3.DUR_SHEET_OUT)
                .setInterpolator(Md3.EMPHASIZED_ACCEL)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        ViewGroup parent = (ViewGroup) getParent();
                        if (parent != null) parent.removeView(WishSheet.this);
                        if (after != null) after.run();
                        if (callback != null) callback.onDismissed();
                    }
                })
                .start();
    }

    private void submit() {
        String name = nameField.getText().trim();
        String rawPrice = priceField.getText();
        boolean valid = true;

        if (name.isEmpty()) {
            nameField.setError(getContext().getString(R.string.err_name_empty));
            nameField.edit.requestFocus();
            valid = false;
        }
        long cents = WishItem.parsePriceToCents(rawPrice);
        if (cents < 0) {
            priceField.setError(getContext().getString(R.string.err_price_invalid));
            if (valid) priceField.edit.requestFocus();
            valid = false;
        }
        if (!valid) return;

        hideKeyboard();
        WishItem target = editing;
        long finalCents = cents;
        dismiss(() -> callback.onSubmit(target, name, finalCents));
    }

    private boolean handleDragTouch(View v, MotionEvent ev) {
        if (closing) return false;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                dragStartY = ev.getRawY();
                dragStartTranslation = sheet.getTranslationY();
                dragging = false;
                if (velocityTracker == null) {
                    velocityTracker = VelocityTracker.obtain();
                } else {
                    velocityTracker.clear();
                }
                velocityTracker.addMovement(ev);
                return true;
            case MotionEvent.ACTION_MOVE: {
                if (velocityTracker != null) velocityTracker.addMovement(ev);
                float dy = ev.getRawY() - dragStartY;
                if (!dragging && Math.abs(dy) > touchSlop) {
                    dragging = true;
                }
                if (dragging) {
                    float next = Math.max(0f, dragStartTranslation + dy);
                    sheet.setTranslationY(next);
                    float h = Math.max(1f, sheet.getHeight());
                    scrimView.setAlpha(Math.max(0f, 1f - next / h));
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                float velY = 0f;
                if (velocityTracker != null) {
                    velocityTracker.addMovement(ev);
                    velocityTracker.computeCurrentVelocity(1000);
                    velY = velocityTracker.getYVelocity();
                    velocityTracker.recycle();
                    velocityTracker = null;
                }
                float ty = sheet.getTranslationY();
                float h = Math.max(1f, sheet.getHeight());
                if (ev.getActionMasked() == MotionEvent.ACTION_UP
                        && (ty > h * 0.28f || velY > minFlingVel)) {
                    dismiss();
                } else {
                    scrimView.animate().alpha(1f).setDuration(180).start();
                    sheet.animate()
                            .translationY(0f)
                            .setDuration(220)
                            .setInterpolator(Md3.EMPHASIZED_DECEL)
                            .start();
                }
                dragging = false;
                return true;
            }
        }
        return false;
    }

    private void showKeyboard(View target) {
        InputMethodManager imm = (InputMethodManager)
                getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(target, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager)
                getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(getWindowToken(), 0);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
        super.onDetachedFromWindow();
    }
}
