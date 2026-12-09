package com.gunner.browser;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.graphics.Color;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView webView;
    private EditText addressBar;
    private boolean cleaning = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildInterface();
        configureBrowser();
        webView.loadUrl("https://www.google.com");
    }

    private void buildInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(8, 8, 8, 8);
        bar.setBackgroundColor(Color.rgb(20, 24, 32));

        addressBar = new EditText(this);
        addressBar.setSingleLine(true);
        addressBar.setTextColor(Color.WHITE);
        addressBar.setHintTextColor(Color.LTGRAY);
        addressBar.setHint("Pesquisar ou inserir endereço");
        addressBar.setTextSize(14);
        addressBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        bar.addView(addressBar, new LinearLayout.LayoutParams(0, dp(48), 1));

        Button go = makeButton("IR");
        go.setOnClickListener(v -> openAddress());
        bar.addView(go);

        root.addView(bar);

        webView = new WebView(this);
        root.addView(webView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(4, 5, 4, 5);
        controls.setBackgroundColor(Color.rgb(20, 24, 32));

        Button back = makeButton("VOLTAR");
        back.setOnClickListener(v -> { if (webView.canGoBack()) webView.goBack(); });
        controls.addView(back, new LinearLayout.LayoutParams(0, dp(46), 1));

        Button refresh = makeButton("LIMPAR + ATUALIZAR");
        refresh.setOnClickListener(v -> refreshAndClean());
        controls.addView(refresh, new LinearLayout.LayoutParams(0, dp(46), 1.6f));

        Button clear = makeButton("LIMPAR TUDO");
        clear.setOnClickListener(v -> {
            clearBrowserData();
            webView.loadUrl("https://www.google.com");
            Toast.makeText(this, "Dados locais do navegador limpos", Toast.LENGTH_SHORT).show();
        });
        controls.addView(clear, new LinearLayout.LayoutParams(0, dp(46), 1));

        root.addView(controls);
        setContentView(root);

        addressBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                openAddress();
                return true;
            }
            return false;
        });
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(10);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setPadding(2, 0, 2, 0);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(44, 105, 190)));
        return b;
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density);
    }

    private void configureBrowser() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUserAgentString(settings.getUserAgentString());

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                addressBar.setText(url);
            }
            @Override
            public void onPageFinished(WebView view, String url) {
                addressBar.setText(url);
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
    }

    private void openAddress() {
        String value = addressBar.getText().toString().trim();
        if (value.isEmpty()) return;
        String url;
        if (value.matches("(?i)^https?://.*")) {
            url = value;
        } else if (value.matches("(?i)^[a-z0-9.-]+\\.[a-z]{2,}(/.*)?$")) {
            url = "https://" + value;
        } else {
            url = "https://www.google.com/search?q=" + android.net.Uri.encode(value);
        }
        ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(addressBar.getWindowToken(), 0);
        webView.loadUrl(url);
    }

    private void refreshAndClean() {
        String current = webView.getUrl();
        clearBrowserData();
        if (current != null && !current.isEmpty()) {
            webView.postDelayed(() -> webView.loadUrl(current), 250);
        } else {
            webView.postDelayed(() -> webView.loadUrl("https://www.google.com"), 250);
        }
    }

    private void clearBrowserData() {
        CookieManager cookies = CookieManager.getInstance();
        cookies.removeAllCookies(null);
        cookies.flush();
        webView.clearCache(true);
        webView.clearHistory();
        webView.clearFormData();
        WebStorage.getInstance().deleteAllData();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }
        super.onDestroy();
    }
}
