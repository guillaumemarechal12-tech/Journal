package be.guillaume.journal;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private static final int EXPORT = 1;
    private static final int IMPORT = 2;
    private static final int MAX_IMPORT = 50 * 1024 * 1024;

    private Notes notes;
    private WebView web;
    private String toExport;

    @Override
    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) toExport = state.getString("toExport");
        notes = new Notes(getApplicationContext());

        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.anthracite));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Telephone");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true; // Journal n'ouvre aucune autre page.
            }
        });

        // Suit le doigt même après la sélection automatique du mot, pour l'appui de 3 secondes.
        float slop = 12 * getResources().getDisplayMetrics().density;
        web.setOnTouchListener(new View.OnTouchListener() {
            private float x;
            private float y;
            private boolean held;

            @Override
            @SuppressLint("ClickableViewAccessibility")
            public boolean onTouch(View v, MotionEvent e) {
                int action = e.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    x = e.getX();
                    y = e.getY();
                    held = true;
                } else if (held && (action != MotionEvent.ACTION_MOVE || Math.hypot(e.getX() - x, e.getY() - y) > slop)) {
                    held = false;
                    web.evaluateJavascript("window.journalLache&&journalLache()", null);
                }
                return false;
            }
        });

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(getColor(R.color.anthracite));
        root.addView(web);
        getWindow().setDecorFitsSystemWindows(false);
        // La page occupe la place laissée par les barres et le clavier : la barre du haut reste visible.
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
        // Sur les lettres, le geste « retour » d'Android est neutralisé (200 dp au plus, limite du système).
        web.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            float dp = getResources().getDisplayMetrics().density;
            int w = r - l, middle = (b - t) / 2 + Math.round(24 * dp), half = Math.round(100 * dp);
            v.setSystemGestureExclusionRects(Collections.singletonList(new Rect(w - Math.round(40 * dp), middle - half, w, middle + half)));
        });
        setContentView(root);
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (toExport != null && toExport.length() < 200000) out.putString("toExport", toExport);
    }

    @Override
    protected void onPause() {
        web.evaluateJavascript("window.journalGarder&&journalGarder()", null);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        web.evaluateJavascript("!!(window.journalRetour&&journalRetour())", handled -> {
            if (!"true".equals(handled)) moveTaskToBack(true);
        });
    }

    private void tell(String text) {
        web.evaluateJavascript("journalDit(" + JSONObject.quote(text) + ")", null);
    }

    @SuppressWarnings("deprecation")
    private void open(Intent intent, int code) {
        try {
            startActivityForResult(intent, code);
        } catch (RuntimeException e) {
            tell("Aucune application de fichiers trouvée.");
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        Uri uri = result == RESULT_OK && data != null ? data.getData() : null;
        if (code == EXPORT) {
            String text = toExport;
            toExport = null;
            if (uri == null) return;
            if (text == null) {
                tell("Export raté, recommence.");
                return;
            }
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
                tell("Enregistré dans le fichier choisi");
            } catch (Exception e) {
                tell("Export raté, recommence.");
            }
        } else if (code == IMPORT && uri != null) {
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                ByteArrayOutputStream all = new ByteArrayOutputStream();
                byte[] part = new byte[65536];
                for (int n; (n = in.read(part)) > 0; ) {
                    all.write(part, 0, n);
                    if (all.size() > MAX_IMPORT) throw new IllegalStateException("trop gros");
                }
                String text = new String(all.toByteArray(), StandardCharsets.UTF_8);
                web.evaluateJavascript("journalRecu(" + JSONObject.quote(text) + ")", null);
            } catch (Exception e) {
                tell("Impossible de lire ce fichier.");
            }
        }
    }

    /** Ce que la page peut demander au téléphone. */
    private final class Bridge {
        @JavascriptInterface
        public String all() throws Exception {
            return notes.all();
        }

        @JavascriptInterface
        public boolean put(String id, String json) {
            return notes.put(id, json);
        }

        @JavascriptInterface
        public boolean remove(String id) {
            return notes.remove(id);
        }

        @JavascriptInterface
        public void exportFile(String name, String json) {
            runOnUiThread(() -> {
                toExport = json;
                open(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/json").putExtra(Intent.EXTRA_TITLE, name), EXPORT);
            });
        }

        @JavascriptInterface
        public void importFile() {
            runOnUiThread(() -> open(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), IMPORT));
        }
    }
}
