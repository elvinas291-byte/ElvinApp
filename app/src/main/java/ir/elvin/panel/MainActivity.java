package ir.elvin.panel;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.net.http.SslError;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.os.*;
import android.webkit.*;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String HOME = "file:///android_asset/index.html";
    private WebView web;
    private SharedPreferences prefs;
    private ValueCallback<Uri[]> picker;
    private boolean clearHistory;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("elvin", MODE_PRIVATE);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0E0A07);
        FrameLayout root = new FrameLayout(this);
        root.addView(web);
        final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFFFF8C00));
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0));
        root.addView(bar, new FrameLayout.LayoutParams(-1, (int) (3 * getResources().getDisplayMetrics().density)));
        setContentView(root);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "App");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String host = Uri.parse(prefs.getString("url", "")).getHost();
                String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase();
                if (u.getHost() != null && u.getHost().equalsIgnoreCase(host)
                        && ("https".equals(scheme) || "http".equals(scheme))) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadUrl(HOME + "#error");
            }
            @Override public void onReceivedSslError(WebView v, SslErrorHandler h, SslError e) {
                h.cancel();
                if (e.getUrl().equals(v.getUrl()) || atHome()) v.loadUrl(HOME + "#ssl");
            }
            @Override public void onPageFinished(WebView v, String url) {
                if (clearHistory) { v.clearHistory(); clearHistory = false; }
                CookieManager.getInstance().flush();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) {
                bar.setProgress(p, true);
                bar.setVisibility(p < 100 ? View.VISIBLE : View.GONE);
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (picker != null) picker.onReceiveValue(null);
                picker = cb;
                Intent i = p.createIntent();
                i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
                try { startActivityForResult(i, 1); }
                catch (Exception e) { picker = null; return false; }
                return true;
            }
        });
        web.setDownloadListener((url, agent, disposition, mime, length) -> {
            try {
                String name = URLUtil.guessFileName(url, disposition, mime);
                DownloadManager.Request q = new DownloadManager.Request(Uri.parse(url));
                String cookie = CookieManager.getInstance().getCookie(url);
                if (cookie != null) q.addRequestHeader("Cookie", cookie);
                q.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                if (Build.VERSION.SDK_INT >= 29) q.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                else q.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, name);
                ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(q);
                Toast.makeText(this, "در حال دانلود " + name, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "دانلود ناموفق بود", Toast.LENGTH_SHORT).show();
            }
        });
        web.loadUrl(HOME);
    }

    private boolean atHome() { return web.getUrl() != null && web.getUrl().startsWith(HOME); }

    /** فقط صفحه‌ی داخلی اپ اجازه‌ی استفاده دارد، نه سایت‌ها. */
    private class Bridge {
        @JavascriptInterface public void open(String url) {
            runOnUiThread(() -> {
                if (!atHome()) return;
                Uri parsed = Uri.parse(url);
                String scheme = parsed.getScheme() == null ? "" : parsed.getScheme().toLowerCase();
                if (parsed.getHost() == null || !("https".equals(scheme) || "http".equals(scheme))) return;
                prefs.edit().putString("url", url).apply();
                clearHistory = true;
                web.loadUrl(url);
            });
        }
        @JavascriptInterface public String saved() { return prefs.getString("url", ""); }
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        if (code != 1 || picker == null) return;
        Uri[] out = WebChromeClient.FileChooserParams.parseResult(result, data);
        if (result == RESULT_OK && data != null && data.getClipData() != null) {
            out = new Uri[data.getClipData().getItemCount()];
            for (int i = 0; i < out.length; i++) out[i] = data.getClipData().getItemAt(i).getUri();
        }
        picker.onReceiveValue(out);
        picker = null;
    }

    @Override public void onBackPressed() {
        if (!atHome() && web.canGoBack()) { web.goBack(); return; }
        new AlertDialog.Builder(this).setTitle("PANEL ELVIN")
            .setPositiveButton("خروج", (d, w) -> finish())
            .setNeutralButton("تغییر لینک", (d, w) -> { clearHistory = true; web.loadUrl(HOME + "#edit"); })
            .setNegativeButton("بازگشت", null).show();
    }

    @Override protected void onPause() { super.onPause(); CookieManager.getInstance().flush(); }
}
