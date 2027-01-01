package id.todoku;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;
public class TodoWidget extends AppWidgetProvider {
  public void onUpdate(Context c, AppWidgetManager m, int[] ids) { refresh(c); }
  static void refresh(Context c) {
    String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    StringBuilder s = new StringBuilder("Akhyar To Do");
    try {
      JSONArray a = new JSONArray(c.getSharedPreferences("app", 0).getString("tasks", "[]"));
      for (int i = 0; i < a.length(); i++) {
        JSONObject t = a.getJSONObject(i);
        if (today.equals(t.optString("d")) && !t.optBoolean("ok"))
          s.append("\n○ ").append(t.optString("h")).append(" ").append(t.optString("n"));
      }
    } catch (JSONException e) { }
    RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
    if (c.getSharedPreferences("app", 0).getBoolean("lock", false)) v.setTextViewText(R.id.text, "Akhyar To Do (terkunci)");
    else v.setTextViewText(R.id.text, s);
    v.setOnClickPendingIntent(R.id.text, PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
    AppWidgetManager.getInstance(c).updateAppWidget(new ComponentName(c, TodoWidget.class), v);
  }
}
