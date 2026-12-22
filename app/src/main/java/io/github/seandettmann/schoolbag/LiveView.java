package io.github.seandettmann.schoolbag;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.ByteArrayInputStream;

import io.github.seandettmann.schoolbag.core.Json;

/**
 * T128: the mod's /watch page over the whole bottom screen, white on black, only its live text, with Copy state and
 * Close. For the device tests; removed before release (T129). Nothing in it takes focus, so the controller stays
 * with the game, and it loads nothing but the mod on this device.
 */
@SuppressLint("ViewConstructor")
final class LiveView extends LinearLayout {
    private static final float TEXT_PX = 26;

    private final WebView web;
    private final boolean keepHud;
    private boolean failed;
    private final Runnable reload, closeNow;

    @SuppressLint({"SetJavaScriptEnabled", "ClickableViewAccessibility"})
    LiveView(Context c, boolean keepHud, Runnable onClose) {
        super(c);
        this.keepHud = keepHud;
        closeNow = onClose;
        setOrientation(VERTICAL);
        setBackgroundColor(Color.BLACK);
        setClickable(true);   // no taps through to the HUD underneath
        setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);

        web = new WebView(c);
        web.setBackgroundColor(Color.BLACK);
        web.setVisibility(INVISIBLE);   // until the page is restyled
        web.setFocusable(false);
        web.setFocusableInTouchMode(false);
        web.setOnLongClickListener(v -> true);   // no text selection
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSafeBrowsingEnabled(false);
        s.setTextZoom(100);
        web.setWebViewClient(new Client());
        reload = () -> web.loadUrl(Poller.BASE + "/watch");
        addView(web, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.END);
        bar.setPadding(0, 10, 23, 21);
        TextView copy = button("Copy state", 251);
        copy.setOnClickListener(v -> copy(copy));
        TextView close = button("Close", 177);
        close.setOnClickListener(v -> onClose.run());
        bar.addView(copy);
        ((LayoutParams) copy.getLayoutParams()).rightMargin = 20;
        bar.addView(close);
        addView(bar, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        reload.run();
    }

    private TextView button(String label, int width) {
        TextView t = new TextView(getContext());
        t.setText(label);
        t.setTextColor(Color.WHITE);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, 28);
        t.setGravity(Gravity.CENTER);
        GradientDrawable border = new GradientDrawable();
        border.setColor(Color.BLACK);
        border.setStroke(2, Color.WHITE);
        t.setBackground(border);
        t.setLayoutParams(new LayoutParams(width, 65));
        return t;
    }

    /** What the page's own Copy state button copies; its browser clipboard calls need focus, which this window hasn't. */
    private void copy(TextView button) {
        web.evaluateJavascript("report()", value -> {
            String text = value == null ? "" : Json.parse(value).str("");
            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (text.isEmpty() || cm == null) return;
            cm.setPrimaryClip(ClipData.newPlainText("Schoolbag state", text));
            button.setText("Copied");
            button.postDelayed(() -> button.setText("Copy state"), 1500);
        });
    }

    void destroy() {
        removeCallbacks(reload);
        removeView(web);
        web.destroy();
    }

    private final class Client extends WebViewClient {
        @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }

        /**
         * Only the mod. And with the game's HUD kept, no read without hud=keep: the page's first one goes out before
         * its box can be ticked, and would hide the HUD.
         */
        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            Uri u = r.getUrl();
            boolean mod = Poller.HOST.equals(u.getHost()) && u.getPort() == Poller.PORT;
            boolean hides = keepHud && "/state".equals(u.getPath()) && u.getQuery() == null;
            return mod && !hides ? null : new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
        }

        @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) { failed = false; }

        @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
            if (r.isForMainFrame()) failed = true;
        }

        @Override public void onPageFinished(WebView v, String url) {
            if (failed) {   // the mod didn't answer (a floor loading): again in a second, black meanwhile
                v.setVisibility(View.INVISIBLE);
                LiveView.this.postDelayed(reload, 1000);
                return;
            }
            float d = getResources().getDisplayMetrics().density;
            String css = "html,body{background:#000!important}*{color:#fff!important}"
                    + "body{margin:0!important;padding:" + 28 / d + "px " + 24 / d + "px}"
                    + "h1,label,p,details{display:none!important}"
                    + "#sum{font:" + TEXT_PX / d + "px/1.35 monospace!important}";
            v.evaluateJavascript("(function(){var s=document.createElement('style');s.textContent='" + css + "';"
                    + "document.head.appendChild(s);document.getElementById('keep').checked=" + keepHud + ";})()",
                    done -> v.setVisibility(View.VISIBLE));
        }

        // the page's process died: close, rather than take the app with it
        @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
            LiveView.this.post(() -> { if (getParent() != null) closeNow.run(); });
            return true;
        }
    }
}
