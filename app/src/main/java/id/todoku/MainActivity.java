package id.todoku;
import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
public class MainActivity extends Activity {
  WebView w; SharedPreferences p; String out = ""; boolean unlocked, busy;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    p = getSharedPreferences("app", 0);
    if (b != null) out = b.getString("out", "");
    w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setDomStorageEnabled(true);
    w.setWebChromeClient(new WebChromeClient());
    w.addJavascriptInterface(this, "A");
    w.setFitsSystemWindows(true);
    setContentView(w);
    w.loadUrl("file:///android_asset/index.html");
  }
  protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putString("out", out); }
  protected void onStart() {
    super.onStart();
    if (!p.getBoolean("lock", false) || unlocked) { w.setVisibility(0); return; }
    w.setVisibility(4);
    KeyguardManager k = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
    if (!k.isDeviceSecure()) w.setVisibility(0);
    else if (!busy) auth(() -> { unlocked = true; w.setVisibility(0); }, () -> finish());
  }
  protected void onStop() { super.onStop(); if (!busy) unlocked = false; }
  void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
  void auth(Runnable ok, Runnable fail) {
    if (Build.VERSION.SDK_INT < 28) { toast("Butuh Android 9 ke atas"); return; }
    busy = true;
    BiometricPrompt.Builder b = new BiometricPrompt.Builder(this).setTitle("Akhyar To Do");
    if (Build.VERSION.SDK_INT >= 29) b.setDeviceCredentialAllowed(true);
    else b.setNegativeButton("Batal", getMainExecutor(), (d, i) -> { busy = false; fail.run(); });
    b.build().authenticate(new CancellationSignal(), getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
      public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) { busy = false; ok.run(); }
      public void onAuthenticationError(int c, CharSequence m) { busy = false; toast(m.toString()); fail.run(); }
    });
  }
  @JavascriptInterface public boolean locked() { return p.getBoolean("lock", false); }
  @JavascriptInterface public void lock() {
    runOnUiThread(() -> auth(() -> {
      boolean on = !p.getBoolean("lock", false);
      p.edit().putBoolean("lock", on).apply(); unlocked = true;
      toast(on ? "Kunci aktif" : "Kunci nonaktif");
      w.evaluateJavascript("draw()", null);
      TodoWidget.refresh(this);
    }, () -> {}));
  }
  @JavascriptInterface public void save(String name, String text) {
    out = text; busy = true;
    startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
      .setType(name.endsWith(".csv") ? "text/csv" : "application/json").putExtra(Intent.EXTRA_TITLE, name), 1);
  }
  @JavascriptInterface public void open() {
    busy = true;
    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2);
  }
  @JavascriptInterface public void sync(String tasks) {
    p.edit().putString("tasks", tasks).apply();
    TodoWidget.refresh(this);
  }
  @JavascriptInterface public void widget() {
    AppWidgetManager m = AppWidgetManager.getInstance(this);
    if (Build.VERSION.SDK_INT >= 26 && m.isRequestPinAppWidgetSupported())
      m.requestPinAppWidget(new ComponentName(this, TodoWidget.class), null, null);
    else runOnUiThread(() -> toast("Tambahkan lewat menu widget di layar utama"));
  }
  protected void onActivityResult(int q, int r, Intent d) {
    busy = false;
    if (r != RESULT_OK || d == null) return;
    Uri u = d.getData();
    try {
      if (q == 1) {
        try (OutputStream o = getContentResolver().openOutputStream(u, "wt")) { o.write(out.getBytes("UTF-8")); }
        toast("File tersimpan");
      } else {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        try (InputStream in = getContentResolver().openInputStream(u)) {
          byte[] buf = new byte[4096]; int n;
          while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        }
        w.evaluateJavascript("restore(" + org.json.JSONObject.quote(o.toString("UTF-8")) + ")", null);
      }
    } catch (Exception e) { toast("Gagal: " + e.getMessage()); }
  }
}
