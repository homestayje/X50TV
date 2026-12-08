package my.dinie.x50tv;

import android.annotation.SuppressLint;
import android.app.Presentation;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.car.app.SurfaceContainer;

/**
 * Lukis WebView pada skrin kereta.
 *
 * Cara kerja: surface dari Android Auto -> VirtualDisplay -> Presentation -> WebView.
 * Sentuhan dari skrin kereta ditukar jadi MotionEvent dan dihantar ke WebView.
 */
public class WebRenderer {

    static final String HOME = "file:///android_asset/home.html";

    private final Context ctx;
    private final Handler main = new Handler(Looper.getMainLooper());

    private VirtualDisplay display;
    private Presentation presentation;
    private FrameLayout root;
    private WebView web;
    private TextView movingOverlay;
    private View customView;
    private WebChromeClient.CustomViewCallback customCallback;

    private int width, height;
    private final Rect visible = new Rect();
    private String pendingUrl;
    private boolean moving;

    // Keadaan seretan (scroll)
    private boolean dragging;
    private float dragX, dragY;
    private long dragDownTime;
    private final Runnable endDrag = this::finishDrag;

    WebRenderer(Context ctx) {
        this.ctx = ctx;
    }

    // ---------- Surface ----------

    void onSurfaceAvailable(SurfaceContainer c) {
        main.post(() -> {
            Surface surface = c.getSurface();
            if (surface == null || c.getWidth() <= 0 || c.getHeight() <= 0) return;
            width = c.getWidth();
            height = c.getHeight();
            if (display == null) {
                DisplayManager dm = (DisplayManager) ctx.getSystemService(Context.DISPLAY_SERVICE);
                display = dm.createVirtualDisplay("X50TV", width, height, c.getDpi(), surface,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
                createPresentation();
            } else {
                display.setSurface(surface);
                display.resize(width, height, c.getDpi());
                applyInsets();
            }
        });
    }

    void onSurfaceDestroyed() {
        main.post(() -> {
            if (display != null) display.setSurface(null);
        });
    }

    void setVisibleArea(Rect r) {
        main.post(() -> {
            visible.set(r);
            applyInsets();
        });
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void createPresentation() {
        presentation = new Presentation(ctx, display.getDisplay());
        Context pc = presentation.getContext();

        root = new FrameLayout(pc);
        root.setBackgroundColor(Color.BLACK);

        web = new WebView(pc);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setSupportZoom(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        web.setBackgroundColor(Color.BLACK);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Sekat link "intent://", "market://" dll yang cuba buka app lain.
                String s = request.getUrl().getScheme();
                return !("http".equals(s) || "https".equals(s) || "file".equals(s)
                        || "about".equals(s) || "data".equals(s));
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                // Video skrin penuh
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customCallback = callback;
                root.addView(view, root.indexOfChild(movingOverlay), matchParent());
                web.setVisibility(View.GONE);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreen();
            }
        });

        root.addView(web, matchParent());

        movingOverlay = new TextView(pc);
        movingOverlay.setText("Video dijeda semasa kereta bergerak.\nBerhenti dulu untuk sambung tonton.");
        movingOverlay.setTextColor(Color.WHITE);
        movingOverlay.setTextSize(26);
        movingOverlay.setGravity(Gravity.CENTER);
        movingOverlay.setBackgroundColor(0xF0000000);
        movingOverlay.setClickable(true); // telan sentuhan
        movingOverlay.setVisibility(moving ? View.VISIBLE : View.GONE);
        root.addView(movingOverlay, matchParent());

        presentation.setContentView(root);
        presentation.show();
        applyInsets();

        web.loadUrl(pendingUrl != null ? pendingUrl : HOME);
        pendingUrl = null;
        if (moving) web.onPause();
    }

