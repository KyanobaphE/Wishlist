package app.wishlist.md3;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * Horizontal swipe-to-delete wrapper that plays cleanly inside a vertical ScrollView.
 * Reveals an MD3 errorContainer backdrop with an animated delete icon.
 */
final class SwipeRow extends FrameLayout {
    interface OnSwipedListener {
        void onSwiped();
    }

    private final View foreground;
    private final GradientDrawable backdrop;
    private final ImageView iconLeft;
    private final ImageView iconRight;
    private final int touchSlop;
    private final OnSwipedListener listener;

    private float downX;
    private float downY;
    private float startTx;
    private boolean dragging;
    private boolean crossedThreshold;
    private boolean dismissing;

    SwipeRow(Context ctx, Md3 md3, View foreground, OnSwipedListener listener) {
        super(ctx);
        this.foreground = foreground;
        this.listener = listener;
        this.touchSlop = ViewConfiguration.get(ctx).getScaledTouchSlop();

        // Background delete reveal (MD3 errorContainer, matching 12dp card radius).
        // Kept transparent at rest so rounded foreground corners show zero fringe.
        backdrop = md3.roundedRect(md3.errorContainer, 12f);
        backdrop.setAlpha(0);
        setBackground(backdrop);

        int iconSize = md3.dp(22);
        int sideMargin = md3.dp(20);

        iconLeft = new ImageView(ctx);
        iconLeft.setImageResource(R.drawable.ic_delete);
        iconLeft.setColorFilter(md3.onErrorContainer);
        iconLeft.setAlpha(0f);
        LayoutParams lpL = new LayoutParams(iconSize, iconSize, Gravity.START | Gravity.CENTER_VERTICAL);
        lpL.leftMargin = sideMargin;
        addView(iconLeft, lpL);

        iconRight = new ImageView(ctx);
        iconRight.setImageResource(R.drawable.ic_delete);
        iconRight.setColorFilter(md3.onErrorContainer);
        iconRight.setAlpha(0f);
        LayoutParams lpR = new LayoutParams(iconSize, iconSize, Gravity.END | Gravity.CENTER_VERTICAL);
        lpR.rightMargin = sideMargin;
        addView(iconRight, lpR);

        addView(foreground, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (dismissing) return true;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getRawX();
                downY = ev.getRawY();
                startTx = foreground.getTranslationX();
                dragging = false;
                crossedThreshold = false;
                break;
            case MotionEvent.ACTION_MOVE: {
                float dx = ev.getRawX() - downX;
                float dy = ev.getRawY() - downY;
                if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.25f) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                break;
            }
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (dismissing) return true;
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_MOVE: {
                float dx = ev.getRawX() - downX;
                if (!dragging && Math.abs(dx) > touchSlop) {
                    dragging = true;
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragging) {
                    float tx = startTx + dx;
                    foreground.setTranslationX(tx);
                    updateIcons(tx);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                getParent().requestDisallowInterceptTouchEvent(false);
                if (!dragging) return false;
                dragging = false;
                float tx = foreground.getTranslationX();
                float threshold = Math.max(1f, getWidth() * 0.34f);
                if (ev.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(tx) >= threshold) {
                    dismiss(tx > 0 ? 1f : -1f);
                } else {
                    foreground.animate()
                            .translationX(0f)
                            .setDuration(220)
                            .setInterpolator(Md3.EMPHASIZED_DECEL)
                            .setUpdateListener(a -> updateIcons(foreground.getTranslationX()))
                            .start();
                }
                return true;
            }
        }
        return super.onTouchEvent(ev);
    }

    private void updateIcons(float tx) {
        if (Math.abs(tx) < 0.5f) {
            backdrop.setAlpha(0);
            iconLeft.setAlpha(0f);
            iconRight.setAlpha(0f);
            crossedThreshold = false;
            return;
        }
        backdrop.setAlpha(255);
        float width = Math.max(1f, getWidth());
        float threshold = width * 0.34f;
        float progress = Math.min(1f, Math.abs(tx) / threshold);
        boolean over = Math.abs(tx) >= threshold;
        if (over && !crossedThreshold) {
            crossedThreshold = true;
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        } else if (!over) {
            crossedThreshold = false;
        }

        ImageView active = tx < 0 ? iconRight : iconLeft;
        ImageView other = tx < 0 ? iconLeft : iconRight;
        other.setAlpha(0f);
        active.setAlpha(progress);
        float scale = over ? 1.15f : (0.75f + 0.25f * progress);
        active.setScaleX(scale);
        active.setScaleY(scale);
    }

    private void dismiss(float dir) {
        dismissing = true;
        float targetX = dir * (getWidth() + 40f);
        foreground.animate()
                .translationX(targetX)
                .alpha(0f)
                .setDuration(190)
                .setInterpolator(Md3.EMPHASIZED_ACCEL)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        collapseAndNotify();
                    }
                })
                .start();
    }

    private void collapseAndNotify() {
        int startH = getHeight();
        ValueAnimator va = ValueAnimator.ofInt(startH, 0);
        va.setDuration(180);
        va.setInterpolator(Md3.STANDARD);
        va.addUpdateListener(a -> {
            ViewGroup.LayoutParams lp = getLayoutParams();
            if (lp != null) {
                lp.height = (int) a.getAnimatedValue();
                setLayoutParams(lp);
            }
            setAlpha(startH == 0 ? 0f : (float) (int) a.getAnimatedValue() / startH);
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (listener != null) listener.onSwiped();
            }
        });
        va.start();
    }
}
