package app.wishlist.md3;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Wishlist — Minimal, modern, zero-dependency Material Design 3 Android app.
 */
public final class MainActivity extends Activity {
    private static final int FILTER_ALL = 0;
    private static final int FILTER_PENDING = 1;
    private static final int FILTER_BOUGHT = 2;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<WishItem> items = new ArrayList<>();

    private Md3 md3;
    private WishStore store;
    private int sortMode = WishStore.SORT_NEWEST;
    private int filterMode = FILTER_ALL;
    private boolean showBoughtSummary;
    private boolean lastDark;

    private int statusInsetTop;
    private int navInsetBottom;
    private int sideInsetLeft;
    private int sideInsetRight;
    private int imeInsetBottom;

    // Core views
    private FrameLayout root;
    private FrameLayout contentLayer;
    private FrameLayout overlayLayer;
    private LinearLayout topBar;
    private TextView collapsedTitle;
    private ScrollView scrollView;
    private LinearLayout scrollContent;
    private TextView largeTitle;
    private LinearLayout summaryCard;
    private TextView summaryLabel;
    private TextView summaryTotal;
    private TextView summaryBadge;
    private FrameLayout trackWrap;
    private View progressTrack;
    private View progressFill;
    private LinearLayout metaRow;
    private TextView progressLeft;
    private TextView progressRight;
    private LinearLayout chipRow;
    private LinearLayout listContainer;
    private LinearLayout emptyState;
    private ImageView emptyIcon;
    private TextView emptyTitle;
    private TextView emptySub;
    private View bottomFade;
    private LinearLayout addFab;
    private FrameLayout snackbar;
    private TextView snackbarMsg;
    private TextView snackbarAction;

    // Transient UI overlays
    private WishSheet activeSheet;
    private FrameLayout activeDialog;
    private PopupWindow activeMenu;
    private Runnable pendingSnackDismiss;
    private Runnable pendingUndo;
    private long justAddedId = -1L;
    private float currentProgress = -1f;
    private ValueAnimator progressAnim;
    private Object backCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            md3 = Md3.of(this);
            lastDark = md3.isDark;
            store = new WishStore(this);
            sortMode = store.loadSort();
            items.addAll(store.load());

