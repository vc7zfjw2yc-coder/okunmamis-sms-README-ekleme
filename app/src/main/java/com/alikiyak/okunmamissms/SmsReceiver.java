package com.alikiyak.okunmamissms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

/** Yeni SMS gelince widget'ı günceller. Mesaj uygulaması SMS'i kaydedene kadar kısa süre bekler. */
public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        final PendingResult result = goAsync();
        final Context app = context.getApplicationContext();
        Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(() -> UnreadWidget.updateAll(app), 3000);
        h.postDelayed(() -> {
            UnreadWidget.updateAll(app);
            result.finish();
        }, 8000);
    }
}