    private static FrameLayout.LayoutParams matchParent() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    /** Elak WebView terlindung di bawah butang Android Auto. */
    private void applyInsets() {
        if (web == null) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) web.getLayoutParams();
        if (visible.isEmpty() || width == 0) {
            lp.setMargins(0, 0, 0, 0);
        } else {
            lp.setMargins(visible.left, visible.top,
                    Math.max(0, width - visible.right), Math.max(0, height - visible.bottom));
        }
        web.setLayoutParams(lp);
    }

    // ---------- Navigasi ----------

    void open(String url) {
        main.post(() -> {
            if (web == null) {
                pendingUrl = url;
                return;
            }
            exitFullscreen();
            web.loadUrl(url);
        });
    }

    void goHome() {
        open(HOME);
    }

    void goBack() {
        main.post(() -> {
            if (web == null || exitFullscreen()) return;
            if (web.canGoBack()) web.goBack();
            else web.loadUrl(HOME);
        });
    }

    void reload() {
        main.post(() -> {
            if (web != null) web.reload();
        });
    }

    void pageScroll(int direction) {
        main.post(() -> {
            if (web == null || moving) return;
            web.evaluateJavascript("window.scrollBy({top:" + direction
                    + "*window.innerHeight*0.8,behavior:'smooth'})", null);
        });
    }

    void zoom(float factor) {
        main.post(() -> {
            if (web == null || moving || factor <= 0f) return;
            web.zoomBy(Math.max(0.5f, Math.min(2f, factor)));
        });
    }

    private boolean exitFullscreen() {
        if (customView == null) return false;
        root.removeView(customView);
        customView = null;
        web.setVisibility(View.VISIBLE);
        WebChromeClient.CustomViewCallback cb = customCallback;
        customCallback = null;
        if (cb != null) cb.onCustomViewHidden();
        return true;
    }

    // ---------- Sentuhan ----------

    void tap(float x, float y) {
        main.post(() -> {
            if (root == null || moving) return;
            long t = SystemClock.uptimeMillis();
            dispatch(MotionEvent.ACTION_DOWN, t, t, x, y);
            dispatch(MotionEvent.ACTION_UP, t, t + 60, x, y);
        });
    }

    /** onScroll dari Android Auto ditukar jadi seretan jari. */
    void scroll(float dx, float dy) {
        main.post(() -> {
            if (root == null || moving) return;
            if (!dragging) {
                dragging = true;
                dragDownTime = SystemClock.uptimeMillis();
                dragX = visible.isEmpty() ? width / 2f : visible.exactCenterX();
                dragY = visible.isEmpty() ? height / 2f : visible.exactCenterY();
                dispatch(MotionEvent.ACTION_DOWN, dragDownTime, dragDownTime, dragX, dragY);
            }
            dragX -= dx;
            dragY -= dy;
            dispatch(MotionEvent.ACTION_MOVE, dragDownTime, SystemClock.uptimeMillis(), dragX, dragY);
            main.removeCallbacks(endDrag);
            main.postDelayed(endDrag, 120);
        });
    }

    private void finishDrag() {
        if (!dragging || root == null) return;
        dragging = false;
        dispatch(MotionEvent.ACTION_UP, dragDownTime, SystemClock.uptimeMillis(), dragX, dragY);
    }

    private void dispatch(int action, long downTime, long eventTime, float x, float y) {
        MotionEvent e = MotionEvent.obtain(downTime, eventTime, action, x, y, 0);
        e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        root.dispatchTouchEvent(e);
        e.recycle();
    }

    // ---------- Keselamatan ----------

    void setMoving(boolean isMoving) {
        main.post(() -> {
            if (isMoving == moving) return;
            moving = isMoving;
            if (web == null) return;
            if (moving) {
                web.evaluateJavascript(
                        "document.querySelectorAll('video,audio').forEach(function(m){m.pause()})", null);
                movingOverlay.setVisibility(View.VISIBLE);
                web.onPause();
            } else {
                movingOverlay.setVisibility(View.GONE);
                web.onResume();
            }
        });
    }

    // ---------- Tutup ----------

    void release() {
        main.removeCallbacksAndMessages(null);
        if (web != null) {
            exitFullscreen();
            root.removeAllViews();
            web.destroy();
            web = null;
        }
        if (presentation != null) {
            presentation.dismiss();
            presentation = null;
        }
        if (display != null) {
            display.release();
            display = null;
        }
        root = null;
    }

    static String toUrl(String input) {
        String s = input.trim();
        if (s.startsWith("http://") || s.startsWith("https://")) return s;
        if (!s.contains(" ") && s.contains(".")) return "https://" + s;
        return "https://m.youtube.com/results?search_query=" + Uri.encode(s);
    }
}
