package com.rohith.gymtracker;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Hosts the app screens (assets/index.html) in a WebView.
 * All data is saved as one JSON file in the app's private storage, so it works fully offline.
 */
public class MainActivity extends Activity {

    private static final int REQUEST_EXPORT = 41;
    private static final int REQUEST_IMPORT = 42;
    private static final String DATA_FILE = "gym-data.json";
    private static final int MAX_IMPORT_BYTES = 20 * 1024 * 1024;

    private WebView webView;
    private String pendingExport;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFF24262B);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setTextZoom(100);
        settings.setSupportZoom(false);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new Bridge(), "AndroidBridge");

        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    /** Methods the page can call as window.AndroidBridge.*  (they run on a background thread). */
    private class Bridge {

        @JavascriptInterface
        public String load() {
            synchronized (MainActivity.this) {
                File file = new File(getFilesDir(), DATA_FILE);
                if (!file.exists()) {
                    return "";
                }
                try (FileInputStream in = new FileInputStream(file)) {
                    return readAll(in);
                } catch (IOException e) {
                    return "";
                }
            }
        }

        @JavascriptInterface
        public boolean save(String json) {
            synchronized (MainActivity.this) {
                File dir = getFilesDir();
                File tmp = new File(dir, DATA_FILE + ".tmp");
                try (FileOutputStream out = new FileOutputStream(tmp)) {
                    out.write(json.getBytes(StandardCharsets.UTF_8));
                    out.getFD().sync();
                } catch (IOException e) {
                    return false;
                }
                // Write to a temp file first, then swap it in, so a crash mid-save can't corrupt the data.
                return tmp.renameTo(new File(dir, DATA_FILE));
            }
        }

        @JavascriptInterface
        public void exportBackup(final String json, final String fileName) {
            runOnUiThread(() -> {
                pendingExport = json;
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                intent.putExtra(Intent.EXTRA_TITLE, fileName);
                try {
                    startActivityForResult(intent, REQUEST_EXPORT);
                } catch (Exception e) {
                    pendingExport = null;
                    callJs("window.onNativeExport && window.onNativeExport(false)");
                }
            });
        }

        @JavascriptInterface
        public void importBackup() {
            runOnUiThread(() -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try {
                    startActivityForResult(intent, REQUEST_IMPORT);
                } catch (Exception e) {
                    callJs("window.onNativeImport && window.onNativeImport(null)");
                }
            });
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Uri uri = (resultCode == RESULT_OK && data != null) ? data.getData() : null;

        if (requestCode == REQUEST_EXPORT) {
            String json = pendingExport;
            pendingExport = null;
            if (uri == null || json == null) {
                return; // picker was cancelled
            }
            boolean ok;
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) {
                    throw new IOException("No output stream");
                }
                out.write(json.getBytes(StandardCharsets.UTF_8));
                ok = true;
            } catch (Exception e) {
                ok = false;
            }
            callJs("window.onNativeExport && window.onNativeExport(" + ok + ")");

        } else if (requestCode == REQUEST_IMPORT) {
            if (uri == null) {
                return; // picker was cancelled
            }
            String text = null;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in != null) {
                    text = readAll(in);
                }
            } catch (Exception e) {
                text = null;
            }
            String arg = text == null ? "null" : JSONObject.quote(text);
            callJs("window.onNativeImport && window.onNativeImport(" + arg + ")");
        }
    }

    @Override
    public void onBackPressed() {
        if (webView == null) {
            super.onBackPressed();
            return;
        }
        // Let the page close an open panel or switch tabs first.
        webView.evaluateJavascript("window.handleBack ? window.handleBack() : false", value -> {
            if (!"true".equals(value)) {
                defaultBack();
            }
        });
    }

    private void defaultBack() {
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.evaluateJavascript("window.flushSave && window.flushSave()", null);
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private void callJs(final String script) {
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript(script, null);
            }
        });
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int n;
        while ((n = in.read(buffer)) != -1) {
            total += n;
            if (total > MAX_IMPORT_BYTES) {
                throw new IOException("File too large");
            }
            bytes.write(buffer, 0, n);
        }
        return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
    }
}
