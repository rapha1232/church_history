package org.hcc.history;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import java.util.ArrayList;
import java.util.List;

/** The items of a scrolling widget on Android 11 and older (from Android 12 the widget carries them itself). */
public class WidgetList extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent i) {
        return new Factory(getApplicationContext(), i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1), i.getIntExtra("kind", -1));
    }

    static final class Factory implements RemoteViewsFactory {
        final Context c; final int id, kind;
        List<RemoteViews> items = new ArrayList<>();

        Factory(Context c, int id, int kind) { this.c = c; this.id = id; this.kind = kind; }

        @Override public void onCreate() { }
        @Override public void onDataSetChanged() {
            try { items = id < 0 || kind < 0 ? new ArrayList<>() : Widgets.items(c, kind, id); } catch (Exception e) { items = new ArrayList<>(); }
        }
        @Override public void onDestroy() { items.clear(); }
        @Override public int getCount() { return items.size(); }
        @Override public RemoteViews getViewAt(int p) { return p < items.size() ? items.get(p) : null; }
        @Override public RemoteViews getLoadingView() { return null; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public long getItemId(int p) { return p; }
        @Override public boolean hasStableIds() { return false; }
    }
}
