package com.boomys.jarvis;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.CalendarContract;
import android.speech.tts.TextToSpeech;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class JarvisService extends Service implements TextToSpeech.OnInitListener {

    public static JarvisService instance;

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<Long> announcedEvents = new HashSet<>();
    private boolean lowBatterySpoken = false;
    private long lastWeather = 0;
    private boolean receiverRegistered = false;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        tts = new TextToSpeech(this, this);

        Notification n;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel("jarvis", "Jarvis", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(ch);
            n = new Notification.Builder(this, "jarvis")
                    .setContentTitle("Jarvis nöbette")
                    .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                    .build();
        } else {
            n = new Notification.Builder(this)
                    .setContentTitle("Jarvis nöbette")
                    .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                    .build();
        }
        startForeground(1, n);

        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        receiverRegistered = true;
        handler.postDelayed(loop, 5000);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            tts.setLanguage(new Locale("tr", "TR"));
            tts.setPitch(0.92f);
            ttsReady = true;
            speak("Nöbet modu etkin, efendim.");
        }
    }

    public void speak(String text) {
        if (ttsReady && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_ADD, null, "j" + System.nanoTime());
        }
    }

    private boolean hasPerm(String p) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                || checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
    }

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            if (level < 0 || scale <= 0) return;
            int pct = level * 100 / scale;
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            if (pct <= 20 && !charging && !lowBatterySpoken) {
                lowBatterySpoken = true;
                speak("Efendim, pil yüzde " + pct + " seviyesine düştü. Şarj önerilir.");
            } else if (pct > 25 || charging) {
                lowBatterySpoken = false;
            }
        }
    };

    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            checkCalendar();
            if (System.currentTimeMillis() - lastWeather > 3 * 3600_000L) {
                checkWeather();
            }
            handler.postDelayed(this, 60_000);
        }
    };

    private void checkCalendar() {
        if (!hasPerm(android.Manifest.permission.READ_CALENDAR)) return;
        long now = System.currentTimeMillis();
        Uri.Builder b = CalendarContract.Instances.CONTENT_URI.buildUpon();
        android.content.ContentUris.appendId(b, now);
        android.content.ContentUris.appendId(b, now + 30 * 60_000L);
        Cursor c = null;
        try {
            c = getContentResolver().query(b.build(),
                    new String[]{
                            CalendarContract.Instances.EVENT_ID,
                            CalendarContract.Instances.TITLE,
                            CalendarContract.Instances.BEGIN},
                    null, null, null);
            while (c != null && c.moveToNext()) {
                long id = c.getLong(0);
                if (announcedEvents.add(id)) {
                    long mins = (c.getLong(2) - now) / 60_000L;
                    speak("Efendim, " + c.getString(1) + " etkinliğinize yaklaşık "
                            + Math.max(mins, 1) + " dakika var.");
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
    }

    private void checkWeather() {
        if (!hasPerm(android.Manifest.permission.ACCESS_COARSE_LOCATION)) return;
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        Location loc = null;
        try {
            loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (loc == null) loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        } catch (SecurityException ignored) {
        }
        if (loc == null) return;
        lastWeather = System.currentTimeMillis();
        final double lat = loc.getLatitude();
        final double lon = loc.getLongitude();
        new Thread(() -> {
            try {
                URL u = new URL("https://api.open-meteo.com/v1/forecast?latitude=" + lat
                        + "&longitude=" + lon
                        + "&hourly=precipitation_probability&forecast_hours=3&timezone=auto");
                BufferedReader r = new BufferedReader(new InputStreamReader(u.openStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
                JSONArray a = new JSONObject(sb.toString())
                        .getJSONObject("hourly").getJSONArray("precipitation_probability");
                int max = 0;
                for (int i = 0; i < a.length(); i++) max = Math.max(max, a.getInt(i));
                if (max >= 60) {
                    final int m = max;
                    handler.post(() -> speak("Efendim, önümüzdeki saatlerde yağmur ihtimali yüzde "
                            + m + ". Şemsiye iyi fikir olabilir."));
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (receiverRegistered) {
            try {
                unregisterReceiver(batteryReceiver);
            } catch (Exception ignored) {
            }
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
