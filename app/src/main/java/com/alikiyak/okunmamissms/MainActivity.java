package com.alikiyak.okunmamissms;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int REQ_PERMS = 42;

    private static final int BG = Color.parseColor("#101418");
    private static final int CARD = Color.parseColor("#1C232B");
    private static final int ACCENT = Color.parseColor("#1E88E5");
    private static final int BADGE = Color.parseColor("#E53935");
    private static final int TEXT = Color.parseColor("#ECEFF1");
    private static final int SUB = Color.parseColor("#90A4AE");

    private LinearLayout listArea;
    private TextView summary;
    private final Map<String, String> nameCache = new HashMap<>();
    private final SimpleDateFormat dateFmt =
            new SimpleDateFormat("dd.MM.yyyy HH:mm", new Locale("tr", "TR"));

    private static class Sms {
        String address, body;
        long date;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(20), dp(16), dp(8));

        TextView title = new TextView(this);
        title.setText("Okunmamış SMS");
        title.setTextColor(TEXT);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        summary = new TextView(this);
        summary.setTextColor(SUB);
        summary.setTextSize(15);
        summary.setPadding(0, dp(4), 0, dp(12));
        root.addView(summary);

        Button refresh = new Button(this);
        refresh.setText("Yenile");
        refresh.setTextColor(Color.WHITE);
        refresh.setAllCaps(false);
        refresh.setBackground(rounded(ACCENT, 12));
        refresh.setOnClickListener(v -> load());
        root.addView(refresh, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));

        ScrollView scroll = new ScrollView(this);
        listArea = new LinearLayout(this);
        listArea.setOrientation(LinearLayout.VERTICAL);
        listArea.setPadding(0, dp(12), 0, dp(12));
        scroll.addView(listArea);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView credit = new TextView(this);
        credit.setText("Yönetici: Ali Kıyak");
        credit.setTextColor(SUB);
        credit.setTextSize(12);
        credit.setGravity(Gravity.CENTER);
        credit.setPadding(0, dp(6), 0, dp(6));
        root.addView(credit);

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            load();
        } else {
            showPermissionNeeded();
            requestPermissions(new String[]{
                    Manifest.permission.READ_SMS,
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.RECEIVE_SMS}, REQ_PERMS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
            load();
        } else {
            showPermissionNeeded();
        }
    }

    private void showPermissionNeeded() {
        listArea.removeAllViews();
        summary.setText("SMS okuma izni gerekli");
        TextView t = message("Uygulamanın okunmamış mesajları gösterebilmesi için SMS izni vermelisin.\n\n"
                + "İzin penceresi çıkmazsa: Ayarlar → Uygulamalar → Okunmamış SMS → İzinler → SMS → İzin ver.");
        listArea.addView(t);
        Button settings = new Button(this);
        settings.setText("Uygulama ayarlarını aç");
        settings.setAllCaps(false);
        settings.setTextColor(Color.WHITE);
        settings.setBackground(rounded(ACCENT, 12));
        settings.setOnClickListener(v -> {
            Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        lp.topMargin = dp(12);
        listArea.addView(settings, lp);
    }

    @Override
    protected void onPause() {
        super.onPause();
        UnreadWidget.updateAll(this);
    }

    private void load() {
        UnreadWidget.updateAll(this);
        listArea.removeAllViews();
        LinkedHashMap<String, List<Sms>> bySender = new LinkedHashMap<>();
        int total = 0;

        try (Cursor c = getContentResolver().query(
                Uri.parse("content://sms/inbox"),
                new String[]{"address", "body", "date"},
                "read = 0", null, "date DESC")) {
            if (c != null) {
                while (c.moveToNext()) {
                    Sms s = new Sms();
                    s.address = c.getString(0) == null ? "Bilinmeyen" : c.getString(0);
                    s.body = c.getString(1) == null ? "" : c.getString(1);
                    s.date = c.getLong(2);
                    List<Sms> l = bySender.get(s.address);
                    if (l == null) {
                        l = new ArrayList<>();
                        bySender.put(s.address, l);
                    }
                    l.add(s);
                    total++;
                }
            }
        } catch (Exception e) {
            summary.setText("Mesajlar okunamadı");
            listArea.addView(message("Hata: " + e.getMessage()));
            return;
        }

        if (total == 0) {
            summary.setText("Okunmamış mesaj yok ✓");
            TextView t = message("Harika! Tüm SMS'lerin okunmuş.");
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(16), dp(40), dp(16), dp(40));
            listArea.addView(t);
            return;
        }

        summary.setText(total + " okunmamış mesaj · " + bySender.size() + " gönderen");

        for (Map.Entry<String, List<Sms>> e : bySender.entrySet()) {
            listArea.addView(senderCard(e.getKey(), e.getValue()));
        }
    }

    private View senderCard(String address, List<Sms> msgs) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(CARD, 16));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView name = new TextView(this);
        String contact = contactName(address);
        name.setText(contact != null ? contact : address);
        name.setTextColor(TEXT);
        name.setTextSize(17);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(name, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = new TextView(this);
        badge.setText(String.valueOf(msgs.size()));
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(13);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setMinWidth(dp(26));
        badge.setPadding(dp(8), dp(2), dp(8), dp(2));
        badge.setBackground(rounded(BADGE, 13));
        head.addView(badge);
        card.addView(head);

        if (contact != null) {
            TextView num = new TextView(this);
            num.setText(address);
            num.setTextColor(SUB);
            num.setTextSize(12);
            card.addView(num);
        }

        for (Sms s : msgs) {
            TextView d = new TextView(this);
            d.setText(dateFmt.format(new Date(s.date)));
            d.setTextColor(ACCENT);
            d.setTextSize(12);
            d.setPadding(0, dp(10), 0, 0);
            card.addView(d);

            TextView b = new TextView(this);
            b.setText(s.body);
            b.setTextColor(TEXT);
            b.setTextSize(15);
            b.setTextIsSelectable(true);
            card.addView(b);
        }

        TextView open = new TextView(this);
        open.setText("Mesajlar uygulamasında aç ›");
        open.setTextColor(ACCENT);
        open.setTextSize(14);
        open.setPadding(0, dp(12), 0, 0);
        card.addView(open);

        card.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("sms:" + address)));
            } catch (Exception ignored) { }
        });
        return card;
    }

    private String contactName(String number) {
        if (nameCache.containsKey(number)) return nameCache.get(number);
        String result = null;
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            try (Cursor c = getContentResolver().query(
                    Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
                    new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) result = c.getString(0);
            } catch (Exception ignored) { }
        }
        nameCache.put(number, result);
        return result;
    }

    private TextView message(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(TEXT);
        t.setTextSize(15);
        return t;
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
