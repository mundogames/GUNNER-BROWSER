package com.gunner.browser;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.view.WindowManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.drawable.GradientDrawable;
import android.app.Dialog;
import android.view.View;
import android.text.InputType;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {
    private WebView webView;
    private WebView secondWebView;
    private EditText secondAddressBar;
    private LinearLayout browserContainer;
    private LinearLayout secondPane;
    private View splitDivider;
    private boolean splitScreenActive = false;
    private float upperPaneWeight = 1.0f;
    private float lowerPaneWeight = 1.0f;
    private EditText addressBar;
    private Button backOrStopButton;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private boolean autoRefreshRunning = false;
    private boolean keepScreenOnForRefresh = false;
    private long autoRefreshIntervalMs = 30000L;
    private static final int CLEAR_EVERY_N_REFRESHES = 4;
    private int refreshesSinceLastClear = 0;
    private int totalRefreshes = 0;
    private long autoRefreshStartedAt = 0L;
    private TextView autoRefreshStatus;
    private TextView refreshStateValue;
    private TextView refreshTimeValue;
    private TextView refreshCountValue;
    private Runnable autoRefreshTask;
    private final Runnable statusTicker = new Runnable() {
        @Override public void run() {
            updateAutoRefreshStatus();
            if (autoRefreshRunning) refreshHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(3, 6, 13));
        getWindow().setNavigationBarColor(Color.rgb(3, 6, 13));
        buildInterface();
        configureBrowser();
        webView.loadUrl("https://www.google.com");
        showCyberIntro();
        new Handler(Looper.getMainLooper()).postDelayed(this::checkFeatureUpdates, 6000L);
    }


    // Verifica a versão publicada e encaminha para o APK oficial.
    private static final String FEATURE_MANIFEST_URL =
        "https://raw.githubusercontent.com/mundogames/GUNNER-BROWSER/main/feature-update.json";

    private void checkFeatureUpdates() {
        Thread checker = new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(FEATURE_MANIFEST_URL).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setUseCaches(false);
                connection.setRequestProperty("Cache-Control", "no-cache");
                if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) return;
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }
                JSONObject update = new JSONObject(body.toString());
                long latestVersion = update.optLong("latestVersionCode", 1L);
                String headline = update.optString("headline", "Nova versão do GUNNER BROWSER disponível.");
                String details = update.optString("details", "Descarrega a versão mais recente.");
                String downloadUrl = update.optString("downloadUrl", "");
                android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
                long installedVersion = android.os.Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
                if (latestVersion > installedVersion && downloadUrl.startsWith("https://")) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        new AlertDialog.Builder(MainActivity.this)
                            .setTitle("ATUALIZAÇÃO DE FUNCIONALIDADES DISPONÍVEL")
                            .setMessage(headline + "\n\n" + details)
                            .setNegativeButton("MAIS TARDE", (dialog, which) -> dialog.dismiss())
                            .setPositiveButton("DESCARREGAR ATUALIZAÇÃO", (dialog, which) -> {
                                try { startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(downloadUrl))); }
                                catch (Exception ignored) { Toast.makeText(MainActivity.this, "Não foi possível abrir o endereço de atualização.", Toast.LENGTH_LONG).show(); }
                            }).show();
                    });
                }
            } catch (Exception ignored) {
                // Falhas de rede não interrompem a navegação.
            } finally { if (connection != null) connection.disconnect(); }
        }, "GunnerUpdateCheck");
        checker.setDaemon(true);
        checker.start();
    }

    private void showCyberIntro() {
        Dialog intro = new Dialog(this, android.R.style.Theme_Material_NoActionBar);
        CyberIntroView visual = new CyberIntroView(this);
        intro.setContentView(visual);
        intro.setCancelable(false);
        android.view.Window introWindow = intro.getWindow();
        if (introWindow != null) {
            introWindow.setBackgroundDrawableResource(android.R.color.black);
            introWindow.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);
            introWindow.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT);
        }
        intro.show();
        if (intro.getWindow() != null) {
            intro.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT);
        }
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!isFinishing() && intro.isShowing()) intro.dismiss();
        }, 5200L);
    }

    private class CyberIntroView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long started = android.os.SystemClock.uptimeMillis();
        private float[] rainY;
        private float[] rainSpeed;
        private int[] rainLength;
        private final String rainGlyphs = "01アイウエオカキクケコサシスセソタチツテト{}[]<>/\\\\#$%";
        CyberIntroView(Context context) { super(context); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
        @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            int columns = Math.max(1, width / Math.max(1, dp(19)));
            rainY = new float[columns];
            rainSpeed = new float[columns];
            rainLength = new int[columns];
            for (int i = 0; i < columns; i++) {
                rainY[i] = -((i * 73) % Math.max(1, height));
                rainSpeed[i] = dp(95 + (i * 17) % 125);
                rainLength[i] = 5 + (i * 7) % 13;
            }
        }

        private void drawCyberRain(Canvas canvas, float width, float height, float time) {
            if (rainY == null) return;
            canvas.save();
            p.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            p.setTextAlign(Paint.Align.LEFT);

            // Camadas de dados proprietárias: trilhos quebrados e pacotes de código GUNNER.
            String[] packets = {"GNR//", "0x7F", "ROOT", "SYS_LOCK", "ACCESS", "BREACH", "7E-A9", "KERNEL"};
            for (int i = 0; i < rainY.length; i++) {
                float x = i * dp(19) + dp(9);
                float travel = rainY[i] + time * rainSpeed[i] * 1.12f;
                float headY = travel % (height + dp(300));
                if (headY < 0) headY += height + dp(300);
                int packetIndex = (i * 3 + (int)(time * 0.7f)) % packets.length;
                String packet = packets[packetIndex];

                // Filete de energia inclinado e fragmentos em vez de uma coluna Matrix uniforme.
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(1) * 1.2f);
                p.setColor(Color.argb(85, 255, 18, 28));
                canvas.drawLine(x, headY - dp(92), x + dp(7), headY - dp(24), p);
                p.setStyle(Paint.Style.FILL);

                for (int j = 0; j < rainLength[i]; j++) {
                    float y = headY - j * dp(17);
                    if (y < -dp(20) || y > height + dp(20)) continue;
                    int alpha = Math.max(8, 190 - j * (165 / Math.max(1, rainLength[i])));
                    p.setTextSize(dp(j == 0 ? 11 : 9));
                    p.setColor(Color.argb(alpha, j == 0 ? 255 : 150, j == 0 ? 48 : 8, j == 0 ? 38 : 12));
                    if (j == 0) p.setShadowLayer(dp(8), 0, 0, Color.rgb(255, 0, 18));
                    else p.clearShadowLayer();
                    int index = Math.abs((i * 13 + j * 5 + (int)(time * 3)) % rainGlyphs.length());
                    canvas.drawText(rainGlyphs.substring(index, index + 1), x, y, p);
                }
                p.clearShadowLayer();

                // Pacotes de comando aparecem ocasionalmente entre os trilhos.
                if (i % 4 == 0) {
                    float packetY = (headY + dp(130 + (i % 5) * 31)) % (height + dp(80));
                    p.setTextSize(dp(8));
                    p.setColor(Color.argb(155, 255, 35, 42));
                    p.setShadowLayer(dp(5), 0, 0, Color.RED);
                    canvas.drawText(packet, x + dp(3), packetY, p);
                    p.clearShadowLayer();
                }
            }

            // Cortes horizontais de interferência vermelha, curtos e assimétricos.
            for (int k = 0; k < 5; k++) {
                float phase = (time * (0.8f + k * 0.13f) + k * 0.217f) % 1f;
                float y = phase * height;
                float left = (float)((Math.sin(time * 8.0 + k * 19) + 1) * 0.5) * width * 0.55f;
                float length = dp(18 + (k * 37) % 96);
                p.setColor(Color.argb(95 + k * 20, 255, 0, 18));
                canvas.drawRect(left, y, Math.min(width, left + length), y + dp(1 + k % 2), p);
            }

            // Partículas de brasa digital, com pulsação independente.
            for (int n = 0; n < 18; n++) {
                float px = (n * dp(47) + (float)Math.sin(time * 1.7f + n) * dp(13)) % Math.max(1f, width);
                float py = (n * dp(83) + time * dp(31 + n % 4 * 12)) % Math.max(1f, height);
                float pulse = 1f + (float)Math.sin(time * 5f + n) * 0.7f;
                p.setColor(Color.argb(120 + (n % 4) * 30, 255, 18, 24));
                p.setShadowLayer(dp(5), 0, 0, Color.rgb(255, 0, 12));
                canvas.drawCircle(px, py, dp(1) * 1.1f * pulse, p);
                p.clearShadowLayer();
            }
            p.setTextAlign(Paint.Align.LEFT);
            canvas.restore();
        }

        private void drawRevealText(Canvas canvas, String value, float centerX, float baseline,
                float textSize, float time, float delay, int color, float glowRadius) {
            p.setTextSize(textSize);
            float totalWidth = p.measureText(value);
            float x = centerX - totalWidth / 2f;
            for (int i = 0; i < value.length(); i++) {
                String letter = value.substring(i, i + 1);
                float progress = Math.max(0f, Math.min(1f, (time - delay - i * 0.105f) / 0.38f));
                if (progress <= 0f) {
                    x += p.measureText(letter);
                    continue;
                }
                int alpha = (int)(255 * progress);
                float rise = dp(18) * (1f - progress);
                float flicker = progress < 0.75f ? (float)(0.82 + 0.18 * Math.sin(time * 35 + i)) : 1f;
                p.setColor(Color.argb((int)(alpha * flicker), Color.red(color), Color.green(color), Color.blue(color)));
                p.setShadowLayer(glowRadius * progress, 0, 0, color);
                canvas.drawText(letter, x + p.measureText(letter) / 2f, baseline + rise, p);
                p.clearShadowLayer();
                x += p.measureText(letter);
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w=getWidth(), h=getHeight(), t=(android.os.SystemClock.uptimeMillis()-started)/1000f;
            canvas.drawColor(Color.rgb(5,0,2));
            p.setShader(new RadialGradient(w*.5f,h*.43f,w*.72f,
                new int[]{Color.rgb(30,0,0),Color.rgb(10,0,0),Color.rgb(3,0,0)},null,Shader.TileMode.CLAMP));
            canvas.drawRect(0,0,w,h,p); p.setShader(null);
            drawCyberRain(canvas, w, h, t);
            p.setColor(Color.rgb(75,0,0)); p.setStrokeWidth(1f);
            for(int x=0;x<w;x+=dp(32)) canvas.drawLine(x,0,x,h,p);
            for(int y=0;y<h;y+=dp(32)) canvas.drawLine(0,y,w,y,p);
            float cx=w*.5f,cy=h*.43f,r=dp(104);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f * getResources().getDisplayMetrics().density);
            p.setColor(Color.argb(130,255,20,35)); canvas.drawCircle(cx,cy,r,p);
            p.setColor(Color.argb(150,150,0,12)); canvas.drawCircle(cx,cy,r+dp(12),p);
            p.setStrokeWidth(2.5f * getResources().getDisplayMetrics().density); p.setColor(Color.RED);
            canvas.drawArc(new RectF(cx-r,cy-r,cx+r,cy+r),(t*90f)%360f,92f,false,p);
            p.setColor(Color.RED);
            canvas.drawArc(new RectF(cx-r-dp(12),cy-r-dp(12),cx+r+dp(12),cy+r+dp(12)),(-t*55f)%360f,62f,false,p);
            p.setStyle(Paint.Style.FILL);
            float scanY=cy-r+((t*dp(95))%(r*2));
            p.setShader(new LinearGradient(cx-r,scanY,cx+r,scanY,
                new int[]{Color.TRANSPARENT,Color.argb(220,255,35,45),Color.TRANSPARENT},null,Shader.TileMode.CLAMP));
            canvas.drawRect(cx-r,scanY-dp(2),cx+r,scanY+dp(2),p); p.setShader(null);
            float s=dp(74);
            p.setShader(new LinearGradient(cx-s,cy-s,cx+s,cy+s,
                new int[]{Color.rgb(255,20,25),Color.RED,Color.RED},null,Shader.TileMode.CLAMP));
            Path mark=new Path(); mark.moveTo(cx+s*.58f,cy-s*.62f); mark.lineTo(cx-s*.08f,cy-s*.62f);
            mark.cubicTo(cx-s*.82f,cy-s*.62f,cx-s*.88f,cy+s*.55f,cx-s*.12f,cy+s*.62f);
            mark.lineTo(cx+s*.55f,cy+s*.62f); mark.lineTo(cx+s*.55f,cy+s*.30f);
            mark.lineTo(cx-s*.10f,cy+s*.30f); mark.cubicTo(cx-s*.50f,cy+s*.28f,cx-s*.48f,cy-s*.28f,cx-s*.08f,cy-s*.30f);
            mark.lineTo(cx+s*.58f,cy-s*.30f); mark.close(); canvas.drawPath(mark,p); p.setShader(null);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));
            drawRevealText(canvas, "GUNNER", cx, cy+r+dp(78), dp(52), t, 0.65f,
                Color.WHITE, dp(2));
            p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
            drawRevealText(canvas, "BROWSER", cx, cy+r+dp(112), dp(24), t, 1.35f,
                Color.RED, dp(1));
            p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL)); p.setTextSize(dp(10));
            p.setColor(Color.rgb(160,95,100)); canvas.drawText("SECURE  •  FAST  •  INTELLIGENT",cx,h*.78f,p);
            p.setTextSize(dp(9)); p.setColor(Color.RED); canvas.drawText("INITIALIZING SYSTEM",cx,h*.88f,p);
            p.setColor(Color.rgb(65,12,18)); canvas.drawRoundRect(cx-dp(82),h*.90f,cx+dp(82),h*.90f+dp(3),dp(2),dp(2),p);
            p.setColor(Color.RED); canvas.drawRoundRect(cx-dp(82),h*.90f,cx-dp(82)+dp(164)*Math.min(1f,t/5.2f),h*.90f+dp(3),dp(2),dp(2),p);
            p.setTextSize(dp(8)); p.setColor(Color.rgb(125,65,72)); canvas.drawText("GUNNER SYSTEMS  /  V.1",cx,h*.94f,p);
            postInvalidateDelayed(32);
        }
    }

    private void buildInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(5, 3, 5));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(10), dp(12), dp(10));
        bar.setBackground(makePanelBackground(Color.rgb(17, 5, 8), Color.rgb(130, 0, 18), dp(1), dp(14)));

        addressBar = new EditText(this);
        addressBar.setSingleLine(true);
        addressBar.setTextColor(Color.WHITE);
        addressBar.setHintTextColor(Color.rgb(180, 125, 132));
        addressBar.setHint("⌕  PESQUISAR OU INSERIR ENDEREÇO");
        addressBar.setTextSize(13);
        addressBar.setSingleLine(true);
        addressBar.setPadding(dp(14), 0, dp(10), 0);
        addressBar.setBackground(makePanelBackground(Color.rgb(8, 5, 8), Color.rgb(95, 15, 25), dp(1), dp(10)));
        addressBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        bar.addView(addressBar, new LinearLayout.LayoutParams(0, dp(48), 1));

        Button go = makeButton("IR");
        go.setOnClickListener(v -> openAddress());
        bar.addView(go);

        Button more = makeButton("⋮");
        more.setTextSize(23);
        more.setPadding(0, 0, 0, dp(3));
        more.setContentDescription("Mais funcionalidades");
        more.setOnClickListener(v -> showFutureMenu());
        LinearLayout.LayoutParams moreParams = new LinearLayout.LayoutParams(dp(46), dp(48));
        moreParams.leftMargin = dp(5);
        bar.addView(more, moreParams);
        root.addView(bar);

        autoRefreshStatus = new TextView(this);
        autoRefreshStatus.setVisibility(TextView.GONE);

        LinearLayout monitor = new LinearLayout(this);
        monitor.setOrientation(LinearLayout.HORIZONTAL);
        monitor.setGravity(Gravity.CENTER_VERTICAL);
        monitor.setPadding(dp(10), dp(9), dp(10), dp(9));
        monitor.setBackground(makePanelBackground(Color.rgb(18, 5, 9), Color.rgb(105, 0, 15), dp(1), dp(12)));

        refreshStateValue = addMonitorItem(monitor, "◉", "SISTEMA", "DESATIVADO", Color.RED);
        addMonitorDivider(monitor);
        refreshTimeValue = addMonitorItem(monitor, "◷", "TEMPO ATIVO", "00:00:00", Color.RED);
        addMonitorDivider(monitor);
        refreshCountValue = addMonitorItem(monitor, "⟳", "REFRESHES", "0", Color.RED);
        root.addView(monitor);

        browserContainer = new LinearLayout(this);
        browserContainer.setOrientation(LinearLayout.VERTICAL);
        browserContainer.setBackgroundColor(Color.rgb(5, 3, 5));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(5, 3, 5));
        browserContainer.addView(webView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        splitDivider = new View(this);
        splitDivider.setBackground(makePanelBackground(Color.rgb(22, 0, 4), Color.RED, dp(1), dp(3)));
        splitDivider.setVisibility(View.GONE);
        browserContainer.addView(splitDivider, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(12)));
        splitDivider.setOnTouchListener(new View.OnTouchListener() {
            private float lastY;
            @Override public boolean onTouch(View view, android.view.MotionEvent event) {
                if (!splitScreenActive) return false;
                if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    lastY = event.getRawY();
                    return true;
                }
                if (event.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                    float delta = (event.getRawY() - lastY) / Math.max(1f, browserContainer.getHeight());
                    lastY = event.getRawY();
                    float next = Math.max(0.25f, Math.min(0.75f, upperPaneWeight + delta));
                    float total = upperPaneWeight + lowerPaneWeight;
                    upperPaneWeight = next;
                    lowerPaneWeight = total - next;
                    applySplitWeights();
                    return true;
                }
                return event.getAction() == android.view.MotionEvent.ACTION_UP;
            }
        });

        secondPane = new LinearLayout(this);
        secondPane.setOrientation(LinearLayout.VERTICAL);
        secondPane.setPadding(dp(8), dp(6), dp(8), dp(6));
        secondPane.setBackgroundColor(Color.rgb(7, 5, 7));
        secondPane.setVisibility(View.GONE);

        LinearLayout lowerHeader = new LinearLayout(this);
        lowerHeader.setGravity(Gravity.CENTER_VERTICAL);
        lowerHeader.setPadding(dp(4), 0, dp(4), dp(5));
        TextView lowerTitle = new TextView(this);
        lowerTitle.setText("02  /  PAINEL INFERIOR");
        lowerTitle.setTextColor(Color.rgb(255, 65, 78));
        lowerTitle.setTextSize(10);
        lowerTitle.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        lowerHeader.addView(lowerTitle, new LinearLayout.LayoutParams(0, dp(22), 1));
        TextView lowerState = new TextView(this);
        lowerState.setText("GUNNER SPLIT");
        lowerState.setTextColor(Color.rgb(165, 125, 132));
        lowerState.setTextSize(9);
        lowerState.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        lowerHeader.addView(lowerState);
        secondPane.addView(lowerHeader);

        LinearLayout secondAddressRow = new LinearLayout(this);
        secondAddressRow.setGravity(Gravity.CENTER_VERTICAL);
        secondAddressRow.setPadding(dp(4), dp(3), dp(4), dp(3));
        secondAddressRow.setBackground(makePanelBackground(Color.rgb(14, 9, 12), Color.rgb(100, 18, 30), dp(1), dp(10)));
        secondAddressBar = new EditText(this);
        secondAddressBar.setSingleLine(true);
        secondAddressBar.setTextColor(Color.WHITE);
        secondAddressBar.setHintTextColor(Color.rgb(150, 125, 132));
        secondAddressBar.setHint("Pesquisar ou inserir endereço");
        secondAddressBar.setTextSize(12);
        secondAddressBar.setPadding(dp(10), 0, dp(6), 0);
        secondAddressBar.setBackgroundColor(Color.TRANSPARENT);
        secondAddressBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        secondAddressRow.addView(secondAddressBar, new LinearLayout.LayoutParams(0, dp(42), 1));
        Button secondGo = makeButton("IR  ›");
        secondGo.setTextSize(11);
        secondGo.setContentDescription("Abrir endereço no painel inferior");
        secondGo.setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_media_play, 0, 0, 0);
        secondGo.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        secondGo.setCompoundDrawablePadding(dp(3));
        LinearLayout.LayoutParams secondGoParams = new LinearLayout.LayoutParams(dp(66), dp(40));
        secondGoParams.leftMargin = dp(5);
        secondAddressRow.addView(secondGo, secondGoParams);
        secondGo.setOnClickListener(v -> openSecondAddress());
        secondPane.addView(secondAddressRow);

        LinearLayout secondActions = new LinearLayout(this);
        secondActions.setGravity(Gravity.CENTER);
        secondActions.setPadding(0, dp(6), 0, dp(2));

        Button swap = makeButton("⇅  TROCAR");
        swap.setTextSize(10);
        swap.setContentDescription("Trocar os websites de posição");
        swap.setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_revert, 0, 0, 0);
        swap.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        swap.setCompoundDrawablePadding(dp(4));
        LinearLayout.LayoutParams swapParams = new LinearLayout.LayoutParams(0, dp(42), 1);
        swapParams.weight = 1.2f;
        swapParams.leftMargin = dp(5);
        secondActions.addView(swap, swapParams);
        swap.setOnClickListener(v -> swapSplitPages());

        Button closeSplit = makeButton("✕  FECHAR");
        closeSplit.setTextSize(10);
        closeSplit.setContentDescription("Fechar divisão de ecrã");
        closeSplit.setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_close_clear_cancel, 0, 0, 0);
        closeSplit.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        closeSplit.setCompoundDrawablePadding(dp(4));
        LinearLayout.LayoutParams closeParams = new LinearLayout.LayoutParams(0, dp(42), 1.2f);
        closeParams.leftMargin = dp(5);
        secondActions.addView(closeSplit, closeParams);
        closeSplit.setOnClickListener(v -> closeSplitScreen());
        secondPane.addView(secondActions);

        secondWebView = new WebView(this);
        secondWebView.setBackgroundColor(Color.rgb(5, 3, 5));
        secondPane.addView(secondWebView, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        secondAddressBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) { openSecondAddress(); return true; }
            return false;
        });
        browserContainer.addView(secondPane, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(browserContainer, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(dp(8), dp(8), dp(8), dp(9));
        controls.setBackground(makePanelBackground(Color.rgb(12, 4, 7), Color.rgb(115, 0, 16), dp(1), dp(14)));

        backOrStopButton = makeButton("‹  VOLTAR");
        backOrStopButton.setOnClickListener(v -> {
            if (autoRefreshRunning) {
                stopAutoRefresh();
                Toast.makeText(this, "Auto Refresh parado", Toast.LENGTH_SHORT).show();
            } else if (webView.canGoBack()) {
                webView.goBack();
            }
        });
        controls.addView(backOrStopButton, new LinearLayout.LayoutParams(0, dp(46), 1));

        Button autoRefresh = makeButton("⟳  AUTO REFRESH");
        autoRefresh.setOnClickListener(v -> showAutoRefreshDialog(false));
        controls.addView(autoRefresh, new LinearLayout.LayoutParams(0, dp(46), 1.6f));

        Button clear = makeButton("⌫  LIMPAR");
        clear.setOnClickListener(v -> {
            String upper = webView != null ? webView.getUrl() : null;
            String lower = secondWebView != null ? secondWebView.getUrl() : null;
            if (upper == null || upper.isEmpty()) upper = "https://www.google.com";
            if (lower == null || lower.isEmpty()) lower = "https://www.google.com";
            final String upperPage = upper;
            final String lowerPage = lower;
            if (webView != null) webView.stopLoading();
            if (secondWebView != null) secondWebView.stopLoading();
            clearBrowserData(() -> {
                if (webView != null) webView.loadUrl(upperPage);
                if (splitScreenActive && secondWebView != null) secondWebView.loadUrl(lowerPage);
                Toast.makeText(this, "Dados locais dos dois painéis eliminados", Toast.LENGTH_LONG).show();
            });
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

    private TextView addMonitorItem(LinearLayout parent, String icon, String label,
            String initialValue, int accentColor) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        TextView heading = new TextView(this);
        heading.setText(icon + "  " + label);
        heading.setTextColor(accentColor);
        heading.setTextSize(10);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        item.addView(heading);
        TextView value = new TextView(this);
        value.setText(initialValue);
        value.setTextColor(Color.WHITE);
        value.setTextSize(15);
        value.setTypeface(null, android.graphics.Typeface.BOLD);
        value.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        valueParams.topMargin = dp(3);
        item.addView(value, valueParams);
        parent.addView(item, new LinearLayout.LayoutParams(0, dp(48), 1));
        return value;
    }

    private void addMonitorDivider(LinearLayout parent) {
        android.view.View divider = new android.view.View(this);
        divider.setBackgroundColor(Color.rgb(115, 20, 32));
        parent.addView(divider, new LinearLayout.LayoutParams(dp(1), dp(30)));
    }

    private GradientDrawable makePanelBackground(int fill, int stroke, int strokeWidth, int radius) {
        GradientDrawable drawable = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{fill, fill});
        drawable.setCornerRadius(radius);
        drawable.setStroke(strokeWidth, stroke);
        return drawable;
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(10);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        b.setAllCaps(false);
        b.setLetterSpacing(0.04f);
        b.setPadding(dp(5), 0, dp(5), 0);
        b.setBackground(makePanelBackground(Color.rgb(12, 0, 0), Color.RED, dp(1), dp(10)));
        b.setElevation(dp(3));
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

            @Override
            public void onReceivedError(WebView view,
                    android.webkit.WebResourceRequest request,
                    android.webkit.WebResourceError error) {
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        configureSecondaryBrowser();
    }

    private void configureSecondaryBrowser() {
        if (secondWebView == null) return;
        WebSettings settings = secondWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        secondWebView.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
                if (secondAddressBar != null) secondAddressBar.setText(url);
            }
            @Override public void onPageFinished(WebView view, String url) {
                if (secondAddressBar != null) secondAddressBar.setText(url);
            }
        });
        secondWebView.setWebChromeClient(new WebChromeClient());
    }

    private String normalizeAddress(String value) {
        String input = value == null ? "" : value.trim();
        if (input.isEmpty()) return "";
        if (input.matches("(?i)^https?://.*")) return input;
        if (input.matches("(?i)^[a-z0-9.-]+\\.[a-z]{2,}(/.*)?$")) return "https://" + input;
        return "https://www.google.com/search?q=" + android.net.Uri.encode(input);
    }

    private void openSecondAddress() {
        String url = normalizeAddress(secondAddressBar.getText().toString());
        if (url.isEmpty()) return;
        ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(secondAddressBar.getWindowToken(), 0);
        secondWebView.loadUrl(url);
    }

    private void openAddress() {
        String value = addressBar.getText().toString().trim();
        if (value.isEmpty()) return;
        String url = normalizeAddress(value);
        ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE))
            .hideSoftInputFromWindow(addressBar.getWindowToken(), 0);
        webView.loadUrl(url);
    }

    private void showFutureMenu() {
        AlertDialog menu = new AlertDialog.Builder(this)
            .setTitle("GUNNER  /  FUNCIONALIDADES")
            .setItems(new String[]{"DIVIDIR ECRÃ"}, (dialog, which) -> {
                if (which == 0) openSplitScreen();
            })
            .setNegativeButton("FECHAR", (dialog, which) -> dialog.dismiss())
            .create();
        menu.setOnShowListener(ignored -> {
            if (menu.getWindow() != null) {
                menu.getWindow().setBackgroundDrawable(makePanelBackground(
                    Color.rgb(12, 0, 0), Color.RED, dp(1), dp(14)));
            }
            Button close = menu.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (close != null) close.setTextColor(Color.RED);
            android.widget.ListView list = menu.getListView();
            if (list != null) {
                list.setDivider(new android.graphics.drawable.ColorDrawable(Color.rgb(90, 0, 0)));
                list.setDividerHeight(dp(1));
                list.setBackgroundColor(Color.rgb(12, 0, 0));
            }
        });
        menu.show();
    }

    private void openSplitScreen() {
        if (splitScreenActive) {
            Toast.makeText(this, "Divisão de ecrã já está ativa", Toast.LENGTH_SHORT).show();
            return;
        }
        splitScreenActive = true;
        upperPaneWeight = 1f;
        lowerPaneWeight = 1f;
        if (secondWebView.getUrl() == null) secondWebView.loadUrl("https://www.google.com");
        secondPane.setVisibility(View.VISIBLE);
        splitDivider.setVisibility(View.VISIBLE);
        applySplitWeights();
        Toast.makeText(this, "GUNNER SPLIT SCREEN ativado", Toast.LENGTH_SHORT).show();
    }

    private void applySplitWeights() {
        if (browserContainer == null || secondPane == null) return;
        LinearLayout.LayoutParams upper = (LinearLayout.LayoutParams) webView.getLayoutParams();
        upper.height = 0;
        upper.weight = upperPaneWeight;
        webView.setLayoutParams(upper);
        LinearLayout.LayoutParams lower = (LinearLayout.LayoutParams) secondPane.getLayoutParams();
        lower.height = 0;
        lower.weight = lowerPaneWeight;
        secondPane.setLayoutParams(lower);
    }

    private void closeSplitScreen() {
        splitScreenActive = false;
        secondPane.setVisibility(View.GONE);
        splitDivider.setVisibility(View.GONE);
        LinearLayout.LayoutParams upper = (LinearLayout.LayoutParams) webView.getLayoutParams();
        upper.height = 0;
        upper.weight = 1f;
        webView.setLayoutParams(upper);
        if (secondWebView != null) secondWebView.stopLoading();
        Toast.makeText(this, "Divisão fechada", Toast.LENGTH_SHORT).show();
    }

    private void swapSplitPages() {
        if (!splitScreenActive || secondWebView == null) return;
        String first = webView.getUrl();
        String second = secondWebView.getUrl();
        if (first == null || first.isEmpty()) first = "https://www.google.com";
        if (second == null || second.isEmpty()) second = "https://www.google.com";
        webView.loadUrl(second);
        secondWebView.loadUrl(first);
        addressBar.setText(second);
        secondAddressBar.setText(first);
    }

    private void showAutoRefreshDialog(boolean lowerScreen) {
        long selectedInterval = autoRefreshIntervalMs;
        boolean selectedKeepScreenOn = keepScreenOnForRefresh;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(12), dp(20), dp(12));
        panel.setBackgroundColor(Color.rgb(12, 4, 7));

        TextView intervalLabel = new TextView(this);
        intervalLabel.setText("Intervalo de atualização — AMBAS AS TELAS");
        intervalLabel.setTextSize(14);
        intervalLabel.setTextColor(Color.RED);
        intervalLabel.setTypeface(Typeface.DEFAULT_BOLD);
        panel.addView(intervalLabel);

        LinearLayout intervalRow = new LinearLayout(this);
        intervalRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText intervalInput = new EditText(this);
        intervalInput.setSingleLine(true);
        intervalInput.setTextColor(Color.WHITE);
        intervalInput.setHintTextColor(Color.rgb(170, 110, 120));
        intervalInput.setBackground(makePanelBackground(Color.rgb(25, 7, 12), Color.rgb(190, 0, 25), dp(1), dp(8)));
        intervalInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        intervalInput.setText(String.valueOf(selectedInterval >= 1000
            ? selectedInterval / 1000 : selectedInterval));
        intervalInput.setSelectAllOnFocus(true);
        intervalRow.addView(intervalInput, new LinearLayout.LayoutParams(0, dp(52), 1));

        Spinner unitSpinner = new Spinner(this);
        String[] units = {"segundos", "ms"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_dropdown_item, units);
        unitSpinner.setAdapter(adapter);
        unitSpinner.setSelection(selectedInterval >= 1000 ? 0 : 1);
        intervalRow.addView(unitSpinner, new LinearLayout.LayoutParams(dp(125), dp(52)));
        panel.addView(intervalRow);

        TextView quickLabel = new TextView(this);
        quickLabel.setText("Tempos rápidos");
        quickLabel.setTextSize(13);
        quickLabel.setTextColor(Color.RED);
        quickLabel.setTypeface(Typeface.DEFAULT_BOLD);
        quickLabel.setPadding(0, dp(12), 0, dp(5));
        panel.addView(quickLabel);

        int[][] presets = {{1, 2, 5}, {10, 15, 30, 60}};
        for (int[] presetRow : presets) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            for (int seconds : presetRow) {
                Button preset = new Button(this);
                preset.setText(seconds + "s");
                preset.setTextSize(12);
                preset.setTextColor(Color.WHITE);
                preset.setBackground(makePanelBackground(Color.rgb(18, 0, 0), Color.RED, dp(1), dp(8)));
                preset.setAllCaps(false);
                preset.setOnClickListener(v -> {
                    intervalInput.setText(String.valueOf(seconds));
                    unitSpinner.setSelection(0);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1);
                lp.setMargins(dp(2), dp(2), dp(2), dp(2));
                row.addView(preset, lp);
            }
            panel.addView(row);
        }

        CheckBox keepScreen = new CheckBox(this);
        keepScreen.setText("Manter tela ligada durante o Auto Refresh");
        keepScreen.setTextSize(13);
        keepScreen.setTextColor(Color.WHITE);
        keepScreen.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.RED));
        keepScreen.setChecked(selectedKeepScreenOn);
        keepScreen.setPadding(0, dp(10), 0, 0);
        panel.addView(keepScreen);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Auto Refresh")
            .setView(panel)
            .setPositiveButton("Iniciar", null)
            .setNegativeButton("Parar", null)
            .setNeutralButton("Fechar", (d, which) -> d.dismiss())
            .create();

        dialog.setOnShowListener(ignored -> {
            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(makePanelBackground(
                    Color.rgb(15, 4, 8), Color.rgb(225, 0, 30), dp(1), dp(16)));
            }
            int[] dialogButtons = {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL};
            for (int which : dialogButtons) {
                Button action = dialog.getButton(which);
                if (action != null) action.setTextColor(Color.RED);
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String raw = intervalInput.getText().toString().trim();
                if (raw.isEmpty()) {
                    intervalInput.setError("Indica um intervalo");
                    return;
                }
                long amount;
                try {
                    amount = Long.parseLong(raw);
                } catch (NumberFormatException e) {
                    intervalInput.setError("Intervalo inválido");
                    return;
                }
                long interval = unitSpinner.getSelectedItemPosition() == 0
                    ? amount * 1000L : amount;
                if (interval < 250L || interval > 86400000L) {
                    intervalInput.setError("Usa entre 250 ms e 24 horas");
                    return;
                }
                startAutoRefresh(interval, keepScreen.isChecked());
                dialog.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
                stopAutoRefresh();
                dialog.dismiss();
            });
        });
        dialog.show();
    }

    private void startAutoRefresh(long intervalMs, boolean keepScreenOn) {
        stopAutoRefresh();
        autoRefreshIntervalMs = intervalMs;
        refreshesSinceLastClear = 0;
        totalRefreshes = 0;
        autoRefreshStartedAt = android.os.SystemClock.elapsedRealtime();
        autoRefreshRunning = true;
        updateBackOrStopButton();
        updateAutoRefreshStatus();
        refreshHandler.removeCallbacks(statusTicker);
        refreshHandler.post(statusTicker);
        keepScreenOnForRefresh = keepScreenOn;
        if (keepScreenOnForRefresh) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        autoRefreshTask = new Runnable() {
            @Override
            public void run() {
                if (!autoRefreshRunning || webView == null) return;
                performAutoRefresh();
                if (autoRefreshRunning) {
                    refreshHandler.postDelayed(this, autoRefreshIntervalMs);
                }
            }
        };
        refreshHandler.postDelayed(autoRefreshTask, autoRefreshIntervalMs);
        android.content.Intent serviceIntent = new android.content.Intent(this, BackgroundRefreshService.class);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
        Toast.makeText(this, "Auto Refresh iniciado — segundo plano ativo", Toast.LENGTH_SHORT).show();
    }

    private void stopAutoRefresh() {
        autoRefreshRunning = false;
        try { stopService(new android.content.Intent(this, BackgroundRefreshService.class)); } catch (Exception ignored) { }
        refreshHandler.removeCallbacks(statusTicker);
        updateBackOrStopButton();
        updateAutoRefreshStatus();
        if (autoRefreshTask != null) {
            refreshHandler.removeCallbacks(autoRefreshTask);
            autoRefreshTask = null;
        }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void updateBackOrStopButton() {
        if (backOrStopButton != null) {
            backOrStopButton.setText(autoRefreshRunning ? "PARAR" : "VOLTAR");
        }
    }

    private void updateAutoRefreshStatus() {
        if (autoRefreshStatus == null) return;
        long elapsed = autoRefreshRunning
            ? android.os.SystemClock.elapsedRealtime() - autoRefreshStartedAt : 0L;
        long seconds = elapsed / 1000L;
        long hours = seconds / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long remainingSeconds = seconds % 60L;
        String time = String.format(java.util.Locale.US, "%02d:%02d:%02d",
            hours, minutes, remainingSeconds);
        if (refreshStateValue != null) {
            refreshStateValue.setText(autoRefreshRunning ? "ATIVO" : "DESATIVADO");
            refreshStateValue.setTextColor(autoRefreshRunning
                ? Color.RED : Color.rgb(175, 115, 125));
        }
        if (refreshTimeValue != null) refreshTimeValue.setText(time);
        if (refreshCountValue != null) refreshCountValue.setText(String.valueOf(totalRefreshes));
    }

    private void performAutoRefresh() {
        if (webView == null) return;

        totalRefreshes++;
        refreshesSinceLastClear++;
        updateAutoRefreshStatus();
        if (refreshesSinceLastClear < CLEAR_EVERY_N_REFRESHES) {
            // Um único temporizador atualiza os dois painéis em simultâneo.
            webView.reload();
            if (splitScreenActive && secondWebView != null) secondWebView.reload();
            return;
        }

        // Na quarta atualização, limpa todos os dados locais e reinicia o ciclo.
        refreshesSinceLastClear = 0;
        String current = webView.getUrl();
        if (current == null || current.isEmpty()) current = "https://www.google.com";
        final String upperPage = current;
        String lowerPage = secondWebView != null ? secondWebView.getUrl() : null;
        if (lowerPage == null || lowerPage.isEmpty()) lowerPage = "https://www.google.com";
        final String lowerPageFinal = lowerPage;
        webView.stopLoading();
        if (splitScreenActive && secondWebView != null) secondWebView.stopLoading();
        clearBrowserData(() -> {
            if (webView != null && autoRefreshRunning) webView.loadUrl(upperPage);
            if (splitScreenActive && secondWebView != null && autoRefreshRunning) secondWebView.loadUrl(lowerPageFinal);
        });
    }

    private void clearBrowserData(Runnable onComplete) {
        // Remove dados de sessão e armazenamento web dos dois painéis.
        runStorageCleanupScript(webView);
        runStorageCleanupScript(secondWebView);

        CookieManager cookies = CookieManager.getInstance();
        cookies.removeAllCookies(success -> {
            cookies.flush();

            if (webView != null) {
                webView.stopLoading();
                webView.clearCache(true);
                webView.clearHistory();
                webView.clearFormData();
                webView.clearSslPreferences();
            }
            if (secondWebView != null) {
                secondWebView.stopLoading();
                secondWebView.clearCache(true);
                secondWebView.clearHistory();
                secondWebView.clearFormData();
                secondWebView.clearSslPreferences();
            }

            // HTML5 local storage, IndexedDB, WebSQL e restantes dados de origem.
            WebStorage.getInstance().deleteAllData();

            // Credenciais HTTP e formulários guardados pelo WebView.
            try {
                android.webkit.WebViewDatabase database = android.webkit.WebViewDatabase.getInstance(this);
                database.clearHttpAuthUsernamePassword();
                database.clearFormData();
                database.clearUsernamePassword();
            } catch (Exception ignored) { }

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                cookies.flush();
                if (onComplete != null) onComplete.run();
            }, 350L);
        });
    }

    private void runStorageCleanupScript(WebView target) {
        if (target == null) return;
        String script = "(function(){"
            + "try{localStorage.clear();}catch(e){}"
            + "try{sessionStorage.clear();}catch(e){}"
            + "try{if(window.caches&&caches.keys){caches.keys().then(function(keys){keys.forEach(function(k){caches.delete(k);});});}}catch(e){}"
            + "try{if(window.indexedDB&&indexedDB.databases){indexedDB.databases().then(function(dbs){dbs.forEach(function(db){if(db.name)indexedDB.deleteDatabase(db.name);});});}}catch(e){}"
            + "return 'GUNNER_STORAGE_CLEARED';"
            + "})();";
        try { target.evaluateJavascript(script, null); } catch (Exception ignored) { }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        stopAutoRefresh();
        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }
        if (secondWebView != null) {
            secondWebView.stopLoading();
            secondWebView.destroy();
        }
        super.onDestroy();
    }
}