            buildUi();
            setupEdgeToEdge();
            bindInsets();
            registerBackHandler();
            refreshAll(false);
        } catch (Throwable t) {
            showFatalFallback(t);
        }
    }

    private void showFatalFallback(Throwable t) {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF141218);
        TextView tv = new TextView(this);
        tv.setTextColor(0xFFE6E0E9);
        tv.setTextIsSelectable(true);
        int pad = Math.round(20f * getResources().getDisplayMetrics().density);
        tv.setPadding(pad, pad * 2, pad, pad * 2);
        tv.setText("Wishlist startup error\n"
                + "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + Build.MANUFACTURER + " " + Build.MODEL + "\n\n"
                + android.util.Log.getStackTraceString(t));
        sv.addView(tv);
        setContentView(sv);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        boolean dark = (newConfig.uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        if (dark != lastDark) {
            recreate();
        }
    }

    @Override
    protected void onDestroy() {
        if (pendingSnackDismiss != null) handler.removeCallbacks(pendingSnackDismiss);
        if (activeMenu != null) {
            activeMenu.dismiss();
            activeMenu = null;
        }
        if (Build.VERSION.SDK_INT >= 33 && backCallback != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                    (OnBackInvokedCallback) backCallback);
        }
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (!handleBack()) {
            super.onBackPressed();
        }
    }

    private boolean handleBack() {
        if (activeMenu != null && activeMenu.isShowing()) {
            activeMenu.dismiss();
            return true;
        }
        if (activeDialog != null) {
            dismissDialog();
            return true;
        }
        if (activeSheet != null) {
            activeSheet.dismiss();
            return true;
        }
        return false;
    }

    private void registerBackHandler() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                OnBackInvokedDispatcher disp = getOnBackInvokedDispatcher();
                if (disp != null) {
                    OnBackInvokedCallback cb = () -> {
                        if (!handleBack()) {
                            finish();
                        }
                    };
                    backCallback = cb;
                    disp.registerOnBackInvokedCallback(
                            OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void setupEdgeToEdge() {
        try {
            Window w = getWindow();
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
            if (Build.VERSION.SDK_INT >= 29) {
                w.setNavigationBarContrastEnforced(false);
                w.setStatusBarContrastEnforced(false);
            }
            if (Build.VERSION.SDK_INT >= 30) {
                w.setDecorFitsSystemWindows(false);
                View decor = w.getDecorView();
                WindowInsetsController ctrl = decor != null ? decor.getWindowInsetsController() : null;
                if (ctrl != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    ctrl.setSystemBarsAppearance(md3.isDark ? 0 : mask, mask);
                }
            } else {
                int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
                if (!md3.isDark) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                            | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                w.getDecorView().setSystemUiVisibility(flags);
            }
        } catch (Throwable ignored) {
            // Fall back safely on OEM skins with restricted window inset APIs
        }
    }

    private void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(md3.surface);
        setContentView(root);

        // Separate content and overlay layers so FAB/Snackbar shadows stay cleanly
        // beneath sheet/dialog scrims across all Android versions.
        contentLayer = new FrameLayout(this);
        root.addView(contentLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        overlayLayer = new FrameLayout(this);
        root.addView(overlayLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Scrollable content sits underneath the pinned Top App Bar
        scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        scrollView.setClipToPadding(false);
        contentLayer.addView(scrollView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Center column (max 640dp on tablets/foldables)
        FrameLayout columnWrap = new FrameLayout(this);
        scrollView.addView(columnWrap, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        scrollContent = new LinearLayout(this);
        scrollContent.setOrientation(LinearLayout.VERTICAL);
        scrollContent.setClipChildren(false);
        scrollContent.setClipToPadding(false);
        FrameLayout.LayoutParams scLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL);
        columnWrap.addView(scrollContent, scLp);

        int maxColW = md3.dp(640);
        columnWrap.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int w = r - l;
            ViewGroup.LayoutParams lp = scrollContent.getLayoutParams();
            int desired = w > maxColW ? maxColW : ViewGroup.LayoutParams.MATCH_PARENT;
            if (lp.width != desired) {
                lp.width = desired;
                scrollContent.setLayoutParams(lp);
            }
        });

        // Expanded MD3 Medium Top App Bar headline
        largeTitle = new TextView(this);
        largeTitle.setText(R.string.app_name);
        md3.typeHeadlineMedium(largeTitle);
        largeTitle.setTextColor(md3.onSurface);
        LinearLayout.LayoutParams ltLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ltLp.topMargin = md3.dp(4);
        ltLp.bottomMargin = md3.dp(16);
        scrollContent.addView(largeTitle, ltLp);

        // Hero MD3 Tonal Summary Card
        buildSummaryCard();

        // Filter Chips row
        chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crLp.topMargin = md3.dp(12);
        crLp.bottomMargin = md3.dp(6);
        scrollContent.addView(chipRow, crLp);

        // Wishlist item list container
        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.setClipChildren(false);
        listContainer.setClipToPadding(false);
        scrollContent.addView(listContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Empty state
        buildEmptyState();

        // Pinned MD3 Top App Bar (blends surface -> surfaceContainer on scroll)
        buildTopBar();

        // Subtle bottom fade gradient behind the floating Add button
        bottomFade = new View(this);
        GradientDrawable fade = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Md3.withAlpha(md3.surface, 0f), Md3.withAlpha(md3.surface, 0.94f), md3.surface});
        bottomFade.setBackground(fade);
        contentLayer.addView(bottomFade, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, md3.dp(104), Gravity.BOTTOM));

        // Bottom Add button (MD3 Extended FAB)
        buildAddFab();

        // Floating MD3 Undo Snackbar
        buildSnackbar();

        // Scroll-under tint & collapsing title crossfade
        scrollView.setOnScrollChangeListener((v, sx, sy, osx, osy) -> updateTopBarScroll(sy));
    }

    private void buildTopBar() {
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(md3.surface);
        topBar.setClickable(true);
        topBar.setPadding(md3.dp(16), 0, md3.dp(4), 0);

        collapsedTitle = new TextView(this);
        collapsedTitle.setText(R.string.app_name);
        md3.typeTitleLarge(collapsedTitle);
        collapsedTitle.setTextColor(md3.onSurface);
        collapsedTitle.setAlpha(0f);
        topBar.addView(collapsedTitle, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView moreBtn = new ImageView(this);
        moreBtn.setImageResource(R.drawable.ic_more);
        moreBtn.setColorFilter(md3.onSurfaceVariant);
        moreBtn.setScaleType(ImageView.ScaleType.CENTER);
        moreBtn.setBackground(md3.rippleBorderless(md3.onSurfaceVariant, 999f));
        moreBtn.setContentDescription(getString(R.string.menu_more));
        moreBtn.setClickable(true);
        moreBtn.setFocusable(true);
        moreBtn.setOnClickListener(this::showOverflowMenu);
        topBar.addView(moreBtn, new LinearLayout.LayoutParams(md3.dp(48), md3.dp(48)));

        contentLayer.addView(topBar, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, md3.dp(56), Gravity.TOP));
    }

    private void buildSummaryCard() {
        summaryCard = new LinearLayout(this);
        summaryCard.setOrientation(LinearLayout.VERTICAL);
        summaryCard.setBackground(md3.rippleRounded(md3.primaryContainer, md3.onPrimaryContainer, 24f));
        summaryCard.setPadding(md3.dp(20), md3.dp(18), md3.dp(20), md3.dp(18));
        summaryCard.setDefaultFocusHighlightEnabled(false);
        summaryCard.setOnClickListener(v -> toggleSummaryMode(v));
        summaryCard.setClickable(false);
        summaryCard.setFocusable(false);
        scrollContent.addView(summaryCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.TOP);
        summaryCard.addView(topRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout leftCol = new LinearLayout(this);
        leftCol.setOrientation(LinearLayout.VERTICAL);
        topRow.addView(leftCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        summaryLabel = new TextView(this);
        md3.typeLabelLarge(summaryLabel);
        summaryLabel.setTextColor(Md3.withAlpha(md3.onPrimaryContainer, 0.8f));
        leftCol.addView(summaryLabel);

        summaryTotal = new TextView(this);
        md3.typeDisplaySmall(summaryTotal);
        summaryTotal.setTextColor(md3.onPrimaryContainer);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = md3.dp(4);
        leftCol.addView(summaryTotal, stLp);

        summaryBadge = new TextView(this);
        md3.typeLabelMedium(summaryBadge);
        summaryBadge.setTextColor(md3.onPrimaryContainer);
        summaryBadge.setBackground(md3.roundedRect(Md3.withAlpha(md3.primary, 0.14f), 999f));
        summaryBadge.setPadding(md3.dp(12), md3.dp(5), md3.dp(12), md3.dp(5));
        topRow.addView(summaryBadge, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Linear progress bar (MD3 4dp rounded cap)
        trackWrap = new FrameLayout(this);
        LinearLayout.LayoutParams twLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, md3.dp(4));
        twLp.topMargin = md3.dp(16);
        summaryCard.addView(trackWrap, twLp);

        progressTrack = new View(this);
        progressTrack.setBackground(md3.roundedRect(Md3.withAlpha(md3.onPrimaryContainer, 0.14f), 999f));
        trackWrap.addView(progressTrack, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        progressFill = new View(this);
        progressFill.setBackground(md3.roundedRect(md3.primary, 999f));
        trackWrap.addView(progressFill, new FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT));

        trackWrap.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                applyProgressWidth(Math.max(0f, currentProgress)));

        // Progress captions
        metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mrLp.topMargin = md3.dp(8);
        summaryCard.addView(metaRow, mrLp);

        progressLeft = new TextView(this);
        md3.typeBodySmall(progressLeft);
        progressLeft.setTextColor(Md3.withAlpha(md3.onPrimaryContainer, 0.78f));
        metaRow.addView(progressLeft, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        progressRight = new TextView(this);
        md3.typeBodySmall(progressRight);
        progressRight.setFontFeatureSettings("tnum");
        progressRight.setTextColor(Md3.withAlpha(md3.onPrimaryContainer, 0.78f));
        metaRow.addView(progressRight, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void buildEmptyState() {
        emptyState = new LinearLayout(this);
        emptyState.setOrientation(LinearLayout.VERTICAL);
        emptyState.setGravity(Gravity.CENTER_HORIZONTAL);
        emptyState.setPadding(md3.dp(24), md3.dp(48), md3.dp(24), md3.dp(48));

        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(md3.circleBadge(md3.surfaceContainerHigh));
        emptyIcon = new ImageView(this);
        emptyIcon.setImageResource(R.drawable.ic_sparkle);
        emptyIcon.setColorFilter(md3.primary);
        badge.addView(emptyIcon, new FrameLayout.LayoutParams(
                md3.dp(36), md3.dp(36), Gravity.CENTER));
        emptyState.addView(badge, new LinearLayout.LayoutParams(md3.dp(72), md3.dp(72)));

        emptyTitle = new TextView(this);
        md3.typeTitleMedium(emptyTitle);
        emptyTitle.setTextColor(md3.onSurface);
        emptyTitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etLp.topMargin = md3.dp(16);
        emptyState.addView(emptyTitle, etLp);

        emptySub = new TextView(this);
        md3.typeBodyMedium(emptySub);
        emptySub.setTextColor(md3.onSurfaceVariant);
        emptySub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams esLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        esLp.topMargin = md3.dp(6);
        emptyState.addView(emptySub, esLp);

        scrollContent.addView(emptyState, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void buildAddFab() {
        addFab = new LinearLayout(this);
        addFab.setOrientation(LinearLayout.HORIZONTAL);
        addFab.setGravity(Gravity.CENTER);
        addFab.setBackground(md3.rippleRounded(md3.primary, md3.onPrimary, 16f));
        addFab.setElevation(md3.dpf(6));
        addFab.setMinimumWidth(md3.dp(148));
        addFab.setPadding(md3.dp(20), 0, md3.dp(24), 0);
        addFab.setClickable(true);
        addFab.setFocusable(true);
        addFab.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            openSheet(null);
        });

        ImageView plus = new ImageView(this);
        plus.setImageResource(R.drawable.ic_add);
        plus.setColorFilter(md3.onPrimary);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(md3.dp(22), md3.dp(22));
        pLp.rightMargin = md3.dp(10);
        addFab.addView(plus, pLp);

        TextView label = new TextView(this);
        label.setText(R.string.add_wish);
        md3.typeLabelLarge(label);
        label.setTextColor(md3.onPrimary);
        addFab.addView(label, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams fabLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                md3.dp(56),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        fabLp.bottomMargin = md3.dp(20);
        contentLayer.addView(addFab, fabLp);
    }

    private void buildSnackbar() {
        snackbar = new FrameLayout(this);
        snackbar.setVisibility(View.GONE);
        snackbar.setElevation(md3.dpf(8));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.HORIZONTAL);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setBackground(md3.roundedRect(md3.inverseSurface, 4f));
        inner.setMinimumHeight(md3.dp(48));
        inner.setPadding(md3.dp(16), md3.dp(10), md3.dp(8), md3.dp(10));

        snackbarMsg = new TextView(this);
        md3.typeBodyMedium(snackbarMsg);
        snackbarMsg.setTextColor(md3.inverseOnSurface);
        snackbarMsg.setMaxLines(2);
        snackbarMsg.setEllipsize(TextUtils.TruncateAt.END);
        inner.addView(snackbarMsg, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        snackbarAction = new TextView(this);
        md3.typeLabelLarge(snackbarAction);
        snackbarAction.setTextColor(md3.inversePrimary);
        snackbarAction.setPadding(md3.dp(12), md3.dp(8), md3.dp(12), md3.dp(8));
        snackbarAction.setBackground(md3.textButton(md3.inversePrimary));
        snackbarAction.setClickable(true);
        snackbarAction.setFocusable(true);
        snackbarAction.setOnClickListener(v -> {
            Runnable action = pendingUndo;
            pendingUndo = null;
            hideSnackbar();
            if (action != null) action.run();
        });
        inner.addView(snackbarAction, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        snackbar.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams sLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        sLp.leftMargin = md3.dp(16);
        sLp.rightMargin = md3.dp(16);
        sLp.bottomMargin = md3.dp(92);
        contentLayer.addView(snackbar, sLp);
    }

    private void bindInsets() {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int oldTop = statusInsetTop;
            int oldNav = navInsetBottom;
            int oldLeft = sideInsetLeft;
            int oldRight = sideInsetRight;
            int oldIme = imeInsetBottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                statusInsetTop = sys.top;
                navInsetBottom = sys.bottom;
                sideInsetLeft = sys.left;
                sideInsetRight = sys.right;
                imeInsetBottom = ime.bottom;
            } else {
                applyLegacyInsets(insets);
            }
            if (oldTop != statusInsetTop || oldNav != navInsetBottom
                    || oldLeft != sideInsetLeft || oldRight != sideInsetRight
                    || oldIme != imeInsetBottom) {
                applyLayoutInsets();
            }
            return insets;
        });
    }

    @SuppressWarnings("deprecation")
    private void applyLegacyInsets(WindowInsets insets) {
        statusInsetTop = insets.getSystemWindowInsetTop();
        int rawBottom = insets.getSystemWindowInsetBottom();
        sideInsetLeft = insets.getSystemWindowInsetLeft();
        sideInsetRight = insets.getSystemWindowInsetRight();
        // On pre-30, large bottom inset indicates the IME keyboard is open
        if (rawBottom > md3.dp(120)) {
            imeInsetBottom = rawBottom;
        } else {
            navInsetBottom = rawBottom;
            imeInsetBottom = 0;
        }
    }

    private void applyLayoutInsets() {
        int barH = md3.dp(56) + statusInsetTop;
        FrameLayout.LayoutParams topLp = (FrameLayout.LayoutParams) topBar.getLayoutParams();
        topLp.height = barH;
        topBar.setLayoutParams(topLp);
        topBar.setPadding(md3.dp(16) + sideInsetLeft, statusInsetTop,
                md3.dp(4) + sideInsetRight, 0);

        scrollContent.setPadding(
                md3.dp(16) + sideInsetLeft,
                barH,
                md3.dp(16) + sideInsetRight,
                md3.dp(108) + navInsetBottom);

        FrameLayout.LayoutParams fabLp = (FrameLayout.LayoutParams) addFab.getLayoutParams();
        fabLp.bottomMargin = md3.dp(20) + navInsetBottom;
        addFab.setLayoutParams(fabLp);

        FrameLayout.LayoutParams fadeLp = (FrameLayout.LayoutParams) bottomFade.getLayoutParams();
        fadeLp.height = md3.dp(104) + navInsetBottom;
        bottomFade.setLayoutParams(fadeLp);

        FrameLayout.LayoutParams sLp = (FrameLayout.LayoutParams) snackbar.getLayoutParams();
        sLp.bottomMargin = md3.dp(92) + navInsetBottom;
        sLp.leftMargin = md3.dp(16) + sideInsetLeft;
        sLp.rightMargin = md3.dp(16) + sideInsetRight;
        snackbar.setLayoutParams(sLp);

        if (activeSheet != null) {
            activeSheet.updateInsets(navInsetBottom, imeInsetBottom);
        }
    }

    private void updateTopBarScroll(int scrollY) {
        float t = Math.max(0f, Math.min(1f, (scrollY - md3.dpf(6)) / md3.dpf(42)));
        topBar.setBackgroundColor(Md3.blend(md3.surface, md3.surfaceContainer, t));
        collapsedTitle.setAlpha(Math.max(0f, (t - 0.35f) / 0.65f));
        largeTitle.setAlpha(1f - Math.min(1f, t * 1.15f));
    }

    // ---- Rendering & State ----

    private void refreshAll(boolean animateProgress) {
        sortItems();
        renderSummary(animateProgress);
        renderChips();
        renderList();
    }

    private void sortItems() {
        Collections.sort(items, (a, b) -> {
            // Keep pending items slightly above bought items only in ALL filter?
            // Keeping strict user-selected sort feels predictable; bought items remain clearly muted.
            if (sortMode == WishStore.SORT_PRICE_DESC) {
                int cmp = Long.compare(b.priceCents, a.priceCents);
                if (cmp != 0) return cmp;
            } else if (sortMode == WishStore.SORT_PRICE_ASC) {
                int cmp = Long.compare(a.priceCents, b.priceCents);
                if (cmp != 0) return cmp;
            }
            int tCmp = Long.compare(b.createdAt, a.createdAt);
            if (tCmp != 0) return tCmp;
            return Long.compare(b.id, a.id);
        });
    }

    private void toggleSummaryMode(View v) {
        boolean hasPending = false;
        for (WishItem item : items) {
            if (!item.purchased) {
                hasPending = true;
                break;
            }
        }
        if (!hasPending) return;
        v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        showBoughtSummary = !showBoughtSummary;

        summaryLabel.animate().cancel();
        summaryTotal.animate().cancel();
        summaryLabel.animate().alpha(0f).setDuration(90).setInterpolator(Md3.STANDARD).start();
        summaryTotal.animate().alpha(0f).translationY(-md3.dpf(4)).setDuration(90)
                .setInterpolator(Md3.STANDARD)
                .withEndAction(() -> {
                    renderSummary(false);
                    summaryLabel.setAlpha(0f);
                    summaryTotal.setAlpha(0f);
                    summaryTotal.setTranslationY(md3.dpf(4));
                    summaryLabel.animate().alpha(1f).setDuration(160)
                            .setInterpolator(Md3.EMPHASIZED_DECEL).start();
                    summaryTotal.animate().alpha(1f).translationY(0f).setDuration(160)
                            .setInterpolator(Md3.EMPHASIZED_DECEL).start();
                })
                .start();
    }

    private void renderSummary(boolean animate) {
        String cur = getString(R.string.currency_symbol);
        long pendingTotal = 0L;
        long boughtTotal = 0L;
        int pendingCount = 0;
        int boughtCount = 0;
        for (WishItem item : items) {
            if (item.purchased) {
                boughtTotal += item.priceCents;
                boughtCount++;
            } else {
                pendingTotal += item.priceCents;
                pendingCount++;
            }
        }
        int total = items.size();
        boolean allDone = total > 0 && pendingCount == 0;
        if (pendingCount == 0) {
            showBoughtSummary = false;
        }
        boolean showingBought = allDone || (showBoughtSummary && pendingCount > 0);
        summaryCard.setClickable(pendingCount > 0);
        summaryCard.setFocusable(pendingCount > 0);

        if (allDone) {
            summaryLabel.setText(R.string.summary_all_bought);
        } else if (showingBought) {
            summaryLabel.setText(R.string.summary_bought_title);
        } else {
            summaryLabel.setText(R.string.summary_pending_total);
        }
        summaryTotal.setText(WishItem.formatPrice(showingBought ? boughtTotal : pendingTotal, cur));

        if (total == 0) {
            summaryBadge.setVisibility(View.GONE);
            trackWrap.setVisibility(View.GONE);
            metaRow.setVisibility(View.GONE);
        } else {
            summaryBadge.setVisibility(pendingCount > 0 ? View.VISIBLE : View.GONE);
            if (showingBought) {
                summaryBadge.setText(getString(R.string.summary_bought_count, boughtCount));
            } else {
                summaryBadge.setText(getString(R.string.summary_pending_count, pendingCount));
            }
            trackWrap.setVisibility(View.VISIBLE);
            metaRow.setVisibility(View.VISIBLE);
            progressLeft.setText(getString(R.string.summary_progress, boughtCount, total));
            if (showingBought && pendingCount > 0) {
                progressRight.setText(getString(R.string.summary_pending_right,
                        WishItem.formatPrice(pendingTotal, cur)));
            } else {
                progressRight.setText(getString(R.string.summary_bought_total,
                        WishItem.formatPrice(boughtTotal, cur)));
            }
        }

        float target = total == 0 ? 0f : (float) boughtCount / (float) total;
        if (!animate || currentProgress < 0f) {
            currentProgress = target;
            applyProgressWidth(target);
        } else {
            if (progressAnim != null) progressAnim.cancel();
            progressAnim = ValueAnimator.ofFloat(currentProgress, target);
            progressAnim.setDuration(Md3.DUR_MEDIUM);
            progressAnim.setInterpolator(Md3.EMPHASIZED_DECEL);
            progressAnim.addUpdateListener(a -> {
                currentProgress = (float) a.getAnimatedValue();
                applyProgressWidth(currentProgress);
            });
            progressAnim.start();
        }
    }

    private void applyProgressWidth(float progress) {
        int fullW = progressTrack.getWidth();
        if (fullW <= 0) return;
        ViewGroup.LayoutParams lp = progressFill.getLayoutParams();
        int desired = Math.round(fullW * Math.max(0f, Math.min(1f, progress)));
        if (lp.width != desired) {
            lp.width = desired;
            progressFill.setLayoutParams(lp);
        }
    }

    private void renderChips() {
        chipRow.removeAllViews();
        int pendingCount = 0;
        int boughtCount = 0;
        for (WishItem item : items) {
            if (item.purchased) boughtCount++;
            else pendingCount++;
        }
        addChip(FILTER_ALL, getString(R.string.filter_all), items.size());
        addChip(FILTER_PENDING, getString(R.string.filter_pending), pendingCount);
        addChip(FILTER_BOUGHT, getString(R.string.filter_bought), boughtCount);
    }

    private void addChip(int mode, String label, int count) {
        boolean selected = filterMode == mode;

        // 48dp tall touch wrapper for MD3 accessibility target around 32dp visual chip
        FrameLayout wrap = new FrameLayout(this);
        wrap.setMinimumHeight(md3.dp(48));
        wrap.setClickable(true);
        wrap.setFocusable(true);
        wrap.setDefaultFocusHighlightEnabled(false);
        wrap.setOnClickListener(v -> {
            if (filterMode != mode) {
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                filterMode = mode;
                renderChips();
                renderList();
            }
        });

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(md3.dp(selected ? 10 : 14), 0, md3.dp(14), 0);
        if (selected) {
            pill.setBackground(md3.rippleRounded(
                    md3.secondaryContainer, md3.onSecondaryContainer, 8f));
        } else {
            pill.setBackground(md3.rippleRoundedStroke(
                    Color.TRANSPARENT, md3.outline, 1f, md3.onSurface, 8f));
        }

        if (selected) {
            ImageView check = new ImageView(this);
            check.setImageResource(R.drawable.ic_check);
            check.setColorFilter(md3.onSecondaryContainer);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(md3.dp(16), md3.dp(16));
            cLp.rightMargin = md3.dp(6);
            pill.addView(check, cLp);
        }

        TextView tv = new TextView(this);
        tv.setText(count > 0 ? label + " " + count : label);
        md3.typeLabelLarge(tv);
        tv.setFontFeatureSettings("tnum");
        tv.setTextColor(selected ? md3.onSecondaryContainer : md3.onSurfaceVariant);
        pill.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        wrap.addView(pill, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, md3.dp(32), Gravity.CENTER_VERTICAL));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, md3.dp(48));
        lp.rightMargin = md3.dp(8);
        chipRow.addView(wrap, lp);
    }

    private void renderList() {
        listContainer.removeAllViews();
        List<WishItem> visible = new ArrayList<>();
        for (WishItem item : items) {
            if (filterMode == FILTER_PENDING && item.purchased) continue;
            if (filterMode == FILTER_BOUGHT && !item.purchased) continue;
            visible.add(item);
        }

        if (visible.isEmpty()) {
            listContainer.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
            if (items.isEmpty()) {
                emptyTitle.setText(R.string.empty_title);
                emptySub.setText(R.string.empty_body);
            } else if (filterMode == FILTER_PENDING) {
                emptyTitle.setText(R.string.empty_filter_pending);
                emptySub.setText(R.string.empty_filter_sub);
            } else {
                emptyTitle.setText(R.string.empty_filter_bought);
                emptySub.setText(R.string.empty_filter_sub);
            }
            return;
        }

        emptyState.setVisibility(View.GONE);
        listContainer.setVisibility(View.VISIBLE);
        String cur = getString(R.string.currency_symbol);

        for (int i = 0; i < visible.size(); i++) {
            WishItem item = visible.get(i);
            View card = buildItemCard(item, cur);
            SwipeRow row = new SwipeRow(this, md3, card, () -> deleteItemWithUndo(item));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = md3.dp(8);
            listContainer.addView(row, lp);
            if (item.id == justAddedId) {
                justAddedId = -1L;
                row.setAlpha(0f);
                row.setTranslationY(md3.dpf(14));
                row.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(240)
                        .setInterpolator(Md3.EMPHASIZED_DECEL)
                        .start();
            }
        }
    }

    private View buildItemCard(WishItem item, String currency) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setMinimumHeight(md3.dp(68));
        card.setBackground(md3.rippleRounded(md3.surfaceContainer, md3.onSurface, 12f));
        card.setPadding(md3.dp(6), md3.dp(10), md3.dp(16), md3.dp(10));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> openSheet(item));

        // 48dp circular MD3 check button
        FrameLayout checkTap = new FrameLayout(this);
        checkTap.setBackground(md3.rippleBorderless(md3.primary, 999f));
        checkTap.setClickable(true);
        checkTap.setFocusable(true);
        checkTap.setContentDescription(getString(
                item.purchased ? R.string.cd_mark_pending : R.string.cd_mark_bought));

        FrameLayout checkCircle = new FrameLayout(this);
        ImageView checkIcon = new ImageView(this);
        checkIcon.setImageResource(R.drawable.ic_check);
        checkIcon.setColorFilter(md3.onPrimary);
        checkCircle.addView(checkIcon, new FrameLayout.LayoutParams(
                md3.dp(15), md3.dp(15), Gravity.CENTER));
        applyCheckVisual(checkCircle, checkIcon, item.purchased);

        checkTap.addView(checkCircle, new FrameLayout.LayoutParams(
                md3.dp(22), md3.dp(22), Gravity.CENTER));

        checkTap.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            item.purchased = !item.purchased;
            store.save(items);
            checkCircle.animate().cancel();
            checkCircle.setScaleX(0.78f);
            checkCircle.setScaleY(0.78f);
            applyCheckVisual(checkCircle, checkIcon, item.purchased);
            checkCircle.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(220)
                    .setInterpolator(Md3.EMPHASIZED_DECEL)
                    .withEndAction(() -> refreshAll(true))
                    .start();
        });
        card.addView(checkTap, new LinearLayout.LayoutParams(md3.dp(48), md3.dp(48)));

        // Name + quiet metadata
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        infoLp.leftMargin = md3.dp(4);
        infoLp.rightMargin = md3.dp(12);
        card.addView(info, infoLp);

        TextView nameTv = new TextView(this);
        nameTv.setText(item.name);
        md3.typeTitleMedium(nameTv);
        nameTv.setMaxLines(2);
        nameTv.setEllipsize(TextUtils.TruncateAt.END);
        if (item.purchased) {
            nameTv.setTextColor(Md3.withAlpha(md3.onSurfaceVariant, 0.65f));
            nameTv.setPaintFlags(nameTv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            nameTv.setTextColor(md3.onSurface);
        }
        info.addView(nameTv);

        TextView metaTv = new TextView(this);
        String dateStr = WishItem.formatDate(this, item.createdAt);
        metaTv.setText(item.purchased
                ? getString(R.string.status_bought) + " · " + dateStr
                : dateStr);
        md3.typeBodySmall(metaTv);
        metaTv.setTextColor(Md3.withAlpha(md3.onSurfaceVariant, item.purchased ? 0.55f : 0.78f));
        LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        metaLp.topMargin = md3.dp(2);
        info.addView(metaTv, metaLp);

        // Price (tabular numerals)
        TextView priceTv = new TextView(this);
        priceTv.setText(WishItem.formatPrice(item.priceCents, currency));
        md3.typeTitleMedium(priceTv);
        priceTv.setFontFeatureSettings("tnum");
        if (item.purchased) {
            priceTv.setTextColor(Md3.withAlpha(md3.onSurfaceVariant, 0.6f));
            priceTv.setPaintFlags(priceTv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            priceTv.setTextColor(md3.primary);
        }
        card.addView(priceTv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        return card;
    }

    private void applyCheckVisual(FrameLayout circle, ImageView icon, boolean checked) {
        if (checked) {
            circle.setBackground(md3.circleBadge(md3.primary));
            icon.setVisibility(View.VISIBLE);
        } else {
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setColor(Color.TRANSPARENT);
            ring.setStroke(Math.max(1, md3.dp(2)), md3.outline);
            circle.setBackground(ring);
            icon.setVisibility(View.GONE);
        }
    }

    // ---- Add / Edit Sheet ----

    private void openSheet(WishItem editing) {
        if (activeSheet != null) return;
        activeSheet = new WishSheet(this, md3, editing, navInsetBottom, imeInsetBottom,
                new WishSheet.Callback() {
                    @Override
                    public void onSubmit(WishItem target, String name, long priceCents) {
                        if (target == null) {
                            WishItem created = new WishItem(
                                    store.nextId(items), name, priceCents, false,
                                    System.currentTimeMillis());
                            items.add(0, created);
                            justAddedId = created.id;
                            if (filterMode == FILTER_BOUGHT) {
                                filterMode = FILTER_ALL;
                            }
                        } else {
                            target.name = name;
                            target.priceCents = priceCents;
                        }
                        store.save(items);
                        refreshAll(true);
                    }

                    @Override
                    public void onDelete(WishItem target) {
                        deleteItemWithUndo(target);
                    }

                    @Override
                    public void onDismissed() {
                        activeSheet = null;
                    }
                });
        overlayLayer.addView(activeSheet, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        activeSheet.show();
    }

    private void deleteItemWithUndo(WishItem target) {
        int idx = items.indexOf(target);
        if (idx < 0) return;
        items.remove(idx);
        store.save(items);
        refreshAll(true);

        showSnackbar(
                getString(R.string.deleted_toast, target.name),
                getString(R.string.action_undo),
                () -> {
                    int restoreIdx = Math.min(idx, items.size());
                    items.add(restoreIdx, target);
                    store.save(items);
                    refreshAll(true);
                });
    }

    // ---- Snackbar ----

    private void showSnackbar(String message, String actionLabel, Runnable onAction) {
        if (pendingSnackDismiss != null) handler.removeCallbacks(pendingSnackDismiss);
        pendingUndo = onAction;
        snackbarMsg.setText(message);
        if (actionLabel != null && onAction != null) {
            snackbarAction.setText(actionLabel);
            snackbarAction.setVisibility(View.VISIBLE);
        } else {
            snackbarAction.setVisibility(View.GONE);
        }

        snackbar.animate().cancel();
        snackbar.setVisibility(View.VISIBLE);
        snackbar.setAlpha(0f);
        snackbar.setTranslationY(md3.dpf(18));
        snackbar.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220)
                .setInterpolator(Md3.EMPHASIZED_DECEL)
                .setListener(null)
                .start();

        pendingSnackDismiss = this::hideSnackbar;
        handler.postDelayed(pendingSnackDismiss, 4000);
    }

    private void hideSnackbar() {
        if (pendingSnackDismiss != null) {
            handler.removeCallbacks(pendingSnackDismiss);
            pendingSnackDismiss = null;
        }
        if (snackbar.getVisibility() != View.VISIBLE) return;
        snackbar.animate()
                .alpha(0f)
                .translationY(md3.dpf(14))
                .setDuration(160)
                .setInterpolator(Md3.EMPHASIZED_ACCEL)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        snackbar.setVisibility(View.GONE);
                    }
                })
                .start();
    }

    // ---- Overflow Menu (MD3 Menu) ----

    private void showOverflowMenu(View anchor) {
        if (activeMenu != null && activeMenu.isShowing()) {
            activeMenu.dismiss();
            return;
        }

        int boughtCount = 0;
        for (WishItem item : items) {
            if (item.purchased) boughtCount++;
        }
        final int finalBought = boughtCount;

        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setBackground(md3.roundedRect(md3.surfaceContainer, 12f));
        menu.setElevation(md3.dpf(6));
        menu.setPadding(0, md3.dp(8), 0, md3.dp(8));

        PopupWindow popup = new PopupWindow(menu, md3.dp(204),
                ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new GradientDrawable());
        popup.setElevation(md3.dpf(6));
        popup.setOutsideTouchable(true);
        popup.setOnDismissListener(() -> activeMenu = null);

        addMenuItem(menu, getString(R.string.sort_newest), sortMode == WishStore.SORT_NEWEST,
                true, md3.onSurface, () -> {
                    popup.dismiss();
                    setSortMode(WishStore.SORT_NEWEST);
                });
        addMenuItem(menu, getString(R.string.sort_price_desc), sortMode == WishStore.SORT_PRICE_DESC,
                true, md3.onSurface, () -> {
                    popup.dismiss();
                    setSortMode(WishStore.SORT_PRICE_DESC);
                });
        addMenuItem(menu, getString(R.string.sort_price_asc), sortMode == WishStore.SORT_PRICE_ASC,
                true, md3.onSurface, () -> {
                    popup.dismiss();
                    setSortMode(WishStore.SORT_PRICE_ASC);
                });

        View divider = new View(this);
        divider.setBackgroundColor(md3.outlineVariant);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, md3.dp(1)));
        divLp.topMargin = md3.dp(6);
        divLp.bottomMargin = md3.dp(6);
        menu.addView(divider, divLp);

        addMenuItem(menu, getString(R.string.menu_clear_bought), false,
                finalBought > 0,
                finalBought > 0 ? md3.error : Md3.withAlpha(md3.onSurface, 0.38f),
                () -> {
                    popup.dismiss();
                    if (finalBought > 0) showClearBoughtDialog(finalBought);
                });

        activeMenu = popup;
        popup.showAsDropDown(anchor, -md3.dp(168), -md3.dp(4));
    }

    private void addMenuItem(LinearLayout parent, String label, boolean checked,
                             boolean enabled, int textColor, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(md3.dp(48));
        row.setPadding(md3.dp(16), 0, md3.dp(16), 0);
        if (enabled) {
            row.setBackground(md3.rippleRounded(Color.TRANSPARENT, md3.onSurface, 0f));
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> onClick.run());
        }

        TextView tv = new TextView(this);
        tv.setText(label);
        md3.typeBodyLarge(tv);
        tv.setTextColor(textColor);
        row.addView(tv, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (checked) {
            ImageView icon = new ImageView(this);
            icon.setImageResource(R.drawable.ic_check);
            icon.setColorFilter(md3.primary);
            row.addView(icon, new LinearLayout.LayoutParams(md3.dp(18), md3.dp(18)));
        }

        parent.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, md3.dp(48)));
    }

    private void setSortMode(int mode) {
        if (sortMode != mode) {
            sortMode = mode;
            store.saveSort(mode);
            refreshAll(false);
        }
    }

    // ---- MD3 Confirmation Dialog ----

    private void showClearBoughtDialog(int boughtCount) {
        if (activeDialog != null) return;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(md3.scrim);
        overlay.setAlpha(0f);
        overlay.setClickable(true);
        overlay.setOnClickListener(v -> dismissDialog());

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(md3.roundedRect(md3.surfaceContainerHigh, 28f));
        card.setElevation(md3.dpf(12));
        card.setPadding(md3.dp(24), md3.dp(24), md3.dp(24), md3.dp(20));
        card.setClickable(true);

        TextView title = new TextView(this);
        title.setText(R.string.dialog_clear_title);
        md3.typeHeadlineSmall(title);
        title.setTextColor(md3.onSurface);
        card.addView(title);

        TextView body = new TextView(this);
        body.setText(getString(R.string.dialog_clear_body, boughtCount));
        md3.typeBodyMedium(body);
        body.setTextColor(md3.onSurfaceVariant);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.topMargin = md3.dp(12);
        card.addView(body, bLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aLp.topMargin = md3.dp(24);
        card.addView(actions, aLp);

        Space sp = new Space(this);
        actions.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView cancel = new TextView(this);
        cancel.setText(R.string.action_cancel);
        md3.typeLabelLarge(cancel);
        cancel.setTextColor(md3.primary);
        cancel.setPadding(md3.dp(14), 0, md3.dp(14), 0);
        cancel.setGravity(Gravity.CENTER);
        cancel.setBackground(md3.textButton(md3.primary));
        cancel.setClickable(true);
        cancel.setOnClickListener(v -> dismissDialog());
        actions.addView(cancel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, md3.dp(40)));

        TextView confirm = new TextView(this);
        confirm.setText(R.string.action_clear);
        md3.typeLabelLarge(confirm);
        confirm.setTextColor(md3.onError);
        confirm.setPadding(md3.dp(20), 0, md3.dp(20), 0);
        confirm.setGravity(Gravity.CENTER);
        confirm.setBackground(md3.rippleRounded(md3.error, md3.onError, 999f));
        confirm.setClickable(true);
        confirm.setOnClickListener(v -> {
            dismissDialog();
            int removed = 0;
            for (int i = items.size() - 1; i >= 0; i--) {
                if (items.get(i).purchased) {
                    items.remove(i);
                    removed++;
                }
            }
            if (removed > 0) {
                store.save(items);
                refreshAll(true);
                showSnackbar(getString(R.string.cleared_toast, removed), null, null);
            }
        });
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, md3.dp(40));
        cLp.leftMargin = md3.dp(8);
        actions.addView(confirm, cLp);

        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        cardLp.leftMargin = md3.dp(28);
        cardLp.rightMargin = md3.dp(28);
        overlay.addView(card, cardLp);

        activeDialog = overlay;
        card.setScaleX(0.92f);
        card.setScaleY(0.92f);
        overlayLayer.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay.animate().alpha(1f).setDuration(180).setInterpolator(Md3.STANDARD).start();
        card.animate().scaleX(1f).scaleY(1f).setDuration(220)
                .setInterpolator(Md3.EMPHASIZED_DECEL).start();
    }

    private void dismissDialog() {
        if (activeDialog == null) return;
        FrameLayout target = activeDialog;
        activeDialog = null;
        target.animate()
                .alpha(0f)
                .setDuration(150)
                .setInterpolator(Md3.EMPHASIZED_ACCEL)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        overlayLayer.removeView(target);
                    }
                })
                .start();
    }
}
