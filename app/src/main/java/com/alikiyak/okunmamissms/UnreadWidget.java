package com.alikiyak.okunmamissms;

import android.Manifest;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.widget.RemoteViews;

public class UnreadWidget extends AppWidgetProvider {

    static final String ACTION_REFRESH = "com.alikiyak.okunmamissms.REFRESH";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        updateAll(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_REFRESH.equals(intent.getAction())) {
            updateAll(context);
        }
    }

    /** Tüm widget'ları güncel okunmamış sayısıyla yeniler. */
    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, UnreadWidget.class));
        if (ids == null || ids.length == 0) return;

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);

        boolean canRead = context.checkSelfPermission(Manifest.permission.READ_SMS)
                == PackageManager.PERMISSION_GRANTED;

        if (!canRead) {
            views.setTextViewText(R.id.widget_count, "!");
            views.setTextViewText(R.id.widget_last, "İzin vermek için dokun");
        } else {
            int count = 0;
            String lastAddress = null;
            String lastBody = null;
            try (Cursor c = context.getContentResolver().query(
                    Uri.parse("content://sms/inbox"),
                    new String[]{"address", "body"},
                    "read = 0", null, "date DESC")) {
                if (c != null) {
                    count = c.getCount();
                    if (c.moveToFirst()) {
                        lastAddress = c.getString(0);
                        lastBody = c.getString(1);
                    }
                }
            } catch (Exception ignored) { }

            views.setTextViewText(R.id.widget_count, String.valueOf(count));
            if (count == 0) {
                views.setTextViewText(R.id.widget_last, "Tümü okundu ✓");
            } else {
                String who = contactName(context, lastAddress);
                if (who == null) who = lastAddress == null ? "Bilinmeyen" : lastAddress;
                String body = lastBody == null ? "" : lastBody.replace('\n', ' ');
                views.setTextViewText(R.id.widget_last, who + ": " + body);
            }
        }

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        Intent open = new Intent(context, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.widget_root,
                PendingIntent.getActivity(context, 0, open, flags));

        Intent refresh = new Intent(context, UnreadWidget.class);
        refresh.setAction(ACTION_REFRESH);
        views.setOnClickPendingIntent(R.id.widget_refresh,
                PendingIntent.getBroadcast(context, 1, refresh, flags));

        manager.updateAppWidget(ids, views);
    }

    private static String contactName(Context context, String number) {
        if (number == null) return null;
        if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) return null;
        try (Cursor c = context.getContentResolver().query(
                Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
                new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) { }
        return null;
    }
}
