package vn.laotu.weather;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.widget.RemoteViews;
import java.io.*;
import java.net.URL;
import java.util.Calendar;
import org.json.JSONObject;

public class Widget extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    PendingResult r = goAsync();
    new Thread(() -> { draw(c); r.finish(); }).start();
  }
  static void refresh(Context c) { new Thread(() -> draw(c.getApplicationContext())).start(); }

  static synchronized void draw(Context c) {
    SharedPreferences p = c.getSharedPreferences("w", 0);
    try {
      URL u = new URL("https://api.open-meteo.com/v1/forecast?latitude=" + p.getString("lat", "10.776") + "&longitude=" + p.getString("lon", "106.7") + "&current=temperature_2m,weather_code");
      java.net.URLConnection con = u.openConnection(); con.setConnectTimeout(4000); con.setReadTimeout(4000);
      try (BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()))) {
        JSONObject j = new JSONObject(in.readLine()).getJSONObject("current");
        p.edit().putLong("temp", Math.round(j.getDouble("temperature_2m"))).putInt("code", j.getInt("weather_code")).apply();
      }
    } catch (Exception ignored) {}
    Calendar now = Calendar.getInstance();
    int h = now.get(Calendar.HOUR_OF_DAY);
    int scene = p.getInt("code", 0) >= 51 ? 4 : h >= 5 && h < 10 ? 0 : h >= 10 && h < 16 ? 1 : h >= 16 && h < 19 ? 2 : 3;
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    int[] img = {R.id.f0, R.id.f1, R.id.f2, R.id.f3};
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inPreferredConfig = Bitmap.Config.RGB_565;
    for (int i = 0; i < 4; i++) {
      Bitmap b = BitmapFactory.decodeFile(new File(c.getFilesDir(), "f" + scene + "_" + i + ".jpg").getPath(), o);
      if (b != null) v.setImageViewBitmap(img[i], b);
    }
    v.setTextViewText(R.id.place, "⌖ " + p.getString("place", "Mở app để cập nhật"));
    v.setTextViewText(R.id.temp, p.contains("temp") ? p.getLong("temp", 0) + "°C" : "--°C");
    v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
    AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, Widget.class), v);
  }
}
