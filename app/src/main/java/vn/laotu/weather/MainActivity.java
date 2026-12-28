package vn.laotu.weather;
import android.app.Activity;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.webkit.*;
import java.io.*;

public class MainActivity extends Activity {
  private WebView web;
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    web.setFitsSystemWindows(true);
    setContentView(web);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setGeolocationEnabled(true);
    web.addJavascriptInterface(new Bridge(), "App");
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onGeolocationPermissionsShowPrompt(String o, GeolocationPermissions.Callback c) { c.invoke(o, true, false); }
    });
    if (checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") != 0)
      requestPermissions(new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, 1);
    else load();
    bars();
  }
  @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) { load(); }
  private void load() {
    try (InputStream in = getAssets().open("index.html")) {
      ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] buf = new byte[65536]; int n;
      while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
      web.loadDataWithBaseURL("https://laotu.local/", o.toString("UTF-8"), "text/html", "UTF-8", null);
    } catch (IOException e) { throw new RuntimeException(e); }
  }
  private void bars() {
    boolean land = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    getWindow().getDecorView().setSystemUiVisibility(land ? View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY : 0);
  }
  @Override public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); bars(); }
  @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) bars(); }
  @Override protected void onPause() { super.onPause(); web.onPause(); }
  @Override protected void onResume() { super.onResume(); web.onResume(); }

  class Bridge {
    @JavascriptInterface public void loc(String name, double lat, double lon) {
      getSharedPreferences("w", 0).edit().putString("place", name).putString("lat", "" + lat).putString("lon", "" + lon).apply();
      Widget.refresh(MainActivity.this);
    }
    @JavascriptInterface public void frame(int scene, int i, String data) {
      try (FileOutputStream f = openFileOutput("f" + scene + "_" + i + ".jpg", 0)) { f.write(Base64.decode(data, 0)); } catch (IOException ignored) {}
    }
    @JavascriptInterface public void done() { Widget.refresh(MainActivity.this); }
  }
}
