package br.com.sentinela.tatico;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Lista rolável da agenda: hoje e os próximos dias. */
public class AgendaService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext(), intent.getIntExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, 0));
    }

    static final class Factory implements RemoteViewsFactory {
        private final Context c;
        private final int id;
        private final List<String[]> rows = new ArrayList<>(); // dia, cor, texto, detalhe, data, tipo

        Factory(Context c, int id) {
            this.c = c;
            this.id = id;
        }

        @Override
        public void onCreate() {
        }

        @Override
        public void onDataSetChanged() {
            rows.clear();
            try {
                JSONArray ag = new JSONObject(AlarmStore.widgetJson(c)).optJSONArray("agenda");
                if (ag == null) return;
                boolean showQ = WidgetKit.cfg(c, id).agq;
                SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                SimpleDateFormat out = new SimpleDateFormat("EEE dd", new Locale("pt", "BR"));
                String today = in.format(new Date());
                for (int i = 0; i < ag.length(); i++) {
                    JSONObject d = ag.optJSONObject(i);
                    if (d == null) continue;
                    String date = d.optString("d");
                    String label = date.equals(today) ? "Hoje " + date.substring(8) : out.format(in.parse(date));
                    label = label.substring(0, 1).toUpperCase() + label.substring(1);
                    boolean first = true;
                    String hol = d.optString("h", "");
                    if (!hol.isEmpty()) { rows.add(new String[]{label, "#E0A93B", hol, "feriado", date, ""}); first = false; }
                    JSONArray its = d.optJSONArray("i");
                    if (its != null) for (int k = 0; k < its.length(); k++) {
                        JSONObject o = its.optJSONObject(k);
                        if (o == null) continue;
                        rows.add(new String[]{first ? label : "", o.optString("c", "#8b8b92"), o.optString("t"), o.optString("s"), date, ""});
                        first = false;
                    }
                    JSONArray qs = d.optJSONArray("q");
                    if (showQ && qs != null && qs.length() > 0) {
                        int n = qs.length();
                        for (int k = 0; k < n; k++) {
                            JSONObject o = qs.optJSONObject(k);
                            if (o == null) continue;
                            String br = n == 1 ? "─" : (k == 0 ? "╭" : (k == n - 1 ? "╰" : "├"));
                            rows.add(new String[]{first ? label : "", "", o.optString("l") + "   " + o.optString("p"), br, date, "q"});
                            first = false;
                        }
                    }
                    if (first) rows.add(new String[]{label, "", "Sem registros", "", date, ""});
                }
            } catch (Exception ignored) {
                // sem dados
            }
        }

        @Override
        public void onDestroy() {
            rows.clear();
        }

        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public RemoteViews getViewAt(int pos) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_agenda_item);
            if (pos < 0 || pos >= rows.size()) return v;
            String[] r = rows.get(pos);
            WidgetKit.Th t = WidgetKit.th(c, WidgetKit.cfg(c, id));
            boolean today = r[0].startsWith("Hoje");
            v.setTextViewText(R.id.ai_day, r[0]);
            v.setTextColor(R.id.ai_day, today ? t.accent : t.text);
            v.setTextViewText(R.id.ai_text, r[2]);
            v.setTextColor(R.id.ai_text, isQ ? t.text : (r[1].isEmpty() ? t.muted : t.text));
            v.setTextViewText(R.id.ai_sub, isQ ? "" : r[3]);
            v.setTextColor(R.id.ai_sub, t.muted);
            boolean isQ = "q".equals(r[5]);
            v.setTextViewText(R.id.ai_dot, isQ ? r[3] : (r[1].isEmpty() ? "" : "●"));
            try {
                v.setTextColor(R.id.ai_dot, isQ ? t.muted : android.graphics.Color.parseColor(r[1].isEmpty() ? "#00000000" : r[1]));
            } catch (Exception ignored) {
                v.setTextColor(R.id.ai_dot, t.accent);
            }
            Intent fill = new Intent();
            fill.putExtra("open", "dia");
            fill.putExtra("date", r[4]);
            v.setOnClickFillInIntent(R.id.ai_text, fill);
            v.setOnClickFillInIntent(R.id.ai_day, fill);
            return v;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int pos) {
            return pos;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }
    }
}
