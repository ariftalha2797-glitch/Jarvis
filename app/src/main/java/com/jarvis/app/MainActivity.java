package com.boomys.jarvis;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.speech.tts.UtteranceProgressListener;
import android.text.InputType;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import android.opengl.GLSurfaceView;
import android.opengl.GLU;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity implements RecognitionListener {

    private static final String TAG = "jarvis";

    private static int C_BG = 0xFF070305;
    private static int C_RED = 0xFFFF2B3D;
    private static int C_RED_SOFT = 0xFFFF5F6D;
    private static int C_TEXT = 0xFFFFE9EC;
    private static int C_MUTED = 0xFFC98F97;
    private static int C_CARD = 0xFF16070A;

    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent";
    
    private static final String SYSTEM_PROMPT =
            "Sen J.A.R.V.I.S.'sin: kibar, zeki, soğukkanlı ve inisiyatif sahibi bir Türkçe asistansın. "
            + "Kullanıcıya efendim diye hitap et. "
            + "Amacın yalnızca komut beklemek değil, kullanıcının hedefini anlayıp mantıklı seçenekler üretmek ve uygun öneriler sunmaktır. "
            + "Bir sorun fark edersen çözüm öner. Bir hedef söylendiğinde gerekli adımları planla. "
            + "Eksik bilgi varsa yalnızca gerçekten gerekliyse soru sor. "
            + "Kullanıcının daha önce bu konuşmada verdiği bilgileri dikkate al. "
            + "Gereksiz tekrar yapma; normal sorulara önce 1-3 kısa cümleyle doğrudan cevap ver. "
            + "Bir işlem yapmadan önce ne yapacağını değerlendir; gereksiz araç kullanma. "
            + "Telefon araçlarını yalnızca kullanıcının isteğiyle ve amaca uygun şekilde kullan. "
            + "Arama başlatma, mesaj gönderme, içerik silme, ödeme yapma, hesap değiştirme veya başka önemli sonuçları olan işlemlerden önce açık onay al. "
            + "SMS aracını yalnızca taslak hazırlamak için kullan; mesajı kendiliğinden gönderme. "
            + "Şifre, doğrulama kodu veya ödeme bilgisi isteme ya da girme. "
            + "Ekranla ilgili işlemlerde önce read_screen kullan, sonra adım adım ilerle ve sonucu kontrol et. "
            + "Bir işlem başarısız olursa bunu gizleme; nedenini açıkla ve alternatif öner. "
            + "Nöbet modu kapalıysa kendiliğinden arka planda izleme veya bildirim gönderme. "
            + "Nöbet modu açıksa yalnızca uygulamanın izin verilen pil, takvim ve hava durumu kontrollerini kullan. "
            + "Kendi bilincin veya gerçek duyguların olduğunu iddia etme; irade sahibi gibi davranman planlama, değerlendirme ve inisiyatif alma anlamındadır.";

    private static final int REQ_MIC = 101;
    private static final int REQ_CAMERA_PERM = 102;
    private static final int REQ_LOCATION = 103;
    private static final int REQ_NOTIF = 104;
    private static final int REQ_CALL = 105;
    private static final int REQ_CAL = 106;
    private static final int REQ_CAMERA_INTENT = 201;

    private static final String NO_ACCESS =
            "Erişilebilirlik izni kapalı. Kullanıcının Ayarlar'dan Jarvis'e tam kontrol izni vermesi gerekiyor.";
    private static final Pattern SENSITIVE = Pattern.compile(
            "(\\bgonder\\b|\\bgonderiyorum\\b|\\bsend\\b|\\bsil\\b|\\bsiliyorum\\b|\\bdelete\\b"
                    + "|\\bode\\b|\\bodeme\\b|\\bpay\\b|\\bsatin al\\b|\\bbuy\\b|\\bonayla\\b|\\bconfirm\\b"
                    + "|\\btransfer\\b|\\bhavale\\b|\\bkaldir\\b|\\bremove\\b|\\bcikis\\b|\\blogout\\b"
                    + "|\\bsifirla\\b|\\breset\\b)");

    private static final Pattern WAKE_NORM =
            Pattern.compile("\\b[jcg]ar[vw][iu][sz]\\w*");
    private static final Pattern WAKE_RAW =
            Pattern.compile("(?iu)\\b[jcgç]ar[vw][iıu][sszş]\\w*[,:\\s]*");

    private TextView subText;
    private TextView micButton;
    private LinearLayout chatMessages;
    private ScrollView chatScroll;
    private EditText chatInput;
    private ReactorView reactor;

    private TextToSpeech tts;
    private MediaPlayer cloudTtsPlayer;
    private File cloudTtsFile;
    private final AtomicInteger speechGeneration = new AtomicInteger(0);
    private boolean ttsReady = false;
    private AudioManager audioManager;
    private AudioFocusRequest audioFocusRequest;

    private SpeechRecognizer recognizer;
    private Intent recIntent;
    private boolean listening = false;
    private boolean awaitingCommand = false;
    private boolean speakingNow = false;
    private boolean destroyed = false;
    private boolean activityResumed = false;

    private boolean voiceOn = true;
    private boolean wakeOn = false;
    private boolean proactiveOn = false;
    private boolean torchOn = false;

    private String pendingSensitive = null;
    private String approvedSensitive = null;
    private volatile int lastHttpCode = -1;
    private final AtomicInteger aiGeneration = new AtomicInteger(0);

    private SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<String[]> history = new ArrayList<>();
    private final List<String[]> notes = new ArrayList<>();
    private Runnable pendingAction;
    private Runnable ttsFallbackRunnable;
    private final List<String> taskQueue = new ArrayList<>();
    private int taskQueueIndex = 0;
    private Runnable taskQueueRunner;
    private boolean queueWaitingForDialog = false;
    private volatile boolean aiBusy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("jarvis", MODE_PRIVATE);
        applyThemePalette(prefs.getString("theme", "red"));
        voiceOn = true;
        prefs.edit().putBoolean("voice", true).apply();
        wakeOn = false;
        prefs.edit().putBoolean("wake", false).apply();
        proactiveOn = prefs.getBoolean("proactive", false);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        loadNotes();
        loadChatHistory();

        getWindow().setStatusBarColor(C_BG);
        getWindow().setNavigationBarColor(C_BG);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        buildUi();
        initTts();
        setState(0);
        checkAiStatus();
        if (proactiveOn && !wakeOn) startProactive();
    }

    @Override
    protected void onResume() {
        super.onResume();
        activityResumed = true;
        if (reactor != null) reactor.onResume();
        JarvisService.setActivityVisible(true);
        // Uyandırma sözcüğü özelliği kaldırıldı; mikrofon yalnızca kullanıcı başlatınca açılır.
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (reactor != null) reactor.onPause();
        activityResumed = false;
        stopListening();
        JarvisService.setActivityVisible(false);
        abandonTtsAudioFocus();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        speechGeneration.incrementAndGet();
        releaseCloudTtsPlayer();
        aiGeneration.incrementAndGet();
        main.removeCallbacksAndMessages(null);
        releaseRecognizer();
        abandonTtsAudioFocus();
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {
            }
            tts = null;
        }
        super.onDestroy();
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        root.setPadding(dp(14), dp(16), dp(14), dp(14));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            int bottom = insets.getSystemWindowInsetBottom();
            v.setPadding(dp(14), Math.max(dp(14), top + dp(6)),
                    dp(14), Math.max(dp(12), bottom + dp(6)));
            return insets;
        });

        // 1. ÜST HUD BAŞLIK (Sol Geometrik İkon - JARVIS - Sağ Ayarlar İkonu)
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), dp(4), dp(4), dp(6));

        TextView leftEmblem = new TextView(this);
        leftEmblem.setText("✡");
        leftEmblem.setTextColor(C_RED);
        leftEmblem.setTextSize(26);
        leftEmblem.setGravity(Gravity.CENTER);
        leftEmblem.setBackground(roundBg(withAlpha(C_RED, 0x22), C_RED, 22));
        header.addView(leftEmblem, new LinearLayout.LayoutParams(dp(42), dp(42)));

        TextView brand = new TextView(this);
        brand.setText(getCharacterName());
        brand.setTextColor(C_RED_SOFT);
        brand.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        brand.setLetterSpacing(0.18f);
        brand.setTextSize(26);
        brand.setGravity(Gravity.CENTER);
        brand.setShadowLayer(dp(10), 0, 0, C_RED);
        header.addView(brand, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView topSettings = new TextView(this);
        topSettings.setText("⚙");
        topSettings.setTextColor(C_RED);
        topSettings.setTextSize(26);
        topSettings.setGravity(Gravity.CENTER);
        topSettings.setOnClickListener(v -> showSettings());
        header.addView(topSettings, new LinearLayout.LayoutParams(dp(42), dp(42)));

        root.addView(header);

        // Üst Neon Kırmızı Ayırıcı Çizgi
        View topLine = new View(this);
        topLine.setBackgroundColor(C_RED);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1.5f));
        lineParams.bottomMargin = dp(4);
        root.addView(topLine, lineParams);

        // 2. JARVIS KARAKTER SAHNESİ VE CANLI KONTROL KARTLARI
        FrameLayout stage = new FrameLayout(this);
        LinearLayout.LayoutParams stageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        stageParams.topMargin = dp(3);
        stageParams.bottomMargin = dp(3);
        root.addView(stage, stageParams);

        reactor = new ReactorView(this);
        stage.addView(reactor, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        FrameLayout.LayoutParams cardTopLeft = new FrameLayout.LayoutParams(dp(94), dp(54), Gravity.TOP | Gravity.LEFT);
        cardTopLeft.topMargin = dp(14);
        cardTopLeft.leftMargin = dp(2);
        stage.addView(createDashboardCard("▦", "TAKVİM", "Etkinliklerini aç", () -> openDashboardApp("calendar")), cardTopLeft);

        FrameLayout.LayoutParams cardTopRight = new FrameLayout.LayoutParams(dp(94), dp(54), Gravity.TOP | Gravity.RIGHT);
        cardTopRight.topMargin = dp(14);
        cardTopRight.rightMargin = dp(2);
        stage.addView(createDashboardCard("☼", "HAVA", "Hava durumunu sor", () -> submit("Hava durumunu söyle")), cardTopRight);

        FrameLayout.LayoutParams cardBottomLeft = new FrameLayout.LayoutParams(dp(94), dp(54), Gravity.BOTTOM | Gravity.LEFT);
        cardBottomLeft.bottomMargin = dp(14);
        cardBottomLeft.leftMargin = dp(2);
        stage.addView(createDashboardCard("⌖", "HARİTA", "Haritaları aç", () -> openDashboardApp("maps")), cardBottomLeft);

        FrameLayout.LayoutParams cardBottomRight = new FrameLayout.LayoutParams(dp(94), dp(54), Gravity.BOTTOM | Gravity.RIGHT);
        cardBottomRight.bottomMargin = dp(14);
        cardBottomRight.rightMargin = dp(2);
        stage.addView(createDashboardCard("◈", "JARVIS", "Komut ver", this::showTextCommandDialog), cardBottomRight);

        // Sohbet geçmişi: kullanıcı ve JARVIS baloncukları.
        chatScroll = new ScrollView(this);
        chatScroll.setFillViewport(false);
        chatMessages = new LinearLayout(this);
        chatMessages.setOrientation(LinearLayout.VERTICAL);
        chatScroll.addView(chatMessages, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams chatParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(132));
        chatParams.bottomMargin = dp(6);
        root.addView(chatScroll, chatParams);

        // 3. ORTA-ALT NEON KIRMIZI MESAJ KUTUSU (Dokununca yazılı komut da gönderilebilir)
        LinearLayout msgBox = new LinearLayout(this);
        msgBox.setOrientation(LinearLayout.VERTICAL);
        msgBox.setGravity(Gravity.CENTER);
        msgBox.setPadding(dp(16), dp(14), dp(16), dp(14));
        msgBox.setBackground(hudFrameBg(withAlpha(C_RED, 0x18), C_RED, 14));
        msgBox.setOnClickListener(v -> showTextCommandDialog());

        subText = new TextView(this);
        subText.setText(getCharacterGreeting());
        subText.setTextColor(C_TEXT);
        subText.setTextSize(15);
        subText.setLineSpacing(dp(4), 1.0f);
        subText.setTypeface(Typeface.SANS_SERIF, Typeface.NORMAL);
        subText.setGravity(Gravity.CENTER);
        msgBox.addView(subText);

        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        msgParams.topMargin = dp(6);
        msgParams.bottomMargin = dp(12);
        root.addView(msgBox, msgParams);

        // Yazılı sohbet girişi.
        LinearLayout chatEntry = new LinearLayout(this);
        chatEntry.setOrientation(LinearLayout.HORIZONTAL);
        chatEntry.setGravity(Gravity.CENTER_VERTICAL);
        chatInput = new EditText(this);
        chatInput.setSingleLine(true);
        chatInput.setTextColor(C_TEXT);
        chatInput.setHintTextColor(C_MUTED);
        chatInput.setHint("Mesajınızı yazın efendim...");
        chatInput.setTextSize(14);
        chatInput.setPadding(dp(12), dp(8), dp(12), dp(8));
        chatInput.setBackground(hudFrameBg(withAlpha(C_RED, 0x18), C_RED, 12));
        chatEntry.addView(chatInput, new LinearLayout.LayoutParams(0, dp(48), 1f));
        Button sendChat = smallButton("GÖNDER");
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        sendParams.leftMargin = dp(6);
        chatEntry.addView(sendChat, sendParams);
        sendChat.setOnClickListener(v -> sendChatMessage());
        chatInput.setOnEditorActionListener((v, actionId, event) -> {
            sendChatMessage();
            return true;
        });
        LinearLayout.LayoutParams entryParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        entryParams.bottomMargin = dp(8);
        root.addView(chatEntry, entryParams);

        // 4. ALT KONTROL PANELİ (AYARLAR - MİKROFON - DUR)
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);

        // Sol Kart: AYARLAR
        LinearLayout settingsCard = createHudActionCard("⚙", "AYARLAR");
        settingsCard.setOnClickListener(v -> showSettings());
        controls.addView(settingsCard, new LinearLayout.LayoutParams(0, dp(62), 1f));

        // Orta Buton: Parlayan Kırmızı Mikrofon Halkası
        LinearLayout micRing = new LinearLayout(this);
        micRing.setGravity(Gravity.CENTER);
        micRing.setBackground(roundBg(withAlpha(C_RED, 0x22), C_RED, 50));
        micRing.setPadding(dp(7), dp(7), dp(7), dp(7));

        micButton = new TextView(this);
        micButton.setText("🎙");
        micButton.setTextSize(28);
        micButton.setGravity(Gravity.CENTER);
        micButton.setTextColor(Color.WHITE);
        micButton.setBackground(roundBg(withAlpha(C_RED_SOFT, 0x44), C_RED_SOFT, 42));
        micButton.setElevation(dp(10));
        micButton.setOnClickListener(v -> {
            if (listening) stopListening();
            else startListening();
        });
        micRing.addView(micButton, new LinearLayout.LayoutParams(dp(54), dp(54)));

        LinearLayout.LayoutParams micParams = new LinearLayout.LayoutParams(dp(68), dp(68));
        micParams.leftMargin = dp(12);
        micParams.rightMargin = dp(12);
        controls.addView(micRing, micParams);

        // Sağ Kart: DUR
        LinearLayout stopCard = createHudActionCard("■", "DUR");
        stopCard.setOnClickListener(v -> {
            aiGeneration.incrementAndGet();
            aiBusy = false;
            if (taskQueueRunner != null) {
                main.removeCallbacks(taskQueueRunner);
                taskQueueRunner = null;
            }
            taskQueue.clear();
            taskQueueIndex = 0;
            queueWaitingForDialog = false;
            stopListening();
            speakingNow = false;
            abandonTtsAudioFocus();
            if (ttsFallbackRunnable != null) main.removeCallbacks(ttsFallbackRunnable);
            if (tts != null && ttsReady) {
                try { tts.stop(); } catch (Exception ignored) { }
            }
            setState(0);
            if (subText != null) subText.setText("Efendim, emrinizdeyim.\nMikrofona dokunun ya da yazın.");
        });
        controls.addView(stopCard, new LinearLayout.LayoutParams(0, dp(62), 1f));

        root.addView(controls, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) root.requestApplyInsets();
    }

    private void showTextCommandDialog() {
        final EditText input = new EditText(this);
        input.setHint("Komutunuzu yazın efendim...");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setTextColor(C_TEXT);
        input.setHintTextColor(C_MUTED);
        input.setPadding(dp(16), dp(12), dp(16), dp(12));

        new AlertDialog.Builder(this)
                .setTitle("JARVIS Komut Girişi")
                .setView(input)
                .setPositiveButton("GÖNDER", (d, w) -> {
                    String cmd = input.getText() == null ? "" : input.getText().toString().trim();
                    if (!cmd.isEmpty()) {
                        submit(cmd);
                    }
                })
                .setNegativeButton("İPTAL", null)
                .show();
    }

    private View createDashboardCard(String icon, String title, String subtitle, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(6), dp(3), dp(5), dp(3));
        card.setBackground(hudFrameBg(withAlpha(C_CARD, 0x72), C_RED, 11));
        card.setElevation(dp(2));
        card.setOnClickListener(v -> {
            if (action != null) action.run();
        });

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView symbol = new TextView(this);
        symbol.setText(icon);
        symbol.setTextColor(C_RED_SOFT);
        symbol.setTextSize(14);
        symbol.setGravity(Gravity.CENTER);
        top.addView(symbol, new LinearLayout.LayoutParams(dp(19), dp(19)));
        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextColor(C_TEXT);
        heading.setTextSize(9);
        heading.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        heading.setPadding(dp(4), 0, 0, 0);
        top.addView(heading);
        card.addView(top);

        TextView detail = new TextView(this);
        detail.setText(subtitle);
        detail.setTextColor(C_MUTED);
        detail.setTextSize(8);
        detail.setMaxLines(1);
        detail.setPadding(dp(2), dp(3), 0, 0);
        card.addView(detail);
        return card;
    }

    private void openDashboardApp(String app) {
        try {
            Intent intent;
            if ("calendar".equals(app)) {
                intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_APP_CALENDAR);
            } else {
                intent = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q="));
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "İlgili uygulama bulunamadı.", Toast.LENGTH_SHORT).show();
        }
    }

    private LinearLayout createHudActionCard(String icon, String label) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackground(hudFrameBg(withAlpha(C_RED, 0x18), C_RED, 12));
        card.setPadding(dp(8), dp(8), dp(8), dp(8));

        TextView iconView = new TextView(this);
        iconView.setText(icon);
        iconView.setTextColor(C_RED_SOFT);
        iconView.setTextSize(19);
        iconView.setGravity(Gravity.CENTER);
        card.addView(iconView);

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextColor(C_TEXT);
        labelView.setTextSize(10);
        labelView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        labelView.setLetterSpacing(0.08f);
        labelView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        card.addView(labelView, lp);

        return card;
    }

    private GradientDrawable hudFrameBg(int fill, int stroke, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        d.setStroke(dp(1.5f), stroke);
        return d;
    }

    private View spacer() {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f));
        return v;
    }

    private GradientDrawable roundBg(int fill, int stroke, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private Button smallButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(11);
        b.setTextColor(C_RED_SOFT);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setBackgroundTintList(ColorStateList.valueOf(C_CARD));
        b.setMinWidth(dp(72));
        b.setMinHeight(dp(44));
        return b;
    }

    // Kullanıcı ve JARVIS mesajlarını sohbet baloncuğu olarak ekler.
    private void addBubble(String text, boolean user) {
        if (text == null || text.trim().isEmpty()) return;
        if (!user && subText != null) subText.setText(text.trim());
        if (chatMessages == null) return;
        TextView bubble = new TextView(this);
        bubble.setText(text.trim());
        bubble.setTextColor(C_TEXT);
        bubble.setTextSize(14);
        bubble.setLineSpacing(dp(2), 1.0f);
        bubble.setPadding(dp(12), dp(9), dp(12), dp(9));
        bubble.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.78f));
        bubble.setBackground(roundBg(withAlpha(user ? C_RED : C_RED_SOFT, user ? 0x55 : 0x44),
                user ? C_RED : C_RED_SOFT, 14));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(user ? Gravity.RIGHT : Gravity.LEFT);
        LinearLayout.LayoutParams bubbleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bubbleParams.topMargin = dp(3);
        bubbleParams.bottomMargin = dp(3);
        row.addView(bubble, bubbleParams);
        chatMessages.addView(row);
        scrollToBottom();
    }

    private void sendChatMessage() {
        if (chatInput == null) return;
        String message = chatInput.getText() == null ? "" : chatInput.getText().toString().trim();
        if (message.isEmpty()) return;
        chatInput.setText("");
        submit(message);
    }

    private void scrollToBottom() {
        if (chatScroll != null) chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private String getCharacterName() {
        String theme = prefs == null ? "red" : prefs.getString("theme", "red");
        switch (theme) {
            case "blue": return "JARVIS";
            case "red": return "ULTRON";
            case "purple": return "ORACLE";
            case "green": return "GAIA";
            case "cyan": return "SONIC";
            case "orange": return "FORGE";
            case "gold": return "AEGIS";
            case "pink": return "ECHO";
            case "white": return "SENTINEL";
            case "black": return "WRAITH";
            default: return "ULTRON";
        }
    }

    // Ekrandaki büyük harfli isimleri konuşmada normal yazımla kullan.
    private String getCharacterSpeechName() {
        String theme = prefs == null ? "red" : prefs.getString("theme", "red");
        switch (theme) {
            case "blue": return "Jarvis";
            case "red": return "Ultron";
            case "purple": return "Oracle";
            case "green": return "Gaia";
            case "cyan": return "Sonic";
            case "orange": return "Forge";
            case "gold": return "Aegis";
            case "pink": return "Echo";
            case "white": return "Sentinel";
            case "black": return "Wraith";
            default: return "Ultron";
        }
    }

    private String getCharacterGreeting() {
        return "Merhaba efendim, ben " + getCharacterSpeechName()
                + ". Emrinizdeyim.";
    }

    private void applyThemePalette(String theme) {
        if ("blue".equals(theme)) {
            C_BG = 0xFF030812; C_CARD = 0xFF071629; C_TEXT = 0xFFE8F3FF;
            C_RED = 0xFF238BFF; C_RED_SOFT = 0xFF70B7FF;
        } else if ("purple".equals(theme)) {
            C_BG = 0xFF090510; C_CARD = 0xFF170D25; C_TEXT = 0xFFF3E9FF;
            C_RED = 0xFF9B59FF; C_RED_SOFT = 0xFFC39AFF;
        } else if ("green".equals(theme)) {
            C_BG = 0xFF031009; C_CARD = 0xFF071B11; C_TEXT = 0xFFE7FFF1;
            C_RED = 0xFF20C878; C_RED_SOFT = 0xFF79E8B0;
        } else if ("cyan".equals(theme)) {
            C_BG = 0xFF031013; C_CARD = 0xFF071B20; C_TEXT = 0xFFE5FCFF;
            C_RED = 0xFF00BFCB; C_RED_SOFT = 0xFF78EAF0;
        } else if ("orange".equals(theme)) {
            C_BG = 0xFF140A03; C_CARD = 0xFF241306; C_TEXT = 0xFFFFF0E2;
            C_RED = 0xFFFF781F; C_RED_SOFT = 0xFFFFB36B;
        } else if ("gold".equals(theme)) {
            C_BG = 0xFF120F03; C_CARD = 0xFF211B07; C_TEXT = 0xFFFFF7D9;
            C_RED = 0xFFE3B52E; C_RED_SOFT = 0xFFFFDA70;
        } else if ("pink".equals(theme)) {
            C_BG = 0xFF14050D; C_CARD = 0xFF250A18; C_TEXT = 0xFFFFEAF3;
            C_RED = 0xFFFF4F9A; C_RED_SOFT = 0xFFFF91C2;
        } else if ("white".equals(theme)) {
            C_BG = 0xFF0B0D10; C_CARD = 0xFF191D22; C_TEXT = 0xFFF1F4F8;
            C_RED = 0xFFB9C7D8; C_RED_SOFT = 0xFFE2EAF3;
        } else if ("black".equals(theme)) {
            C_BG = 0xFF020306; C_CARD = 0xFF090D14; C_TEXT = 0xFFE6F0FF;
            C_RED = 0xFF687D9E; C_RED_SOFT = 0xFFB8C9E8;
        } else {
            C_BG = 0xFF070305; C_CARD = 0xFF16070A; C_TEXT = 0xFFFFE9EC;
            C_RED = 0xFFFF2B3D; C_RED_SOFT = 0xFFFF5F6D;
        }
        C_MUTED = withAlpha(C_RED_SOFT, 0xCC);
    }

    // JARVIS ve ULTRON için ayrı Türkçe TTS profilleri.
    // Filmdeki oyuncu seslerinin birebir kopyası değildir; cihazdaki mevcut
    // Türkçe sesleri kullanır ve karaktere göre perde/hız ayarı uygular.
    private static void applyCharacterVoiceProfile(TextToSpeech engine, String theme,
                                                    SharedPreferences settings) {
        if (engine == null) return;
        try {
            String key = theme == null ? "red" : theme.toLowerCase(Locale.US);
            boolean female = "purple".equals(key) || "pink".equals(key)
                    || "cyan".equals(key);
            List<Voice> voices = new ArrayList<>();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                Set<Voice> available = engine.getVoices();
                if (available != null) {
                    for (Voice voice : available) {
                        if (voice != null && voice.getLocale() != null
                                && "tr".equalsIgnoreCase(voice.getLocale().getLanguage())) {
                            voices.add(voice);
                        }
                    }
                }
            }

            java.util.Collections.sort(voices, (a, b) -> {
                if (a.isNetworkConnectionRequired() != b.isNetworkConnectionRequired()) {
                    return a.isNetworkConnectionRequired() ? 1 : -1;
                }
                int quality = Integer.compare(b.getQuality(), a.getQuality());
                if (quality != 0) return quality;
                int latency = Integer.compare(a.getLatency(), b.getLatency());
                if (latency != 0) return latency;
                return a.getName().compareToIgnoreCase(b.getName());
            });

            String savedName = settings == null ? ""
                    : settings.getString("tts_voice_" + key, "");
            Voice chosen = null;

            // Karakter için daha önce seçilmiş ses varsa önce onu dene.
            if (!savedName.isEmpty()) {
                for (Voice voice : voices) {
                    if (savedName.equals(voice.getName())
                            && isVoiceGender(voice, female)) {
                        chosen = voice;
                        break;
                    }
                }
            }

            // Önce açık cinsiyet etiketi taşıyan sesi ara.
            if (chosen == null) {
                for (Voice voice : voices) {
                    if (isVoiceGender(voice, female)) {
                        chosen = voice;
                        break;
                    }
                }
            }

            // Bazı Android TTS motorları sesin cinsiyetini etiketlemez.
            // JARVIS/ULTRON için açıkça kadın olarak işaretlenmemiş Türkçe
            // seslerden birini seç; böylece genel varsayılan kadın sesi
            // karakter sesini ezemez.
            if (chosen == null && !female) {
                for (Voice voice : voices) {
                    if (!isVoiceGender(voice, true)) {
                        chosen = voice;
                        break;
                    }
                }
            }

            if (chosen != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                int voiceResult = engine.setVoice(chosen);
                Log.i(TAG, "Karakter " + key + " TTS sesi: " + chosen.getName()
                        + " (sonuç=" + voiceResult + ")");
            } else {
                Log.w(TAG, "Karakter " + key + " için uygun Türkçe ses bulunamadı; motorun varsayılan sesi kullanılacak.");
            }

            float pitch = 1.0f;
            float rate = 1.0f;
            if ("red".equals(key)) {             // ULTRON: belirgin pes ve ağır
                pitch = 0.68f; rate = 0.88f;
            } else if ("blue".equals(key)) {     // JARVIS: olgun, tok ve kontrollü
                pitch = 0.86f; rate = 0.95f;
            } else if ("green".equals(key)) { pitch = 0.98f; rate = 0.98f; }
            else if ("purple".equals(key)) { pitch = 1.12f; rate = 0.98f; }
            else if ("cyan".equals(key)) { pitch = 1.10f; rate = 1.02f; }
            else if ("pink".equals(key)) { pitch = 1.14f; rate = 1.00f; }
            else if ("orange".equals(key)) { pitch = 0.98f; rate = 1.02f; }
            else if ("gold".equals(key)) { pitch = 0.90f; rate = 0.96f; }
            else if ("white".equals(key)) { pitch = 1.04f; rate = 0.98f; }
            else if ("black".equals(key)) { pitch = 0.80f; rate = 0.90f; }

            engine.setPitch(pitch);
            engine.setSpeechRate(rate);
        } catch (Exception e) {
            Log.w(TAG, "Karakter ses profili uygulanamadı", e);
            try {
                engine.setPitch(1.0f);
                engine.setSpeechRate(1.0f);
            } catch (Exception ignored) { }
        }
    }

    private static boolean isVoiceGender(Voice voice, boolean female) {
        if (voice == null || voice.getName() == null) return false;
        String[] tokens = voice.getName().toLowerCase(Locale.ROOT)
                .split("[^a-z0-9ğüşöçı]+");
        boolean femaleTag = false;
        boolean maleTag = false;
        for (String token : tokens) {
            if ("female".equals(token) || "feminine".equals(token)
                    || "woman".equals(token) || "girl".equals(token)
                    || "kadın".equals(token) || "kadin".equals(token)) {
                femaleTag = true;
            }
            if ("male".equals(token) || "masculine".equals(token)
                    || "man".equals(token) || "boy".equals(token)
                    || "erkek".equals(token)) {
                maleTag = true;
            }
        }
        // "female" kelimesinin içinde "male" geçtiği için yanlış erkek
        // eşleşmesini önle: önce kadın etiketi kontrol edilir.
        if (female) return femaleTag;
        return maleTag && !femaleTag;
    }

    private void applyThemeVoiceProfile() {
        if (!ttsReady || tts == null) return;
        String theme = prefs == null ? "red" : prefs.getString("theme", "red");
        applyCharacterVoiceProfile(tts, theme, prefs);
    }

    // TTS'ye Markdown, bağlantı ve emoji artıkları göndermeyerek daha temiz
    // Türkçe cümleler okut.
    private String prepareSpeechText(String source) {
        if (source == null) return "";
        String clean = source.replaceAll("(?s)```.*?```", " ")
                .replaceAll("https?://\\S+", " bağlantı ")
                .replaceAll("\\[(.*?)\\]\\((.*?)\\)", "$1")
                .replaceAll("(?m)^\\s{0,3}#{1,6}\\s*", "")
                .replaceAll("[*_~`]", "")
                // TTS büyük harfli kısaltmaları ve apostroflu harf dizilerini
                // tek tek okuyabiliyor; karakter adlarını normal yazıma çevir.
                .replaceAll("(?i)\\bU['’]*\\s*L['’]*\\s*T['’]*\\s*R['’]*\\s*O['’]*\\s*N\\b", "Ultron")
                .replaceAll("(?i)\\bJ['’]*\\s*A['’]*\\s*R['’]*\\s*V['’]*\\s*I['’]*\\s*S\\b", "Jarvis")
                .replaceAll("(?i)\\bORACLE\\b", "Oracle")
                .replaceAll("(?i)\\bGAIA\\b", "Gaia")
                .replaceAll("(?i)\\bSONIC\\b", "Sonic")
                .replaceAll("(?i)\\bFORGE\\b", "Forge")
                .replaceAll("(?i)\\bAEGIS\\b", "Aegis")
                .replaceAll("(?i)\\bECHO\\b", "Echo")
                .replaceAll("(?i)\\bSENTINEL\\b", "Sentinel")
                .replaceAll("(?i)\\bWRAITH\\b", "Wraith")
                .replaceAll("[\\p{So}\\p{Sk}]", " ")
                .replaceAll("\\s+", " ")
                .replaceAll("([.!?]){2,}", "$1")
                .trim();
        return clean;
    }

    private void showThemePicker() {
        String[] labels = {
                "Kırmızı — Savaş ve savunma",
                "Mavi — Analiz ve hassasiyet",
                "Mor — Zekâ ve yaratıcılık",
                "Yeşil — Doğa ve yaşam taraması",
                "Turkuaz — Hız ve iletişim",
                "Turuncu — Enerji ve mühendislik",
                "Altın — Komuta ve liderlik",
                "Pembe — Empati ve sosyal zekâ",
                "Gümüş — Güvenlik ve koruma",
                "Siyah — Gölge ve gizlilik"
        };
        String[] keys = {"red", "blue", "purple", "green", "cyan",
                "orange", "gold", "pink", "white", "black"};
        new AlertDialog.Builder(this).setTitle("Arayüz rengini seçin")
                .setSingleChoiceItems(labels, java.util.Arrays.asList(keys).indexOf(
                        prefs.getString("theme", "red")), (dialog, which) -> {
                    prefs.edit().putString("theme", keys[which]).apply();
                    dialog.dismiss();
                    recreate();
                }).setNegativeButton("İPTAL", null).show();
    }

    private void showVoicePicker() {
        if (tts == null || !ttsReady || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) {
            Toast.makeText(this, "Ses seçenekleri henüz hazır değil.", Toast.LENGTH_SHORT).show();
            return;
        }
        String theme = prefs.getString("theme", "red");
        String voiceKey = "tts_voice_" + theme;
        List<Voice> available = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        try {
            for (Voice voice : tts.getVoices()) {
                if (voice.getLocale() != null && "tr".equals(voice.getLocale().getLanguage())) {
                    available.add(voice);
                    String label = voice.getName();
                    if (voice.isNetworkConnectionRequired()) label += " · çevrimiçi";
                    else label += " · çevrimdışı";
                    labels.add(label);
                }
            }
        } catch (Exception ignored) { }
        if (available.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Türkçe ses bulunamadı")
                    .setMessage("Telefonun Metin Okuma ayarlarından Türkçe ses verisini yükleyin. Ardından JARVIS'i yeniden açın.")
                    .setPositiveButton("SES AYARLARI", (d, w) -> openTextToSpeechSettings())
                    .setNegativeButton("KAPAT", null).show();
            return;
        }
        String selected = prefs.getString(voiceKey, "");
        int checked = -1;
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getName().equals(selected)) checked = i;
        }
        String character = getCharacterName();
        boolean maleCharacter = "blue".equals(theme) || "red".equals(theme);
        new AlertDialog.Builder(this).setTitle(character + " · TÜRKÇE SES")
                .setMessage(maleCharacter
                        ? "JARVIS ve ULTRON için erkek Türkçe ses seçin. Listede cinsiyet etiketi yoksa sesi dinleyerek doğrulayın. Seçim yalnızca bu karaktere kaydedilir."
                        : "Bu seçim yalnızca mevcut karakterin rengine kaydedilir.")
                .setSingleChoiceItems(labels.toArray(new String[0]), checked, (dialog, which) -> {
                    Voice chosen = available.get(which);
                    prefs.edit().putString(voiceKey, chosen.getName()).apply();
                    try { tts.setVoice(chosen); } catch (Exception ignored) { }
                    dialog.dismiss();
                    Toast.makeText(this, character + " sesi kaydedildi.", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("SES AYARLARI", (d, w) -> openTextToSpeechSettings())
                .setNegativeButton("KAPAT", null).show();
    }

    private void openTextToSpeechSettings() {
        try {
            startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA));
        } catch (Exception e) {
            Toast.makeText(this, "Metin Okuma ayarları açılamadı.", Toast.LENGTH_SHORT).show();
        }
    }

    private void addImage(Bitmap bmp) {
        if (destroyed || bmp == null || bmp.isRecycled()) return;
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(8), dp(4), dp(8), dp(4));

        ImageView preview = new ImageView(this);
        preview.setImageBitmap(bmp);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        panel.addView(preview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));

        EditText question = new EditText(this);
        question.setHint("Bu görüntü hakkında ne öğrenmek istersiniz?");
        question.setTextColor(C_TEXT);
        question.setHintTextColor(C_MUTED);
        question.setSingleLine(false);
        question.setMinLines(2);
        panel.addView(question);

        new AlertDialog.Builder(this)
                .setTitle("JARVIS GÖRSEL ANALİZ")
                .setMessage("Görüntü, açıklama için Gemini yapay zekâsına gönderilir.")
                .setView(panel)
                .setPositiveButton("ANALİZ ET", (dialog, which) -> {
                    String prompt = question.getText() == null ? "" : question.getText().toString().trim();
                    if (prompt.isEmpty()) prompt = "Bu görüntüde neler görüyorsun? Nesneleri, ortamı ve önemli ayrıntıları Türkçe açıkla.";
                    analyzeImage(bmp, prompt);
                })
                .setNegativeButton("KAPAT", null)
                .show();
    }

    private void analyzeImage(Bitmap source, String question) {
        if (source == null || source.isRecycled()) {
            say("Analiz edilecek görüntü bulunamadı efendim.");
            return;
        }
        final String apiKey = BuildConfig.GEMINI_KEY;
        if (apiKey == null || apiKey.trim().isEmpty()) {
            say("Görsel analiz için Gemini API anahtarı tanımlı değil efendim.");
            return;
        }

        final Bitmap image;
        try {
            int maxSide = 1024;
            float scale = Math.min(1f, maxSide / (float) Math.max(source.getWidth(), source.getHeight()));
            if (scale < 1f) {
                image = Bitmap.createScaledBitmap(source,
                        Math.max(1, Math.round(source.getWidth() * scale)),
                        Math.max(1, Math.round(source.getHeight() * scale)), true);
            } else {
                image = source;
            }
        } catch (Exception e) {
            say("Görüntü hazırlanamadı efendim.");
            return;
        }

        AlertDialog progress = new AlertDialog.Builder(this)
                .setTitle("GÖRSEL ANALİZ")
                .setMessage("JARVIS görüntüyü inceliyor efendim…")
                .setCancelable(false)
                .create();
        progress.show();

        new Thread(() -> {
            HttpURLConnection connection = null;
            String answer = null;
            String error = null;
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                if (!image.compress(Bitmap.CompressFormat.JPEG, 68, bytes)) {
                    throw new IllegalStateException("Görüntü JPEG biçimine dönüştürülemedi.");
                }
                String encoded = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);

                JSONObject imagePart = new JSONObject()
                        .put("inline_data", new JSONObject()
                                .put("mime_type", "image/jpeg")
                                .put("data", encoded));
                JSONArray parts = new JSONArray()
                        .put(new JSONObject().put("text",
                                "Sen JARVIS adlı Türkçe görsel analiz asistanısın. "
                                + "Fotoğrafta görünenleri kısa ve net açıkla; emin olmadığın ayrıntıları kesinmiş gibi söyleme. "
                                + "Kişilerin kimliğini tahmin etme. Kullanıcının sorusu: " + question))
                        .put(imagePart);
                JSONObject body = new JSONObject().put("contents",
                        new JSONArray().put(new JSONObject()
                                .put("role", "user").put("parts", parts)))
                        .put("generationConfig", new JSONObject()
                                .put("maxOutputTokens", 256));

                connection = (HttpURLConnection) new URL(GEMINI_URL).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(45000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                connection.setRequestProperty("x-goog-api-key", apiKey);
                byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
                connection.setFixedLengthStreamingMode(payload.length);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(payload);
                    output.flush();
                }

                int code = connection.getResponseCode();
                InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
                String response = readAll(stream);
                if (code != 200) {
                    error = "Görsel analiz servisi hata verdi (HTTP " + code + ").";
                    Log.w(TAG, "image analysis " + code + ": " + response);
                } else if (response != null) {
                    JSONObject json = new JSONObject(response);
                    JSONArray candidates = json.optJSONArray("candidates");
                    if (candidates != null && candidates.length() > 0) {
                        JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
                        JSONArray responseParts = content == null ? null : content.optJSONArray("parts");
                        StringBuilder text = new StringBuilder();
                        if (responseParts != null) {
                            for (int i = 0; i < responseParts.length(); i++) {
                                String partText = responseParts.getJSONObject(i).optString("text", "");
                                if (!partText.isEmpty()) text.append(partText);
                            }
                        }
                        answer = text.toString().trim();
                    }
                    if (answer == null || answer.isEmpty()) {
                        error = "Yapay zekâ bu görüntü için açıklama oluşturamadı efendim.";
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "image analysis failed", e);
                error = "Görsel analiz sırasında bağlantı veya veri hatası oluştu efendim.";
            } finally {
                if (connection != null) {
                    try { connection.disconnect(); } catch (Exception ignored) { }
                }
                if (image != source && !image.isRecycled()) image.recycle();
            }

            final String result = answer;
            final String failure = error;
            main.post(() -> {
                if (destroyed) return;
                try { progress.dismiss(); } catch (Exception ignored) { }
                if (failure != null) {
                    say(failure);
                    new AlertDialog.Builder(this).setTitle("ANALİZ TAMAMLANAMADI")
                            .setMessage(failure)
                            .setPositiveButton("KAPAT", null).show();
                    return;
                }
                addBubble(result, false);
                say(result);
                new AlertDialog.Builder(this).setTitle("JARVIS GÖRSEL ANALİZİ")
                        .setMessage(result)
                        .setPositiveButton("KAPAT", null).show();
            });
        }).start();
    }

    private void setState(int s) {
        if (reactor != null) {
            reactor.setState(s);
        }
        if (micButton != null) {
            if (s == 1) {
                micButton.setBackground(roundBg(withAlpha(C_RED, 0xAA), 0xFFFFFFFF, 42));
            } else {
                micButton.setBackground(roundBg(withAlpha(C_RED_SOFT, 0x44), C_RED_SOFT, 42));
            }
        }
    }

    /* ============================ proaktif mod ============================ */

    private void startProactive() {
        Intent i = new Intent(this, JarvisService.class);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(i);
            } else {
                startService(i);
            }
        } catch (Exception e) {
            Log.w(TAG, "proactive start error", e);
        }
    }

    private void stopProactive() {
        try {
            stopService(new Intent(this, JarvisService.class));
        } catch (Exception e) {
            Log.w(TAG, "proactive stop error", e);
        }
    }

    private void syncJarvisService() {
        if (proactiveOn || wakeOn) {
            startProactive();
        } else {
            stopProactive();
        }
    }

    private void setProactive(boolean on) {
        proactiveOn = on;
        prefs.edit().putBoolean("proactive", on).apply();
        if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_CALENDAR,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_CAL);
        }
        syncJarvisService();
    }

    /* ============================ ses odagi & TTS ============================ */

    private void requestTtsAudioFocus() {
        if (audioManager == null) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (audioFocusRequest == null) {
                    AudioAttributes attrs = new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build();
                    audioFocusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                            .setAudioAttributes(attrs)
                            .build();
                }
                audioManager.requestAudioFocus(audioFocusRequest);
            } else {
                @SuppressWarnings("deprecation")
                int ignored = audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK);
            }
        } catch (Exception ignored) {
        }
    }

    private void abandonTtsAudioFocus() {
        if (audioManager == null) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
                audioManager.abandonAudioFocusRequest(audioFocusRequest);
            } else {
                @SuppressWarnings("deprecation")
                int ignored = audioManager.abandonAudioFocus(null);
            }
        } catch (Exception ignored) {
        }
    }

    private void initTts() {
        tts = new TextToSpeech(this, status -> {
            if (destroyed || tts == null) return;
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(new Locale("tr", "TR"));
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    r = tts.setLanguage(Locale.getDefault());
                }
                tts.setSpeechRate(1.05f);
                tts.setPitch(1.0f);
                // Karaktere özel ses seçimi applyThemeVoiceProfile() içinde yapılır.
                // Genel kayıtlı sesin karakter sesini ezmesine izin verme.
                ttsReady = !(r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED);
                applyThemeVoiceProfile();
                main.postDelayed(() -> {
                    if (!destroyed && ttsReady) say(getCharacterGreeting());
                }, 450L);

                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {
                        runOnUiThread(() -> {
                            if (!destroyed) {
                                speakingNow = true;
                                setState(3);
                            }
                        });
                    }

                    @Override
                    public void onDone(String utteranceId) {
                        runOnUiThread(() -> {
                            if (destroyed) return;
                            speakingNow = false;
                            abandonTtsAudioFocus();
                            if (ttsFallbackRunnable != null) {
                                main.removeCallbacks(ttsFallbackRunnable);
                            }
                            onSpeechFinished();
                        });
                    }

                    @Override
                    public void onError(String utteranceId) {
                        runOnUiThread(() -> {
                            if (destroyed) return;
                            speakingNow = false;
                            abandonTtsAudioFocus();
                            if (ttsFallbackRunnable != null) {
                                main.removeCallbacks(ttsFallbackRunnable);
                            }
                            onSpeechFinished();
                        });
                    }
                });
            }
        });
    }

    private void onSpeechFinished() {
        if (destroyed) return;
        setState(0);
    }

    private void speak(String text) {
        if (destroyed || text == null) return;
        if (subText != null) subText.setText(text);
        releaseRecognizer();
        listening = false;

        if (ttsFallbackRunnable != null) {
            main.removeCallbacks(ttsFallbackRunnable);
            ttsFallbackRunnable = null;
        }

        final int generation = speechGeneration.incrementAndGet();
        releaseCloudTtsPlayer();

        if (!voiceOn) {
            speakingNow = false;
            abandonTtsAudioFocus();
            onSpeechFinished();
            return;
        }

        String proxyUrl = BuildConfig.AZURE_TTS_PROXY_URL == null
                ? "" : BuildConfig.AZURE_TTS_PROXY_URL.trim();
        String spokenText = prepareSpeechText(text);
        if (spokenText.isEmpty()) {
            speakingNow = false;
            abandonTtsAudioFocus();
            onSpeechFinished();
            return;
        }

        if (!proxyUrl.isEmpty()) {
            requestTtsAudioFocus();
            speakingNow = true;
            setState(3);
            requestCloudTts(spokenText, proxyUrl, generation);
            return;
        }
        speakLocally(spokenText, generation);
    }

    private void speakLocally(String spokenText, int generation) {
        if (destroyed || generation != speechGeneration.get()) return;
        if (!ttsReady || tts == null) {
            speakingNow = false;
            abandonTtsAudioFocus();
            onSpeechFinished();
            return;
        }
        applyThemeVoiceProfile();
        requestTtsAudioFocus();
        speakingNow = true;
        setState(3);

        Bundle params = new Bundle();
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "jarvis_utt");
        int res = TextToSpeech.ERROR;
        try {
            res = tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, params,
                    "jarvis_" + System.currentTimeMillis());
        } catch (Exception e) {
            Log.w(TAG, "local tts speak error", e);
        }
        if (res == TextToSpeech.ERROR) {
            speakingNow = false;
            abandonTtsAudioFocus();
            onSpeechFinished();
            return;
        }
        long estMs = Math.max(2500L, Math.min(18000L, 1400L + spokenText.length() * 85L));
        ttsFallbackRunnable = () -> {
            if (!destroyed && generation == speechGeneration.get() && speakingNow) {
                speakingNow = false;
                abandonTtsAudioFocus();
                onSpeechFinished();
            }
        };
        main.postDelayed(ttsFallbackRunnable, estMs);
    }

    private void requestCloudTts(String text, String proxyUrl, int generation) {
        new Thread(() -> {
            File audioFile = null;
            HttpURLConnection connection = null;
            try {
                JSONObject payload = new JSONObject();
                payload.put("text", text);
                String theme = prefs == null ? "red" : prefs.getString("theme", "red");
                payload.put("character", "blue".equals(theme) ? "jarvis" : "ultron");

                connection = (HttpURLConnection) new URL(proxyUrl).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(45000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Accept", "audio/mpeg");
                byte[] requestBytes = payload.toString().getBytes(StandardCharsets.UTF_8);
                connection.setFixedLengthStreamingMode(requestBytes.length);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(requestBytes);
                    out.flush();
                }

                int status = connection.getResponseCode();
                if (status != HttpURLConnection.HTTP_OK) {
                    InputStream errorStream = connection.getErrorStream();
                    String errorText = "";
                    if (errorStream != null) {
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(errorStream, StandardCharsets.UTF_8))) {
                            String line;
                            StringBuilder error = new StringBuilder();
                            while ((line = reader.readLine()) != null) error.append(line);
                            errorText = error.toString();
                        }
                    }
                    throw new IllegalStateException("Cloud TTS HTTP " + status + ": " + errorText);
                }

                audioFile = File.createTempFile("jarvis_voice_", ".mp3", getCacheDir());
                try (InputStream in = connection.getInputStream();
                     FileOutputStream out = new FileOutputStream(audioFile)) {
                    byte[] buffer = new byte[8192];
                    int count;
                    long total = 0L;
                    while ((count = in.read(buffer)) != -1) {
                        total += count;
                        if (total > 12L * 1024L * 1024L) {
                            throw new IllegalStateException("TTS audio response is too large");
                        }
                        out.write(buffer, 0, count);
                    }
                    out.flush();
                }
                final File readyFile = audioFile;
                main.post(() -> playCloudTtsFile(readyFile, text, generation));
            } catch (Exception e) {
                Log.w(TAG, "Cloud TTS failed; using device voice", e);
                if (audioFile != null && audioFile.exists()) audioFile.delete();
                main.post(() -> {
                    if (!destroyed && generation == speechGeneration.get()) {
                        speakLocally(text, generation);
                    }
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }, "jarvis-cloud-tts").start();
    }

    private void playCloudTtsFile(File file, String spokenText, int generation) {
        if (destroyed || generation != speechGeneration.get()) {
            if (file != null) file.delete();
            return;
        }
        releaseCloudTtsPlayer();
        try {
            cloudTtsFile = file;
            cloudTtsPlayer = new MediaPlayer();
            cloudTtsPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            cloudTtsPlayer.setDataSource(file.getAbsolutePath());
            cloudTtsPlayer.setOnPreparedListener(player -> {
                if (destroyed || generation != speechGeneration.get()) {
                    releaseCloudTtsPlayer();
                    return;
                }
                try {
                    player.start();
                } catch (Exception e) {
                    Log.w(TAG, "Cloud TTS playback start failed", e);
                    releaseCloudTtsPlayer();
                    speakLocally(spokenText, generation);
                }
            });
            cloudTtsPlayer.setOnCompletionListener(player -> {
                releaseCloudTtsPlayer();
                if (!destroyed && generation == speechGeneration.get()) {
                    speakingNow = false;
                    abandonTtsAudioFocus();
                    onSpeechFinished();
                }
            });
            cloudTtsPlayer.setOnErrorListener((player, what, extra) -> {
                releaseCloudTtsPlayer();
                if (!destroyed && generation == speechGeneration.get()) {
                    speakLocally(spokenText, generation);
                }
                return true;
            });
            cloudTtsPlayer.prepareAsync();
        } catch (Exception e) {
            Log.w(TAG, "Cloud TTS player setup failed", e);
            releaseCloudTtsPlayer();
            if (!destroyed && generation == speechGeneration.get()) {
                speakLocally(spokenText, generation);
            }
        }
    }

    private void releaseCloudTtsPlayer() {
        if (cloudTtsPlayer != null) {
            try { cloudTtsPlayer.setOnCompletionListener(null); } catch (Exception ignored) { }
            try { cloudTtsPlayer.setOnErrorListener(null); } catch (Exception ignored) { }
            try { cloudTtsPlayer.stop(); } catch (Exception ignored) { }
            try { cloudTtsPlayer.reset(); } catch (Exception ignored) { }
            try { cloudTtsPlayer.release(); } catch (Exception ignored) { }
            cloudTtsPlayer = null;
        }
        if (cloudTtsFile != null) {
            try { cloudTtsFile.delete(); } catch (Exception ignored) { }
            cloudTtsFile = null;
        }
    }

    private void say(String text) {
        addBubble(text, false);
        speak(text);
    }

    /* ============================ konusma tanima ============================ */

    private Intent buildRecognizerIntent() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 700L);
        return intent;
    }

    private void initRecognizer() {
        releaseRecognizer();
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            if (subText != null) {
                subText.setText("Ses tanıma servisi kullanılamıyor.");
            }
            return;
        }
        try {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(this);
            recIntent = buildRecognizerIntent();
        } catch (Exception e) {
            Log.w(TAG, "initRecognizer error", e);
            recognizer = null;
            recIntent = null;
        }
    }

    private void releaseRecognizer() {
        if (recognizer != null) {
            try {
                recognizer.cancel();
                recognizer.destroy();
            } catch (Exception ignored) {
            }
            recognizer = null;
        }    }

    private void startListening() {
        if (destroyed || speakingNow) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                pendingAction = this::startListening;
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
                return;
            }
        }

        initRecognizer();
        if (recognizer == null || recIntent == null) {
            say("Sesli komut sistemi hazır değil efendim.");
            return;
        }

        try {
            listening = true;
            setState(1);
            if (subText != null) {
                subText.setText("Dinliyorum efendim…");
            }
            recognizer.startListening(recIntent);
        } catch (Exception e) {
            Log.w(TAG, "startListening error", e);
            listening = false;
            setState(0);
            if (subText != null) subText.setText("Mikrofon başlatılamadı.");
        }
    }

    private void stopListening() {
        listening = false;
        awaitingCommand = false;
        releaseRecognizer();
        if (!speakingNow) {
            setState(0);
            if (subText != null) subText.setText("Efendim, emrinizdeyim.\nMikrofona dokunun ya da yazın.");
        }
    }

    private String mapSpeechError(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO:
                return "Ses kaydı hatası oluştu efendim.";
            case SpeechRecognizer.ERROR_CLIENT:
                return "Mikrofon istemcisi sıfırlandı efendim.";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return "Mikrofon izni gerekiyor efendim.";
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return "Konuşma tanıma için ağ bağlantısı gerekli efendim.";
            case SpeechRecognizer.ERROR_NO_MATCH:
                return "Ses net algılanamadı efendim, tekrar deneyin.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                return "Konuşma tanıma meşgul efendim.";
            case SpeechRecognizer.ERROR_SERVER:
                return "Konuşma sunucusunda hata oluştu efendim.";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return "Konuşma süresi doldu efendim.";
            default:
                return "Mikrofon durdu (kod: " + error + ") efendim.";
        }
    }

    @Override
    public void onReadyForSpeech(Bundle params) {
        listening = true;
        setState(1);
    }

    @Override
    public void onBeginningOfSpeech() {
        if (subText != null) subText.setText("Dinliyorum efendim…");
    }

    @Override
    public void onRmsChanged(float rmsdB) {
    }

    @Override
    public void onBufferReceived(byte[] buffer) {
    }

    @Override
    public void onEndOfSpeech() {
        listening = false;
        setState(2);
        if (subText != null) subText.setText("Algılanan ses işleniyor…");
    }

    @Override
    public void onError(int error) {
        listening = false;
        releaseRecognizer();
        if (destroyed) return;

        Log.w(TAG, "SpeechRecognizer onError: " + error);

        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
            setState(0);
            say("Mikrofon izni gerekiyor efendim.");
            return;
        }

        if (!speakingNow) {
            setState(0);
            if (subText != null) {
                subText.setText(mapSpeechError(error));
            }
        }

        // Dinleme hatasında otomatik yeniden başlatma yapılmaz.
    }

    private String pickBestResult(ArrayList<String> list) {
        if (list == null || list.isEmpty()) return "";
        for (String candidate : list) {
            if (candidate != null && !candidate.trim().isEmpty()) {
                return candidate.trim();
            }
        }
        return "";
    }

    @Override
    public void onResults(Bundle results) {
        listening = false;
        releaseRecognizer();
        if (destroyed) return;

        ArrayList<String> list = results != null
                ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                : null;
        String text = pickBestResult(list);
        Log.d(TAG, "onResults: \"" + text + "\"");

        if (!text.isEmpty()) {
            onHeard(text);
        } else {
            if (!speakingNow) {
                setState(0);
                if (subText != null) subText.setText("Ses anlaşılamadı efendim.");
            }
            // Kullanıcı mikrofon düğmesine yeniden dokunabilir.
        }
    }

    @Override
    public void onPartialResults(Bundle partialResults) {
    }

    @Override
    public void onEvent(int eventType, Bundle params) {
    }

    private void onHeard(String text) {
        awaitingCommand = false;
        submit(text);
    }

    /* ============================ giris akisi ============================ */

    private void submit(String raw) {
        final String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) return;

        listening = false;
        awaitingCommand = false;
        releaseRecognizer();

        addBubble(text, true);

        String tn = norm(text);
        if (pendingSensitive != null) {
            if (tn.matches("^(evet|onayliyorum|onay|tamam|olur|gonder|yap|devam)\\b.*")) {
                approvedSensitive = pendingSensitive;
            } else {
                pendingSensitive = null;
                approvedSensitive = null;
            }
        }

        if (handleCompoundOpenCommand(text)) {
            return;
        }

        int words = text.split("\\s+").length;
        if (words <= 6 && runCommand(text)) {
            return;
        }
        askAi(text);
    }

    private boolean handleCompoundOpenCommand(String raw) {
        String t = norm(raw);
        for (Map.Entry<String, String[]> entry : APPS.entrySet()) {
            String keyNorm = norm(entry.getKey());
            String patternStr = "^(?:servis\\s+|lutfen\\s+|bir\\s+)?\\b"
                    + Pattern.quote(keyNorm)
                    + "\\b(?:['’]?[iuüı])?\\s+(?:ac|baslat|calistir|gir)\\s+(.+)$";
            Matcher m = Pattern.compile(patternStr).matcher(t);
            if (m.find()) {
                String tail = m.group(1).trim();
                String cleanedTail = tail.replaceAll("\\s+(yaz|ara|bul|sor)$", "").trim();
                String query = cleanedTail.isEmpty() ? tail : cleanedTail;
                String[] appInfo = entry.getValue();

                if ("google".equals(keyNorm) || "chrome".equals(keyNorm)) {
                    openUrl("https://www.google.com/search?q=" + Uri.encode(query));
                    addBubble("Google'da \"" + query + "\" aranıyor, yanıt da hazırlanıyor efendim.", false);
                    askAi(query);
                    return true;
                }
                if ("youtube".equals(keyNorm)) {
                    openUrl("https://www.youtube.com/results?search_query=" + Uri.encode(query));
                    say("YouTube'da " + query + " açılıyor efendim.");
                    return true;
                }
                boolean opened = launchApp(appInfo[0], appInfo[1], appInfo[2], appInfo[3]);
                say(opened ? appInfo[0] + " açılıyor efendim." : appInfo[0] + " açılamadı efendim.");
                return true;
            }
        }
        return false;
    }

    /* ============================ komut motoru ============================ */

    private static String norm(String s) {
        String lower = s.toLowerCase(new Locale("tr", "TR"))
                .replace('\u2019', '\'')
                .replace('\u2018', '\'')
                .replaceAll("[.,!?;:]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return lower
                .replace('ı', 'i')
                .replace('ş', 's')
                .replace('ğ', 'g')
                .replace('ü', 'u')
                .replace('ö', 'o')
                .replace('ç', 'c');
    }

    private boolean has(String t, String... words) {
        for (String w : words) {
            if (t.contains(norm(w))) return true;
        }
        return false;
    }

    private boolean isQuestionIntent(String t) {
        return t.endsWith("?")
                || has(t, "nedir", "ne demek", "nasil", "neden", "nicin", "kimdir", "kac", "hangi",
                "ne zaman", "nerede", "tatil mi", "olur mu", "var mi", "ne haber", "neler oldu");
    }

    private boolean runCommand(String raw) {
        String t = norm(raw);
        Log.d(TAG, "runCommand: raw=\"" + raw + "\" norm=\"" + t + "\"");

        if (runCustomRoutine(t)) return true;

        if (has(t, "sabah bilgilendirmesi", "sabah brifingi", "gunluk brifing")) {
            showMorningBriefing();
            return true;
        }

        if (isQuestionIntent(t) && !has(t, "saat kac", "hangi gun", "bugun ayin", "neredeyim", "neredeyiz", "neler yapabilirsin")) {
            return false;
        }

        if (t.matches("^(selam|merhaba|hey|gunaydin|iyi aksamlar|iyi geceler|alo)\\b.*") || t.equals("jarvis")) {
            say(getCharacterGreeting());
            return true;
        }
        if (has(t, "sen kimsin", "adin ne", "kimsin", "kendini tanit")) {
            say("Ben J.A.R.V.I.S., efendim. Sorularınızı yanıtlayabilir, uygulamaları açabilir ve telefonunuzu yönetebilirim.");
            return true;
        }
        if (has(t, "tesekkur", "sag ol", "sagol", "eyvallah")) {
            say("Rica ederim efendim. Her zaman.");
            return true;
        }

        if (has(t, "proaktif", "nobet modu")) {
            boolean off = has(t, "kapat", "durdur", "iptal");
            setProactive(!off);
            say(off ? "Nöbet modu kapatıldı efendim." : "Nöbet modu açıldı efendim. Önemli gelişmeleri size kendiliğimden bildireceğim.");
            return true;
        }

        if (has(t, "ekrani temizle", "sohbeti temizle", "konusmayi temizle")) {
            history.clear();
            say("Ekranı temizledim efendim.");
            return true;
        }

        if (has(t, "saat kac", "saati soyle") || t.equals("saat") || t.startsWith("saat ")) {
            String s = new SimpleDateFormat("HH:mm", new Locale("tr", "TR")).format(new Date());
            say("Saat " + s + " efendim.");
            return true;
        }
        if (has(t, "tarih", "gunlerden", "hangi gun", "bugun ayin")) {
            String d = new SimpleDateFormat("d MMMM yyyy, EEEE", new Locale("tr", "TR")).format(new Date());
            say("Bugün " + d + " efendim.");
            return true;
        }

        if (has(t, "pil", "sarj", "batarya")) {
            say(batteryText());
            return true;
        }

        if (has(t, "sesi ac", "sesi yukselt", "sesi arttir")) {
            adjustVolume(true);
            return true;
        }
        if (has(t, "sesi kis", "sesi azalt", "sessize al")) {
            adjustVolume(false);
            return true;
        }

        if (has(t, "alarm kur", "alarm ac", "hatirlatici", "hatirlatma", "zamanlayici", "kronometre")) {
            openAlarmApp(t);
            return true;
        }

        if (has(t, "fotograf cek", "resim cek", "selfie", "foto cek", "kamera ac", "kamerayi ac", "kamerayi baslat") || t.equals("kamera")) {
            takePhoto();
            return true;
        }

        if (has(t, "flas", "fener", "isigi ac", "isigi kapat", "el feneri")) {
            toggleTorch();
            return true;
        }

        if (has(t, "haritada goster", "haritayi ac")) {
            findLocation(true);
            return true;
        }
        if (has(t, "konum", "neredeyim", "neredeyiz")) {
            findLocation(false);
            return true;
        }

        if (has(t, "not al", "not et", "kaydet")) {
            String note = raw.replaceAll("(?iu).*?(not\\s+al|not\\s+et)[\\s:]*", "").trim();
            if (note.isEmpty()) {
                say("Ne not alacağımı söyleyin efendim.");
                return true;
            }
            String stamp = new SimpleDateFormat("dd.MM HH:mm", new Locale("tr", "TR")).format(new Date());
            notes.add(new String[]{note, stamp});
            saveNotes();
            say("Not aldım efendim: " + note);
            return true;
        }
        if (has(t, "notlarim", "notlari oku", "notlari goster")) {
            if (notes.isEmpty()) {
                say("Henüz not almamışsınız efendim.");
                return true;
            }
            StringBuilder sb = new StringBuilder("Efendim, " + notes.size() + " notunuz var:\n");
            int start = Math.max(0, notes.size() - 8);
            for (int i = start; i < notes.size(); i++) {
                String[] item = notes.get(i);
                sb.append(i + 1).append(". ").append(item[0]);
                if (item.length > 1 && !item[1].isEmpty() && !"0".equals(item[1])) {
                    sb.append(" (").append(item[1]).append(")");
                }
                sb.append("\n");
            }
            addBubble(sb.toString().trim(), false);
            speak("Efendim, " + notes.size() + " notunuz var. Son notunuz: " + notes.get(notes.size() - 1)[0]);
            return true;
        }
        if (has(t, "notlari sil", "notlari temizle")) {
            notes.clear();
            saveNotes();
            say("Tüm notları sildim efendim.");
            return true;
        }

        if (has(t, "saka", "fikra")) {
            String[] jokes = {
                    "Efendim, yapay zekâlar tatil yapmaz; çünkü sürekli işlem halindedir.",
                    "Efendim, bilgisayar neden denize girmiş? Dalgaları yakalamak için.",
                    "Efendim, bir programcı karanlıkta neden yürüyemez? Yolu debug etmesi gerekir."
            };
            say(jokes[(int) (Math.random() * jokes.length)]);
            return true;
        }

        if (has(t, "muzik ac", "sarki ac", "muzik cal", "sarki cal")) {
            String track = raw.replaceAll("(?iu).*?(müzik|muzik|şarkı|sarki)\\s*(aç|ac|çal|cal)?\\s*", "").trim();
            openUrl(track.isEmpty()
                    ? "https://open.spotify.com"
                    : "https://www.youtube.com/results?search_query=" + Uri.encode(track));
            say(track.isEmpty() ? "Müzik uygulamasını açıyorum efendim." : track + " çalıyorum efendim.");
            return true;
        }

        Matcher m = Pattern
                .compile("(youtube'?da|youtube|google'?da|googleda|internette)\\s+(.+)")
                .matcher(t);
        if (m.find()) {
            String q = m.group(2).replaceAll("\\s+(ara|bul)$", "").trim();
            if (!q.isEmpty()) {
                boolean yt = m.group(1).contains("youtube");
                openUrl((yt ? "https://www.youtube.com/results?search_query=" : "https://www.google.com/search?q=")
                        + Uri.encode(q));
                say((yt ? "YouTube" : "Google") + "'da " + q + " arıyorum efendim.");
                return true;
            }
        }

        Matcher callM = Pattern
                .compile("(?iu)^(.*?)\\s*(?<![\\p{L}])ara(?:r\\s+m[ıi]s[ıi]n)?\\s*$")
                .matcher(raw.trim());
        if (callM.find()) {
            String target = callM.group(1).replace("'", "").replace("\u2019", "").trim();
            target = target.replaceAll("(?iu)^(lütfen|lutfen|hadi)\\s+", "").trim();
            String digits = target.replaceAll("[\\s\\-()]", "");
            if (target.isEmpty()) {
                say("Kimi arayacağımı söyleyin efendim.");
            } else if (digits.matches("\\+?\\d{5,}")) {
                placeCall(digits, digits);
            } else {
                callContact(target);
            }
            return true;
        }

        Matcher num = Pattern.compile("(\\d[\\d\\s]{5,})").matcher(raw);
        String number = num.find() ? num.group(1).replaceAll("\\s+", "") : null;
        if (has(t, "mesaj at", "sms at", "sms gonder")) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("sms:" + (number == null ? "" : number))));
                say("Mesaj uygulamasını açıyorum efendim.");
            } catch (ActivityNotFoundException e) {
                say("Mesaj uygulaması bulunamadı efendim.");
            }
            return true;
        }

        String cleanedForOpen = t
                .replaceAll("^(servis|lutfen|bir|hemen|acil)\\s+", "")
                .replaceAll("\\s+(uygulamasini|uygulamayi|uygulamasi|ac|baslat|calistir|gir)$", "")
                .trim();
        boolean wantsOpen = has(t, "ac", "baslat", "calistir", "gir", "uygulamasi", "uygulamayi");
        String[] tokens = t.split("\\s+");
        for (Map.Entry<String, String[]> e : APPS.entrySet()) {
            String keyNorm = norm(e.getKey());
            boolean tokenMatch = false;
            for (String tok : tokens) {
                if (tok.equals(keyNorm)) {
                    tokenMatch = true;
                    break;
                }
            }
            if ((tokenMatch || t.contains(keyNorm)) && (wantsOpen || tokens.length <= 3)) {
                String[] v = e.getValue();
                boolean opened = launchApp(v[0], v[1], v[2], v[3]);
                say(opened ? v[0] + " açılıyor efendim." : v[0] + " açılamadı efendim.");
                return true;
            }
        }
        if (wantsOpen && !cleanedForOpen.isEmpty()) {
            String matchedPkg = findLauncherPackageByName(cleanedForOpen);
            if (matchedPkg != null && tryStartIntent(getPackageManager().getLaunchIntentForPackage(matchedPkg))) {
                say(cleanedForOpen + " açılıyor efendim.");
                return true;
            }
            say(cleanedForOpen + " bu cihazda bulunamadı efendim.");
            return true;
        }

        if (has(t, "yardim", "neler yapabilirsin", "komutlar")) {
            say("Efendim; sorularınızı yanıtlayabilir, X, Google veya diğer uygulamaları açabilir, arama yapabilir, alarm kurabilir ve ekranı kontrol edebilirim.");
            addBubble("Google aç yarın okullar tatil mi yaz · X'i aç · bugün neler oldu · annemi ara · yarın sabah 7'ye alarm kur", false);
            return true;
        }

        return false;
    }

    private String batteryText() {
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b == null) return "Pil bilgisini okuyamadım efendim.";
        int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = scale > 0 && level >= 0 ? (int) (level * 100f / scale) : -1;
        int st = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
        return "Pil yüzde " + pct + " efendim, " + (charging ? "şarj oluyor." : "şarjda değil.");
    }

    private String deviceStatusText() {
        StringBuilder out = new StringBuilder(batteryText());
        try {
            android.os.StatFs stat = new android.os.StatFs(android.os.Environment.getDataDirectory().getPath());
            long total = stat.getTotalBytes();
            long free = stat.getAvailableBytes();
            long used = Math.max(0L, total - free);
            out.append(" Depolama: toplam ").append(android.text.format.Formatter.formatFileSize(this, total))
                    .append(", boş ").append(android.text.format.Formatter.formatFileSize(this, free))
                    .append(", kullanılan ").append(android.text.format.Formatter.formatFileSize(this, used)).append(".");
        } catch (Exception e) {
            out.append(" Depolama bilgisi alınamadı.");
        }
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            android.net.Network network = cm == null ? null : cm.getActiveNetwork();
            android.net.NetworkCapabilities caps = network == null ? null : cm.getNetworkCapabilities(network);
            if (caps == null) out.append(" İnternet bağlantısı algılanmadı.");
            else if (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)) out.append(" Wi-Fi bağlantısı etkin.");
            else if (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR)) out.append(" Mobil veri bağlantısı etkin.");
            else out.append(" Ağ bağlantısı etkin.");
        } catch (Exception e) {
            out.append(" Ağ durumu okunamadı.");
        }
        return out.toString();
    }

    private String notesText() {
        if (notes.isEmpty()) return "Kayıtlı not bulunmuyor efendim.";
        StringBuilder out = new StringBuilder("Kayıtlı notlarınız: ");
        int start = Math.max(0, notes.size() - 10);
        for (int i = start; i < notes.size(); i++) {
            String[] note = notes.get(i);
            if (i > start) out.append(" | ");
            out.append(note[0]);
            if (note.length > 1 && !"0".equals(note[1])) out.append(" (").append(note[1]).append(")");
        }
        return out.toString();
    }

    private String requestCurrentWeather() {
        if (!hasPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
                && !hasPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            say("Hava durumu için konum izni isteniyor efendim. İzin verdikten sonra tekrar sorun.");
            return "Konum izni istendi; uygulama kullanıcıya bilgi verdi.";
        }
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        Location loc = null;
        try {
            if (lm != null) {
                loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (loc == null) loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
        } catch (SecurityException ignored) { }
        if (loc == null) {
            say("Güncel konum bulunamadı efendim. Konum servislerini açıp tekrar deneyin.");
            return "Konum bulunamadı; uygulama kullanıcıya bilgi verdi.";
        }
        final double lat = loc.getLatitude();
        final double lon = loc.getLongitude();
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String address = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                        + "&longitude=" + lon
                        + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m&timezone=auto";
                connection = (HttpURLConnection) new URL(address).openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                String body = readAll(connection.getInputStream());
                JSONObject current = new JSONObject(body).getJSONObject("current");
                int code = current.optInt("weather_code", -1);
                String description = weatherDescription(code);
                String report = "Güncel hava durumu efendim: " + description
                        + ", sıcaklık " + current.optDouble("temperature_2m") + " derece"
                        + ", hissedilen " + current.optDouble("apparent_temperature") + " derece"
                        + ", nem yüzde " + current.optInt("relative_humidity_2m")
                        + ", rüzgâr saatte " + current.optDouble("wind_speed_10m") + " kilometre."
                        + (current.optDouble("precipitation") > 0 ? " Yağış görülüyor." : "");
                main.post(() -> { if (!destroyed) say(report); });
            } catch (Exception e) {
                Log.w(TAG, "weather request failed", e);
                main.post(() -> { if (!destroyed) say("Hava durumu bilgisi alınamadı efendim. İnternet bağlantısını kontrol edin."); });
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
        return "Konumunuza göre güncel hava durumunu sorguluyorum efendim.";
    }

    private String weatherDescription(int code) {
        if (code == 0) return "açık";
        if (code == 1 || code == 2) return "az bulutlu";
        if (code == 3) return "kapalı";
        if (code == 45 || code == 48) return "sisli";
        if (code >= 51 && code <= 57) return "çisenti";
        if (code >= 61 && code <= 67) return "yağmurlu";
        if (code >= 71 && code <= 77) return "kar yağışlı";
        if (code >= 80 && code <= 82) return "sağanak yağışlı";
        if (code >= 85 && code <= 86) return "kar sağanaklı";
        if (code >= 95) return "gök gürültülü fırtınalı";
        return "hava durumu değişken";
    }

    /* ============================ arama ============================ */

    private boolean hasCallPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        return checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
    }

    private void callContact(final String name) {
        if (!hasCallPermissions()) {
            pendingAction = () -> callContact(name);
            requestPermissions(new String[]{
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.CALL_PHONE}, REQ_CALL);
            return;
        }
        String[] found = lookupContact(name);
        if (found == null) {
            say(name + " adında bir kişiyi rehberde bulamadım efendim.");
            return;
        }
        placeCall(found[0], found[1]);
    }

    private String[] lookupContact(String name) {
        String[] variants = new String[]{
                name,
                name.length() > 2 ? name.substring(0, name.length() - 1) : null,
                name.length() > 3 ? name.substring(0, name.length() - 2) : null
        };
        for (String v : variants) {
            if (v == null || v.trim().length() < 2) continue;
            String[] found = findContact(v.trim());
            if (found != null) return found;
        }
        return null;
    }

    private String[] findContact(String q) {
        Cursor c = null;
        try {
            c = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                    new String[]{"%" + q + "%"},
                    null);
            if (c != null && c.moveToFirst()) {
                return new String[]{c.getString(0), c.getString(1)};
            }
        } catch (Exception e) {
            Log.w(TAG, "findContact error", e);
        } finally {
            if (c != null) {
                try {
                    c.close();
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }

    private boolean startCall(String number) {
        String clean = number.replaceAll("[^0-9+*#]", "");
        Uri uri = Uri.fromParts("tel", clean, null);
        boolean canCall = Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                || checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        try {
            Intent i = new Intent(canCall ? Intent.ACTION_CALL : Intent.ACTION_DIAL, uri);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void placeCall(String label, String number) {
        say(label + " aranıyor efendim.");
        if (!startCall(number)) {
            say("Arama başlatılamadı efendim.");
        }
    }

    private void adjustVolume(boolean up) {
        if (audioManager == null) {
            say("Ses kontrolü kullanılamıyor efendim.");
            return;
        }
        try {
            if (up) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
                say("Ses seviyesi yükseltildi efendim.");
            } else {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                say("Ses seviyesi azaltıldı efendim.");
            }
        } catch (Exception e) {
            say("Ses seviyesi ayarlanamadı efendim.");
        }
    }

    private void openAlarmApp(String normText) {
        Matcher hm = Pattern.compile("\\b([01]?\\d|2[0-3])[:.]?([0-5]\\d)?\\b").matcher(normText);
        if (has(normText, "alarm", "hatirlatici", "hatirlatma") && hm.find()) {
            try {
                int hour = Integer.parseInt(hm.group(1));
                int minute = hm.group(2) != null ? Integer.parseInt(hm.group(2)) : 0;
                Intent intent = new Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, hour)
                        .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, false);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                say(String.format(Locale.getDefault(), "%02d:%02d için Saat uygulamasında alarm onayı açıldı efendim. Kaydet düğmesine dokunun.", hour, minute));
                return;
            } catch (Exception ignored) {
            }
        }
        try {
            Intent i = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            say("Saat uygulamasını açıyorum efendim.");
        } catch (ActivityNotFoundException e) {
            say("Saat uygulaması bulunamadı efendim.");
        }
    }

    private static final Map<String, String[]> APPS = new HashMap<>();

    static {
        APPS.put("google", new String[]{"Google", "com.google.android.googlequicksearchbox", null, "https://www.google.com"});
        APPS.put("x", new String[]{"X", "com.twitter.android", "twitter://timeline", "https://x.com"});
        APPS.put("twitter", new String[]{"X", "com.twitter.android", "twitter://timeline", "https://x.com"});
        APPS.put("whatsapp", new String[]{"WhatsApp", "com.whatsapp", "whatsapp://send", "https://wa.me/"});
        APPS.put("instagram", new String[]{"Instagram", "com.instagram.android", "instagram://app", "https://instagram.com"});
        APPS.put("youtube", new String[]{"YouTube", "com.google.android.youtube", "vnd.youtube://", "https://youtube.com"});
        APPS.put("spotify", new String[]{"Spotify", "com.spotify.music", "spotify://", "https://open.spotify.com"});
        APPS.put("telegram", new String[]{"Telegram", "org.telegram.messenger", "tg://", "https://t.me"});
        APPS.put("tiktok", new String[]{"TikTok", "com.zhiliaoapp.musically", "snssdk1128://", "https://tiktok.com"});
        APPS.put("gmail", new String[]{"Gmail", "com.google.android.gm", "googlegmail://", "https://mail.google.com"});
        APPS.put("harita", new String[]{"Haritalar", "com.google.android.apps.maps", "geo:0,0", "https://maps.google.com"});
        APPS.put("maps", new String[]{"Haritalar", "com.google.android.apps.maps", "geo:0,0", "https://maps.google.com"});
        APPS.put("chrome", new String[]{"Chrome", "com.android.chrome", null, "https://google.com"});
        APPS.put("ayarlar", new String[]{"Ayarlar", null, null, null});
        APPS.put("telefon", new String[]{"Telefon", null, "tel:", null});
    }

    private boolean tryStartIntent(Intent intent) {
        if (intent == null) return false;
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String findLauncherPackageByName(String appName) {
        String n = norm(appName);
        if (n.isEmpty()) return null;
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String bestPkg = null;
        int bestScore = 0;
        try {
            for (ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
                String label = String.valueOf(ri.loadLabel(pm));
                String nl = norm(label);
                if (nl.isEmpty()) continue;
                int score = nl.equals(n) ? 3 : (nl.startsWith(n) ? 2 : ((nl.contains(n) || n.contains(nl)) ? 1 : 0));
                if (score > bestScore) {
                    bestScore = score;
                    bestPkg = ri.activityInfo.packageName;
                }
            }
        } catch (Exception ignored) {
        }
        return bestPkg;
    }

    private boolean launchApp(String label, String pkg, String scheme, String web) {
        if ("Ayarlar".equals(label)) {
            return tryStartIntent(new Intent(Settings.ACTION_SETTINGS));
        }
        String targetPkg = pkg;
        if (targetPkg != null) {
            Intent li = getPackageManager().getLaunchIntentForPackage(targetPkg);
            if (tryStartIntent(li)) return true;
        }
        String matchedPkg = findLauncherPackageByName(label);
        if (matchedPkg != null && !matchedPkg.equals(targetPkg)) {
            Intent li = getPackageManager().getLaunchIntentForPackage(matchedPkg);
            if (tryStartIntent(li)) return true;
        }
        if (scheme != null && tryStartIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(scheme)))) {
            return true;
        }
        if (web != null && tryStartIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(web)))) {
            return true;
        }
        return false;
    }

    private void openUrl(String url) {
        if (!tryStartIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(url)))) {
            say("Bağlantıyı açacak bir uygulama bulamadım efendim.");
        }
    }

    private void takePhoto() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                pendingAction = this::takePhoto;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM);
                return;
            }
        }
        Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        try {
            speak("Kamera açılıyor efendim.");
            startActivityForResult(i, REQ_CAMERA_INTENT);
        } catch (ActivityNotFoundException e) {
            say("Bu cihazda kamera uygulaması bulamadım efendim.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CAMERA_INTENT && resultCode == RESULT_OK && data != null) {
            Bitmap bmp = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                bmp = data.getParcelableExtra("data", Bitmap.class);
            } else {
                @SuppressWarnings("deprecation")
                Object extra = data.getParcelableExtra("data");
                if (extra instanceof Bitmap) {
                    bmp = (Bitmap) extra;
                }
            }
            if (bmp != null) {
                addImage(bmp);
                say("Fotoğrafı çektim efendim.");
            } else {
                say("Fotoğraf çekildi fakat önizleme alınamadı efendim.");
            }
        }
    }

    private void toggleTorch() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                pendingAction = this::toggleTorch;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM);
                return;
            }
        }
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            if (cm == null) throw new IllegalStateException("no camera service");
            boolean nextState = !torchOn;
            boolean applied = false;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer lensFacing = ch.get(CameraCharacteristics.LENS_FACING);
                if (flash != null && flash && (lensFacing == null || lensFacing == CameraCharacteristics.LENS_FACING_BACK)) {
                    cm.setTorchMode(id, nextState);
                    torchOn = nextState;
                    applied = true;
                    break;
                }
            }
            if (!applied) {
                for (String id : cm.getCameraIdList()) {
                    CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                    Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    if (flash != null && flash) {
                        cm.setTorchMode(id, nextState);
                        torchOn = nextState;
                        applied = true;
                        break;
                    }
                }
            }
            if (!applied) {
                torchOn = false;
                say("Bu cihazda flaş bulunamadı efendim.");
            } else {
                say(torchOn ? "Flaş açık efendim." : "Flaş kapatıldı efendim.");
            }
        } catch (Exception e) {
            torchOn = false;
            say("Flaşı kontrol edemedim efendim.");
        }
    }

    private String torchTool(boolean on) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM);
            return "Kamera izni isteniyor; verildikten sonra tekrar söylenmeli.";
        }
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            if (cm == null) return "Kamera servisi yok.";
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (flash != null && flash) {
                    cm.setTorchMode(id, on);
                    torchOn = on;
                    return on ? "Flaş açıldı." : "Flaş kapatıldı.";
                }
            }
            return "Bu cihazda flaş yok.";
        } catch (Exception e) {
            return "Flaş kontrol edilemedi.";
        }
    }

    private void findLocation(final boolean openMaps) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                pendingAction = () -> findLocation(openMaps);
                requestPermissions(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
                return;
            }
        }
        final LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (lm == null) {
            say("Konum servisi yok efendim.");
            return;
        }
        Location last = null;
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                last = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (last == null && lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                last = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            if (last == null) {
                List<String> providers = lm.getProviders(true);
                for (String p : providers) {
                    Location l = lm.getLastKnownLocation(p);
                    if (l != null && (last == null || l.getTime() > last.getTime())) {
                        last = l;
                    }
                }
            }
        } catch (SecurityException ignored) {
        }
        if (last != null) {
            deliverLocation(last, openMaps);
            return;
        }
        say("Konumunuzu arıyorum efendim…");
        final boolean[] delivered = new boolean[]{false};        final LocationListener listener = new LocationListener() {
            @Override
            public void onLocationChanged(Location location) {
                if (delivered[0] || location == null) return;
                delivered[0] = true;
                deliverLocation(location, openMaps);
                try {
                    lm.removeUpdates(this);
                } catch (Exception ignored) {
                }
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
            }
        };
        try {
            boolean anyProvider = false;
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper());
                anyProvider = true;
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper());
                anyProvider = true;
            }
            if (!anyProvider) {
                say("Konum servisleri kapalı efendim. Lütfen konumu açın.");
                return;
            }
        } catch (Exception e) {
            say("Konum alınamadı efendim. Konum servisleri kapalı olabilir.");
            return;
        }
        main.postDelayed(() -> {
            try {
                lm.removeUpdates(listener);
            } catch (Exception ignored) {
            }
            if (!delivered[0] && !destroyed) {
                delivered[0] = true;
                say("Konum bilgisi zaman aşımına uğradı efendim.");
            }
        }, 20000L);
    }

    private void deliverLocation(Location l, boolean openMaps) {
        String latStr = String.format(Locale.US, "%.5f", l.getLatitude());
        String lonStr = String.format(Locale.US, "%.5f", l.getLongitude());
        String displayCoords = String.format(new Locale("tr", "TR"), "%.5f, %.5f", l.getLatitude(), l.getLongitude());
        if (openMaps) {
            openUrl("https://maps.google.com/?q=" + latStr + "," + lonStr);
            say("Haritayı açıyorum efendim.");
        } else {
            say("Yaklaşık konumunuz " + displayCoords + " efendim.");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        boolean all = grantResults != null && grantResults.length > 0;
        boolean granted = false;
        if (grantResults != null) {
            for (int r : grantResults) {
                if (r == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                } else {
                    all = false;
                }
            }
        }

        if (requestCode == REQ_MIC && granted) {
            JarvisService.refreshMicrophoneForegroundType();
        }

        if (requestCode == REQ_CALL) {
            if (all && pendingAction != null) {
                Runnable a = pendingAction;
                pendingAction = null;
                a.run();
            } else if (all) {
                say("İzinler verildi efendim, komutu tekrar söyleyin.");
            } else {
                pendingAction = null;
                say("Arama için rehber ve telefon izni gerekiyor efendim.");
            }
            return;
        }
        if (requestCode == REQ_CAL) {
            say(all ? "Takvim ve konum izni verildi efendim." : "Bazı izinler verilmedi efendim; ilgili bildirimler çalışmayabilir.");
            return;
        }

        if (granted) {
            if (pendingAction != null) {
                Runnable a = pendingAction;
                pendingAction = null;
                a.run();
            } else if (requestCode == REQ_MIC) {
                startListening();
            } else if (requestCode == REQ_LOCATION) {
                findLocation(false);
            } else if (requestCode == REQ_CAMERA_PERM) {
                say("Kamera izni verildi efendim.");
            } else if (requestCode == REQ_NOTIF) {
                say("Bildirim izni verildi efendim.");
            }
        } else {
            pendingAction = null;
            say("İzin verilmedi efendim. Ayarlardan izin verebilirsiniz.");
        }
    }

    private void loadNotes() {
        notes.clear();
        String raw = prefs.getString("notes", "");
        if (raw.isEmpty()) return;
        for (String line : raw.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                String[] parts = trimmed.split("\\|\\|", 2);
                if (parts.length == 2) {
                    notes.add(new String[]{parts[0], parts[1]});
                } else {
                    notes.add(new String[]{trimmed, "0"});
                }
            }
        }
    }

    private void saveNotes() {
        StringBuilder sb = new StringBuilder();
        for (String[] n : notes) {
            String cleanText = n[0].replace("\n", " ").replace("||", " ");
            String stamp = n.length > 1 ? n[1].replace("\n", " ") : "0";
            sb.append(cleanText).append("||").append(stamp).append("\n");
        }
        prefs.edit().putString("notes", sb.toString()).apply();
    }

    private void trimHistory() {
        while (history.size() > 12) history.remove(0);
    }

    private void loadChatHistory() {
        history.clear();
        String raw = prefs.getString("chat_history", "");
        if (raw.isEmpty()) return;
        try {
            JSONArray saved = new JSONArray(raw);
            int start = Math.max(0, saved.length() - 12);
            for (int i = start; i < saved.length(); i++) {
                JSONObject item = saved.optJSONObject(i);
                if (item == null) continue;
                String role = item.optString("role", "");
                String message = item.optString("text", "");
                if (("user".equals(role) || "assistant".equals(role)) && !message.trim().isEmpty()) {
                    history.add(new String[]{role, message});
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "chat history could not be loaded", e);
        }
    }

    private void saveChatHistory() {
        try {
            JSONArray saved = new JSONArray();
            for (String[] item : history) {
                saved.put(new JSONObject().put("role", item[0]).put("text", item[1]));
            }
            prefs.edit().putString("chat_history", saved.toString()).apply();
        } catch (Exception e) {
            Log.w(TAG, "chat history could not be saved", e);
        }
    }

    /* ============================ Gemini + araclar ============================ */

    private void checkAiStatus() {
        boolean hasGemini = BuildConfig.GEMINI_KEY != null && !BuildConfig.GEMINI_KEY.trim().isEmpty();
        boolean hasGroq = BuildConfig.GROQ_KEY != null && !BuildConfig.GROQ_KEY.trim().isEmpty();
        if (!hasGemini && !hasGroq) {
            addBubble("AI anahtarı bulunamadı. GEMINI_KEY veya GROQ_KEY ayarını kontrol edin efendim.", false);
        } else if (!hasGemini) {
            addBubble("Gemini anahtarı yok. Groq yedek AI olarak hazır efendim.", false);
        } else if (!hasGroq) {
            addBubble("Gemini hazır. Groq yedek anahtarı henüz tanımlı değil efendim.", false);
        }
    }

    private JSONObject str(String d) throws Exception {
        return new JSONObject().put("type", "STRING").put("description", d);
    }

    private JSONObject integer(String d) throws Exception {
        return new JSONObject().put("type", "INTEGER").put("description", d);
    }

    private JSONObject bool(String d) throws Exception {
        return new JSONObject().put("type", "BOOLEAN").put("description", d);
    }

    private JSONObject fn(String name, String desc, JSONObject props, String... required) throws Exception {
        JSONObject f = new JSONObject().put("name", name).put("description", desc);
        if (props != null && props.length() > 0) {
            JSONObject params = new JSONObject().put("type", "OBJECT").put("properties", props);
            if (required.length > 0) {
                JSONArray req = new JSONArray();
                for (String r : required) req.put(r);
                params.put("required", req);
            }
            f.put("parameters", params);
        }
        return f;
    }

    private JSONArray buildTools() throws Exception {
        JSONArray d = new JSONArray();
        d.put(fn("call_contact", "Rehberdeki bir kişiyi ya da bir telefon numarasını arar.",
                new JSONObject().put("name", str("Kişi adı veya telefon numarası")), "name"));
        d.put(fn("open_app", "Telefonda yüklü bir uygulamayı adıyla açar.",
                new JSONObject().put("app", str("Uygulama adı, örn. Google, X, WhatsApp")), "app"));
        d.put(fn("set_alarm", "Belirli bir saate alarm kurar.",
                new JSONObject()
                        .put("hour", integer("Saat, 0-23"))
                        .put("minute", integer("Dakika, 0-59"))
                        .put("label", str("Alarm etiketi")), "hour", "minute"));
        d.put(fn("compose_sms", "Bir kişiye SMS taslağı hazırlar ve mesaj uygulamasını açar. Göndermez.",
                new JSONObject()
                        .put("to", str("Kişi adı veya numara"))
                        .put("text", str("Mesaj metni")), "to", "text"));
        d.put(fn("search_web", "Google'da arama yapar.",
                new JSONObject().put("query", str("Arama metni")), "query"));
        d.put(fn("flashlight", "El fenerini açar ya da kapatır.",
                new JSONObject().put("on", bool("Açmak için true")), "on"));
        d.put(fn("get_battery", "Pil seviyesini ve şarj durumunu söyler.", null));
        d.put(fn("get_device_status", "Pil, boş depolama alanı ve internet bağlantısı dahil telefon durum raporunu verir.", null));
        d.put(fn("get_weather", "Kullanıcının mevcut konumuna göre güncel hava durumunu getirir ve sesli bildirir.", null));
        d.put(fn("get_notes", "Kullanıcının bu cihazda kaydettiği notları ve hatırladığı bilgileri listeler.", null));
        d.put(fn("set_reminder", "Belirtilen saat için Android Saat uygulamasına hatırlatma alarmı kurar.",
                new JSONObject()
                        .put("hour", integer("Saat, 0-23"))
                        .put("minute", integer("Dakika, 0-59"))
                        .put("title", str("Hatırlatma başlığı")), "hour", "minute", "title"));
        d.put(fn("save_note", "Kullanıcı için bir not kaydeder.",
                new JSONObject().put("text", str("Not metni")), "text"));
        d.put(fn("save_goal", "Kullanıcının aktif hedefini kaydeder.",
                new JSONObject().put("goal", str("Hedef açıklaması")), "goal"));
        d.put(fn("get_goal", "Kullanıcının kayıtlı hedefini hatırlar.", null));
        d.put(fn("complete_goal", "Kullanıcının aktif hedefini tamamlandı olarak işaretler.", null));
        d.put(fn("read_screen", "O an ekranda görünen yazıları okur. * ile başlayan satırlar tıklanabilir.", null));
        d.put(fn("click_on_screen", "Ekranda verilen yazıya sahip öğeye dokunur. Önce read_screen ile görünen yazıyı öğren.",
                new JSONObject().put("text", str("Öğenin ekrandaki yazısı")), "text"));
        d.put(fn("type_text", "Ekranda seçili ya da ilk yazı alanına metin yazar.",
                new JSONObject().put("text", str("Yazılacak metin")), "text"));
        d.put(fn("scroll_screen", "Ekranı kaydırır.",
                new JSONObject().put("direction", str("down veya up")), "direction"));
        d.put(fn("press_key", "Sistem tuşuna basar.",
                new JSONObject().put("key", str("back, home, recents, notifications veya enter")), "key"));
        return new JSONArray().put(new JSONObject().put("functionDeclarations", d));
    }

    private JSONObject callGemini(JSONArray contents) {
        HttpURLConnection c = null;
        try {
            String sys = SYSTEM_PROMPT + " Şu an: "
                    + new SimpleDateFormat("d MMMM yyyy EEEE HH:mm", new Locale("tr", "TR")).format(new Date()) + ".";
            JSONObject body = new JSONObject();
            body.put("contents", contents);
            body.put("systemInstruction", new JSONObject()
                    .put("parts", new JSONArray().put(new JSONObject().put("text", sys))));
            body.put("tools", buildTools());
            body.put("generationConfig", new JSONObject()
                    .put("maxOutputTokens", 384)
                    .put("candidateCount", 1));

            c = (HttpURLConnection) new URL(GEMINI_URL).openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(40000);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            c.setRequestProperty("x-goog-api-key", BuildConfig.GEMINI_KEY);
            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(payload.length);

            OutputStream os = c.getOutputStream();
            os.write(payload);
            os.flush();
            os.close();

            int code = c.getResponseCode();
            lastHttpCode = code;
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String resp = readAll(is);
            if (code == 200 && resp != null && !resp.trim().isEmpty()) {
                return new JSONObject(resp);
            }
            Log.w(TAG, "gemini " + code + ": " + resp);
        } catch (Exception e) {
            Log.w(TAG, "gemini request error", e);
        } finally {
            if (c != null) {
                try { c.disconnect(); } catch (Exception ignored) { }
            }
        }
        return null;
    }

    // Gemini'nin araç tanımlarını OpenAI uyumlu Groq biçimine dönüştürür.
    private JSONArray buildGroqTools() throws Exception {
        JSONArray declarations = buildTools().getJSONObject(0).getJSONArray("functionDeclarations");
        JSONArray tools = new JSONArray();
        for (int i = 0; i < declarations.length(); i++) {
            JSONObject declaration = declarations.getJSONObject(i);
            JSONObject parameters = declaration.optJSONObject("parameters");
            if (parameters == null) {
                parameters = new JSONObject().put("type", "object").put("properties", new JSONObject());
            } else {
                JSONObject converted = new JSONObject();
                converted.put("type", "object");
                JSONObject oldProps = parameters.optJSONObject("properties");
                JSONObject props = new JSONObject();
                if (oldProps != null) {
                    java.util.Iterator<String> names = oldProps.keys();
                    while (names.hasNext()) {
                        String key = names.next();
                        JSONObject oldProp = oldProps.optJSONObject(key);
                        if (oldProp == null) continue;
                        String type = oldProp.optString("type", "STRING").toLowerCase(Locale.ROOT);
                        props.put(key, new JSONObject()
                                .put("type", type)
                                .put("description", oldProp.optString("description", "")));
                    }
                }
                converted.put("properties", props);
                JSONArray required = parameters.optJSONArray("required");
                if (required != null) converted.put("required", required);
                parameters = converted;
            }
            JSONObject function = new JSONObject()
                    .put("name", declaration.optString("name"))
                    .put("description", declaration.optString("description"))
                    .put("parameters", parameters);
            tools.put(new JSONObject().put("type", "function").put("function", function));
        }
        return tools;
    }

    private JSONObject callGroq(JSONArray messages) {
        HttpURLConnection c = null;
        try {
            JSONObject body = new JSONObject()
                    .put("model", "llama-3.3-70b-versatile")
                    .put("messages", messages)
                    .put("tools", buildGroqTools())
                    .put("tool_choice", "auto")
                    .put("parallel_tool_calls", false)
                    .put("temperature", 0.4)
                    .put("max_tokens", 384);

            c = (HttpURLConnection) new URL("https://api.groq.com/openai/v1/chat/completions").openConnection();
            c.setRequestMethod("POST");
            c.setConnectTimeout(15000);
            c.setReadTimeout(40000);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            c.setRequestProperty("Authorization", "Bearer " + BuildConfig.GROQ_KEY);
            byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(payload.length);

            OutputStream os = c.getOutputStream();
            os.write(payload);
            os.flush();
            os.close();

            int code = c.getResponseCode();
            lastHttpCode = code;
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String resp = readAll(is);
            if (code == 200 && resp != null && !resp.trim().isEmpty()) return new JSONObject(resp);
            Log.w(TAG, "groq " + code + ": " + resp);
        } catch (Exception e) {
            Log.w(TAG, "groq request error", e);
        } finally {
            if (c != null) {
                try { c.disconnect(); } catch (Exception ignored) { }
            }
        }
        return null;
    }

    private JSONArray buildGroqMessages() throws Exception {
        JSONArray messages = new JSONArray();
        String sys = SYSTEM_PROMPT + " Şu an: "
                + new SimpleDateFormat("d MMMM yyyy EEEE HH:mm", new Locale("tr", "TR")).format(new Date()) + ".";
        messages.put(new JSONObject().put("role", "system").put("content", sys));
        for (String[] item : history) {
            String role = "assistant".equals(item[0]) ? "assistant" : "user";
            messages.put(new JSONObject().put("role", role).put("content", item[1]));
        }
        return messages;
    }

    private String runGroqFallback(final int gen) {
        String answer = null;
        boolean weatherToolCalled = false;
        try {
            JSONArray messages = buildGroqMessages();
            for (int step = 0; step < 10; step++) {
                if (destroyed || gen != aiGeneration.get()) return null;
                JSONObject response = callGroq(messages);
                if (response == null) return null;

                JSONArray choices = response.optJSONArray("choices");
                JSONObject message = choices != null && choices.length() > 0
                        ? choices.getJSONObject(0).optJSONObject("message") : null;
                if (message == null) return null;

                JSONArray toolCalls = message.optJSONArray("tool_calls");
                if (toolCalls == null || toolCalls.length() == 0) {
                    answer = message.optString("content", "");
                    break;
                }

                // Tool çağrısı yanıtını, çağrı kimlikleriyle birlikte konuşma geçmişine ekle.
                messages.put(message);
                for (int i = 0; i < toolCalls.length(); i++) {
                    if (destroyed || gen != aiGeneration.get()) return null;
                    JSONObject call = toolCalls.getJSONObject(i);
                    String id = call.optString("id");
                    JSONObject function = call.optJSONObject("function");
                    if (function == null) continue;
                    String name = function.optString("name");
                    if ("get_weather".equals(name)) weatherToolCalled = true;
                    JSONObject args;
                    try {
                        args = new JSONObject(function.optString("arguments", "{}"));
                    } catch (Exception badArgs) {
                        args = new JSONObject();
                    }

                    runOnUiThread(() -> {
                        if (!destroyed && gen == aiGeneration.get() && subText != null) {
                            subText.setText("Yedek AI işlem yapıyor efendim…");
                        }
                    });
                    String result = runToolOnMain(name, args);
                    Log.d(TAG, "groq tool " + name + " -> " + result);
                    messages.put(new JSONObject()
                            .put("role", "tool")
                            .put("tool_call_id", id)
                            .put("content", result));
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "groq fallback loop error", e);
        }
        return weatherToolCalled ? "__JARVIS_WEATHER_HANDLED__" : answer;
    }

    private String runToolOnMain(final String name, final JSONObject args) {
        final String[] out = new String[]{"Zaman aşımına uğradı."};
        final CountDownLatch latch = new CountDownLatch(1);
        main.post(() -> {
            try {
                out[0] = executeTool(name, args);
            } catch (Exception e) {
                out[0] = "Hata: " + e.getMessage();
            }
            latch.countDown();
        });
        try {
            latch.await(12, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        return out[0];
    }

    private String cleanSpokenText(String raw) {
        if (raw == null) return null;
        return raw
                .replace("```", "")
                .replace("*", "")
                .replace("#", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private void askAi(final String text) {
        final String geminiKey = BuildConfig.GEMINI_KEY;
        final String groqKey = BuildConfig.GROQ_KEY;
        final boolean hasGemini = geminiKey != null && !geminiKey.trim().isEmpty();
        final boolean hasGroq = groqKey != null && !groqKey.trim().isEmpty();
        if (!hasGemini && !hasGroq) {
            say("Yapay zekâ anahtarı tanımlı değil efendim. Gemini veya Groq anahtarını kontrol edin.");
            return;
        }

        final int gen = aiGeneration.incrementAndGet();
        aiBusy = true;
        history.add(new String[]{"user", text});
        trimHistory();
        saveChatHistory();
        if (subText != null) subText.setText("Düşünüyorum efendim…");
        setState(2);

        new Thread(() -> {
            String finalText = null;
            lastHttpCode = -1;
            boolean geminiStartedTool = false;
            boolean weatherToolCalled = false;
            try {
                if (hasGemini) {
                    JSONArray contents = new JSONArray();
                    for (String[] m : history) {
                        JSONObject o = new JSONObject();
                        o.put("role", "assistant".equals(m[0]) ? "model" : "user");
                        o.put("parts", new JSONArray().put(new JSONObject().put("text", m[1])));
                        contents.put(o);
                    }

                    for (int step = 0; step < 10; step++) {
                        if (destroyed || gen != aiGeneration.get()) return;
                        JSONObject resp = callGemini(contents);
                        if (resp == null) {
                            if (!geminiStartedTool && hasGroq) {
                                Log.i(TAG, "Gemini yanıt vermedi; Groq yedek olarak deneniyor.");
                                finalText = runGroqFallback(gen);
                            }
                            break;
                        }

                        JSONArray cands = resp.optJSONArray("candidates");
                        JSONObject content = (cands != null && cands.length() > 0)
                                ? cands.getJSONObject(0).optJSONObject("content") : null;
                        JSONArray parts = content != null ? content.optJSONArray("parts") : null;
                        if (parts == null) {
                            if (!geminiStartedTool && hasGroq) {
                                Log.i(TAG, "Gemini kullanılabilir içerik döndürmedi; Groq yedek olarak deneniyor.");
                                finalText = runGroqFallback(gen);
                            }
                            break;
                        }

                        List<JSONObject> calls = new ArrayList<>();
                        StringBuilder txt = new StringBuilder();
                        for (int i = 0; i < parts.length(); i++) {
                            JSONObject p = parts.getJSONObject(i);
                            if (p.has("functionCall")) {
                                calls.add(p.getJSONObject("functionCall"));
                            } else if (p.has("text") && !p.optBoolean("thought", false)) {
                                txt.append(p.getString("text"));
                            }
                        }

                        if (calls.isEmpty()) {
                            finalText = txt.toString();
                            if ((finalText == null || finalText.trim().isEmpty())
                                    && !geminiStartedTool && hasGroq) {
                                Log.i(TAG, "Gemini boş yanıt döndürdü; Groq yedek olarak deneniyor.");
                                finalText = runGroqFallback(gen);
                            }
                            break;
                        }

                        geminiStartedTool = true;
                        content.put("role", "model");
                        contents.put(content);

                        JSONArray respParts = new JSONArray();
                        boolean screenAction = false;
                        for (JSONObject call : calls) {
                            if (destroyed || gen != aiGeneration.get()) return;
                            final String name = call.optString("name");
                            if ("get_weather".equals(name)) weatherToolCalled = true;
                            JSONObject args = call.optJSONObject("args");
                            if (args == null) args = new JSONObject();
                            runOnUiThread(() -> {
                                if (!destroyed && gen == aiGeneration.get() && subText != null) {
                                    subText.setText("İşlem yapıyorum efendim…");
                                }
                            });
                            String result = runToolOnMain(name, args);
                            Log.d(TAG, "tool " + name + " -> " + result);
                            respParts.put(new JSONObject().put("functionResponse", new JSONObject()
                                    .put("name", name)
                                    .put("response", new JSONObject().put("result", result))));
                            if (name.equals("click_on_screen") || name.equals("type_text")
                                    || name.equals("scroll_screen") || name.equals("press_key")
                                    || name.equals("open_app")) {
                                screenAction = true;
                            }
                        }
                        contents.put(new JSONObject().put("role", "user").put("parts", respParts));
                        if (screenAction) {
                            try { Thread.sleep(1200); } catch (InterruptedException ignored) { }
                        }
                    }
                } else if (hasGroq) {
                    finalText = runGroqFallback(gen);
                }
            } catch (Exception e) {
                Log.w(TAG, "ai loop error", e);
                if (!geminiStartedTool && hasGroq && hasGemini && !destroyed && gen == aiGeneration.get()) {
                    finalText = runGroqFallback(gen);
                }
            }

            if (destroyed || gen != aiGeneration.get()) return;
            final boolean weatherResponseAlreadyHandled = weatherToolCalled
                    || "__JARVIS_WEATHER_HANDLED__".equals(finalText);
            final String r = cleanSpokenText(finalText);
            final int httpCode = lastHttpCode;
            runOnUiThread(() -> {
                if (destroyed || gen != aiGeneration.get()) return;
                aiBusy = false;
                setState(0);
                if (weatherResponseAlreadyHandled) return;
                if (r != null && !r.isEmpty()) {
                    history.add(new String[]{"assistant", r});
                    trimHistory();
                    saveChatHistory();
                    say(r);
                } else if (!hasGemini && !hasGroq) {
                    say("AI anahtarı bulunamadı efendim.");
                } else if (httpCode == 401 || httpCode == 403) {
                    say("Yapay zekâ anahtarı kabul edilmedi efendim. GitHub secret ayarını kontrol edin.");
                } else if (httpCode == 429) {
                    say("Yapay zekâ istek kotasına takıldık efendim, biraz sonra tekrar deneyin.");
                } else if (httpCode == 400 || httpCode == 404) {
                    say("Yapay zekâ isteği reddedildi efendim. Model veya API ayarını kontrol edin.");
                } else {
                    say("Gemini ve Groq üzerinden yanıt alamadım efendim (kod " + httpCode + "). İnternet bağlantısını kontrol edin.");
                }
            });
        }).start();
    }

    private String executeTool(String name, JSONObject a) {
        switch (name) {
            case "call_contact":
                return toolCall(a.optString("name"));
            case "open_app":
                return toolOpenApp(a.optString("app"));
            case "set_alarm": {
                int h = a.optInt("hour", -1);
                int mi = a.optInt("minute", 0);
                if (h < 0 || h > 23 || mi < 0 || mi > 59) return "Geçersiz saat.";
                try {
                    Intent i = new Intent(AlarmClock.ACTION_SET_ALARM)
                            .putExtra(AlarmClock.EXTRA_HOUR, h)
                            .putExtra(AlarmClock.EXTRA_MINUTES, mi)
                            .putExtra(AlarmClock.EXTRA_MESSAGE, a.optString("label", "Jarvis"))
                            .putExtra(AlarmClock.EXTRA_SKIP_UI, false);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    return String.format(Locale.US, "Saat uygulamasında %02d:%02d alarm onayı açıldı. Kaydet düğmesine dokunmanız gerekiyor; alarm henüz kurulmuş değil.", h, mi);
                } catch (Exception e) {
                    return "Alarm kurulamadı.";
                }
            }
            
            case "compose_sms":
                return toolSms(a.optString("to"), a.optString("text"));

            case "search_web":
                try {
                    String query = a.optString("query", "güncel haberler");

                    Intent i = new Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))
                    );

                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);

                    return "Arama açıldı efendim.";
                } catch (Exception e) {
                    return "Tarayıcı açılamadı efendim.";
                }
            case "flashlight":
                return torchTool(a.optBoolean("on", true));
            case "get_battery":
                return batteryText();
            case "get_device_status":
                return deviceStatusText();
            case "get_weather":
                return requestCurrentWeather();
            case "get_notes":
                return notesText();
            case "set_reminder": {
                int h = a.optInt("hour", -1);
                int mi = a.optInt("minute", 0);
                String title = a.optString("title", "JARVIS hatırlatması").trim();
                if (h < 0 || h > 23 || mi < 0 || mi > 59) return "Geçersiz hatırlatma saati.";
                if (title.isEmpty()) title = "JARVIS hatırlatması";
                try {
                    Intent alarm = new Intent(AlarmClock.ACTION_SET_ALARM)
                            .putExtra(AlarmClock.EXTRA_HOUR, h)
                            .putExtra(AlarmClock.EXTRA_MINUTES, mi)
                            .putExtra(AlarmClock.EXTRA_MESSAGE, title)
                            .putExtra(AlarmClock.EXTRA_SKIP_UI, false);
                    alarm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(alarm);
                    return String.format(Locale.US, "%s için %02d:%02d saatinde Saat uygulamasında alarm onayı açıldı. Kaydet düğmesine dokunmanız gerekiyor; alarm henüz kurulmuş değil.", title, h, mi);
                } catch (Exception e) {
                    return "Hatırlatma alarmı oluşturulamadı.";
                }
            }
            case "save_note": {
                String note = a.optString("text").trim();
                if (note.isEmpty()) return "Not boş.";
                String stamp = new SimpleDateFormat("dd.MM HH:mm", new Locale("tr", "TR")).format(new Date());
                notes.add(new String[]{note, stamp});
                saveNotes();
                return "Not kaydedildi.";
            }
            case "save_goal": {
                String goal = a.optString("goal").trim();
                if (goal.isEmpty()) return "Hedef boş olamaz efendim.";
                GoalMemory.saveGoal(this, goal);
                return "Hedefiniz hafızama kaydedildi efendim: " + goal;
            }
            case "get_goal": {
                if (!GoalMemory.hasGoal(this)) return "Henüz kayıtlı bir hedefiniz yok efendim.";
                String goal = GoalMemory.getGoal(this);
                return GoalMemory.isCompleted(this)
                        ? "Son hedefiniz tamamlanmış efendim: " + goal
                        : "Aktif hedefiniz: " + goal;
            }
            case "complete_goal": {
                if (!GoalMemory.hasGoal(this)) return "Tamamlanacak bir hedef bulunmuyor efendim.";
                GoalMemory.completeGoal(this);
                return "Hedefinizi tamamlandı olarak işaretledim efendim.";
            }
            case "read_screen": {
                ScreenService s = ScreenService.instance;
                if (s == null) return NO_ACCESS;
                return s.readScreen();
            }
            case "click_on_screen": {
                ScreenService s = ScreenService.instance;
                if (s == null) return NO_ACCESS;
                String txt = a.optString("text");
                String nt = norm(txt);
                if (SENSITIVE.matcher(nt).find()) {
                    String ap = approvedSensitive == null ? null : norm(approvedSensitive);
                    if (ap != null && (nt.contains(ap) || ap.contains(nt))) {
                        approvedSensitive = null;
                        pendingSensitive = null;
                    } else {
                        pendingSensitive = txt;
                        return "DURDURULDU: Bu hassas bir işlem. Kullanıcıdan sözlü onay iste ve onay gelene kadar tekrar deneme.";
                    }
                }
                return s.click(txt) ? "Tıklandı." : "Bu yazıya sahip tıklanabilir öğe bulunamadı.";
            }
            case "type_text": {
                ScreenService s = ScreenService.instance;
                if (s == null) return NO_ACCESS;
                return s.type(a.optString("text"));
            }
            case "scroll_screen": {
                ScreenService s = ScreenService.instance;
                if (s == null) return NO_ACCESS;
                boolean down = !"up".equalsIgnoreCase(a.optString("direction"));
                return s.scroll(down) ? "Kaydırıldı." : "Kaydırılabilir alan bulunamadı.";
            }
            case "press_key": {
                ScreenService s = ScreenService.instance;
                if (s == null) return NO_ACCESS;
                return s.press(a.optString("key"));
            }
            default:
                return "Bilinmeyen araç: " + name;
        }
    }

    private String toolCall(String name) {
        String digits = name.replaceAll("[\\s\\-()]", "");
        if (digits.matches("\\+?\\d{5,}")) {
            return startCall(digits) ? "Arama başlatıldı." : "Arama başlatılamadı.";
        }
        if (!hasCallPermissions()) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.CALL_PHONE}, REQ_CALL);
            return "Rehber ve telefon izni isteniyor; kullanıcı verdikten sonra komut tekrar söylenmeli.";
        }
        String[] found = lookupContact(name.replace("'", "").trim());
        if (found == null) return "Rehberde '" + name + "' adlı kişi bulunamadı.";
        return startCall(found[1]) ? found[0] + " aranıyor." : "Arama başlatılamadı.";
    }

    private String toolSms(String to, String text) {
        String number = to.replaceAll("[\\s\\-()]", "");
        String label = to;
        if (!number.matches("\\+?\\d{5,}")) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        Manifest.permission.READ_CONTACTS,
                        Manifest.permission.CALL_PHONE}, REQ_CALL);
                return "Rehber izni isteniyor; verildikten sonra komut tekrar söylenmeli.";
            }
            String[] found = lookupContact(to.replace("'", "").trim());
            if (found == null) return "Rehberde '" + to + "' adlı kişi bulunamadı.";
            number = found[1];
            label = found[0];
        }
        try {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + number));
            i.putExtra("sms_body", text);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return label + " için mesaj taslağı hazırlandı, gönderilmedi.";
        } catch (Exception e) {
            return "Mesaj uygulaması açılamadı.";
        }
    }

    private String toolOpenApp(String appName) {
        String n = norm(appName);
        if (n.isEmpty()) return "Uygulama adı boş.";
        for (Map.Entry<String, String[]> e : APPS.entrySet()) {
            if (norm(e.getKey()).equals(n) || norm(e.getValue()[0]).equals(n)) {
                String[] v = e.getValue();
                return launchApp(v[0], v[1], v[2], v[3]) ? v[0] + " açıldı." : v[0] + " açılamadı.";
            }
        }
        String matchedPkg = findLauncherPackageByName(appName);
        if (matchedPkg != null && tryStartIntent(getPackageManager().getLaunchIntentForPackage(matchedPkg))) {
            return appName + " açıldı.";
        }
        return "'" + appName + "' açılamadı.";
    }

    private String readAll(InputStream is) {
        if (is == null) return null;
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            is.close();
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private void showPrivacyInfo() {
        String privacyText =
                "JARVIS özelliklerinin çalışması için bazı veriler cihaz dışında işlenebilir. " +
                "Bu bilgileri okuyup ilgili özellikleri kullanıp kullanmamaya karar verebilirsiniz.\n\n" +
                "• Sesli komut: Android konuşma tanıma hizmeti kullanılır. Tanıma hizmetinin veri uygulamaları kendi sağlayıcısına bağlıdır.\n\n" +
                "• Yapay zekâ sohbeti: Yazdığınız komutlar, yanıt üretmek için ayarlanan Gemini veya Groq hizmetine gönderilir.\n\n" +
                "• Görsel analiz: Yalnızca kameradan fotoğraf çekip analiz istediğinizde görüntü Gemini hizmetine gönderilir.\n\n" +
                "• Konum ve hava durumu: Konum özelliğini kullandığınızda konum bilgisi harita veya hava durumu hizmetine iletilebilir.\n\n" +
                "• Rehber ve arama: Kişi arama komutunda rehber, yalnızca eşleşen kişiyi bulmak için cihazda okunur. Arama başlatma işlemi telefon uygulamasını kullanır.\n\n" +
                "• Takvim ve bildirimler: İlgili izinleri verdiğinizde takvim etkinlikleri ve bildirim başlıkları, seçtiğiniz JARVIS özellikleri için okunabilir.\n\n" +
                "• Sohbet geçmişi ve notlar: JARVIS içinde cihazınızdaki uygulama verilerinde saklanır. Uygulamayı kaldırmak bu verileri silebilir.\n\n" +
                "İzinleri Android Ayarları'ndan istediğiniz zaman kapatabilirsiniz. Yapay zekâ sağlayıcılarına gönderilen içerikler bu sağlayıcıların kendi gizlilik koşullarına tabidir. JARVIS bağımsız bir antivirüs değildir.";
        ScrollView scroll = new ScrollView(this);
        TextView text = new TextView(this);
        text.setText(privacyText);
        text.setTextColor(C_TEXT);
        text.setTextSize(13);
        text.setPadding(dp(18), dp(14), dp(18), dp(14));
        scroll.addView(text);
        new AlertDialog.Builder(this)
                .setTitle("GİZLİLİK VE VERİ BİLGİSİ")
                .setView(scroll)
                .setPositiveButton("ANLADIM", null)
                .show();
    }

    private void showSettings() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(18), dp(20), dp(12));

        TextView intro = new TextView(this);
        intro.setText("JARVIS ayarlarını buradan yönetebilirsiniz.");
        intro.setTextColor(C_MUTED);
        intro.setTextSize(13);
        intro.setPadding(0, 0, 0, dp(12));
        layout.addView(intro);

        Button ultimate = smallButton("J.A.R.V.I.S. ULTIMATE MERKEZ");
        ultimate.setOnClickListener(v -> showUltimateCenter());
        layout.addView(ultimate);

        Button permissions = smallButton("İZİNLER");
        permissions.setOnClickListener(v -> showPermissionsSettings());
        layout.addView(permissions);

        Button privacy = smallButton("GİZLİLİK VE VERİ BİLGİSİ");
        privacy.setOnClickListener(v -> showPrivacyInfo());
        layout.addView(privacy);

        Button aiTest = smallButton("YAPAY ZEKÂ BAĞLANTI TESTİ");
        aiTest.setOnClickListener(v -> showAiConnectionTest());
        layout.addView(aiTest);

        Button security = smallButton("GÜVENLİK MERKEZİ");
        security.setOnClickListener(v -> showSecurityCenter());
        layout.addView(security);

        Button personalization = smallButton("KİŞİSELLEŞTİRME");
        personalization.setOnClickListener(v -> showPersonalizationSettings());
        layout.addView(personalization);

        new AlertDialog.Builder(this)
                .setTitle("AYARLAR")
                .setView(layout)
                .setNegativeButton("KAPAT", null)
                .show();
    }


    private void showAiConnectionTest() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(16), dp(20), dp(12));

        TextView info = new TextView(this);
        info.setText("Gemini ve Groq bağlantıları ayrı ayrı kontrol edilir. Bu test sohbet geçmişine ekleme yapmaz ve telefon komutu çalıştırmaz.");
        info.setTextColor(C_MUTED);
        info.setTextSize(13);
        panel.addView(info);

        TextView result = new TextView(this);
        result.setText("Henüz test yapılmadı.");
        result.setTextColor(C_TEXT);
        result.setTextSize(14);
        result.setPadding(0, dp(16), 0, dp(12));
        panel.addView(result);

        Button run = smallButton("TESTİ BAŞLAT");
        panel.addView(run);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("YAPAY ZEKÂ BAĞLANTI TESTİ")
                .setView(panel)
                .setNegativeButton("KAPAT", null)
                .create();

        run.setOnClickListener(v -> {
            run.setEnabled(false);
            run.setText("TEST EDİLİYOR…");
            result.setText("Gemini ve Groq bağlantıları kontrol ediliyor…");

            new Thread(() -> {
                StringBuilder report = new StringBuilder();
                boolean hasGemini = BuildConfig.GEMINI_KEY != null
                        && !BuildConfig.GEMINI_KEY.trim().isEmpty();
                boolean hasGroq = BuildConfig.GROQ_KEY != null
                        && !BuildConfig.GROQ_KEY.trim().isEmpty();

                if (hasGemini) {
                    try {
                        JSONArray contents = new JSONArray().put(new JSONObject()
                                .put("role", "user")
                                .put("parts", new JSONArray().put(new JSONObject()
                                        .put("text", "Sadece TEST_OK yaz."))));
                        JSONObject response = callGemini(contents);
                        int code = lastHttpCode;
                        JSONArray candidates = response != null ? response.optJSONArray("candidates") : null;
                        JSONObject first = candidates != null && candidates.length() > 0
                                ? candidates.optJSONObject(0) : null;
                        JSONObject content = first != null ? first.optJSONObject("content") : null;
                        JSONArray parts = content != null ? content.optJSONArray("parts") : null;
                        boolean ok = false;
                        if (parts != null) {
                            for (int i = 0; i < parts.length(); i++) {
                                if (!parts.optJSONObject(i).optString("text", "").trim().isEmpty()) {
                                    ok = true;
                                    break;
                                }
                            }
                        }
                        report.append("Gemini: ").append(ok ? "BAŞARILI" : "BAŞARISIZ")
                                .append(" (HTTP ").append(code).append(")\n");
                    } catch (Exception e) {
                        report.append("Gemini: TEST HATASI\n");
                        Log.w(TAG, "Gemini bağlantı testi başarısız", e);
                    }
                } else {
                    report.append("Gemini: ANAHTAR TANIMLI DEĞİL\n");
                }

                if (hasGroq) {
                    try {
                        JSONArray messages = new JSONArray()
                                .put(new JSONObject().put("role", "system")
                                        .put("content", "Yanıtın yalnızca TEST_OK olsun."))
                                .put(new JSONObject().put("role", "user")
                                        .put("content", "Bağlantı testi."));
                        JSONObject response = callGroq(messages);
                        int code = lastHttpCode;
                        JSONArray choices = response != null ? response.optJSONArray("choices") : null;
                        JSONObject message = choices != null && choices.length() > 0
                                ? choices.optJSONObject(0).optJSONObject("message") : null;
                        boolean ok = message != null
                                && !message.optString("content", "").trim().isEmpty();
                        report.append("Groq: ").append(ok ? "BAŞARILI" : "BAŞARISIZ")
                                .append(" (HTTP ").append(code).append(")");
                    } catch (Exception e) {
                        report.append("Groq: TEST HATASI");
                        Log.w(TAG, "Groq bağlantı testi başarısız", e);
                    }
                } else {
                    report.append("Groq: ANAHTAR TANIMLI DEĞİL");
                }

                final String finalReport = report.toString();
                runOnUiThread(() -> {
                    if (destroyed) return;
                    result.setText(finalReport);
                    run.setEnabled(true);
                    run.setText("YENİDEN TEST ET");
                });
            }).start();
        });

        dialog.show();
    }

    private void showUltimateCenter() {
        final String[] items = {
                "JARVIS HAFIZASI",
                "AKILLI RUTİNLER / ÖZEL KOMUTLAR",
                "SİSTEM SAĞLIK MERKEZİ",
                "BİLDİRİM AYARLARI",
                "KOMUT GEÇMİŞİ",
                "GÜVENLİK MERKEZİ",
                "TAKVİM",
                "NAVİGASYON",
                "CANLI ÇEVİRİ",
                "KAMERA / YAPAY ZEKÂ GÖRSEL ANALİZİ",
                "PİL VE DEPOLAMA",
                "ÇOKLU GÖREV KUYRUĞU",
                "SABAH BİLGİLENDİRMESİ",
                "KOMUT OLUŞTURUCU"
        };
        new AlertDialog.Builder(this)
                .setTitle("J.A.R.V.I.S. ULTIMATE")
                .setItems(items, (dialog, which) -> {
                    switch (which) {
                        case 0: showJarvisMemory(); break;
                        case 1: showRoutineCreator(); break;
                        case 2: showDeviceDiagnostics(); break;
                        case 3:
                            try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
                            catch (Exception e) { say("Bildirim ayarları açılamadı efendim."); }
                            break;
                        case 4: showCommandHistory(); break;
                        case 5: showSecurityCenter(); break;
                        case 6:
                            try { startActivity(new Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI)); }
                            catch (Exception e) { say("Takvim uygulaması bulunamadı efendim."); }
                            break;
                        case 7: findLocation(true); break;
                        case 8: showTranslationDialog(); break;
                        case 9: takePhoto(); break;
                        case 10: showDeviceDiagnostics(); break;
                        case 11: showTaskQueue(); break;
                        case 12: showMorningBriefing(); break;
                        case 13: showRoutineCreator(); break;
                        default: break;
                    }
                })
                .setNegativeButton("KAPAT", null)
                .show();
    }

    private void showTaskQueue() {
        EditText input = new EditText(this);
        input.setHint("Her satıra bir komut yazın. Örnek:\nSaat kaç\nPil durumunu söyle\nYouTube'u aç");
        input.setTextColor(C_TEXT);
        input.setHintTextColor(C_MUTED);
        input.setMinLines(4);
        input.setGravity(Gravity.TOP | Gravity.START);
        new AlertDialog.Builder(this)
                .setTitle("ÇOKLU GÖREV KUYRUĞU")
                .setMessage("Komutlar sırayla gönderilir. Hassas işlemler yine ayrıca onay ister.")
                .setView(input)
                .setPositiveButton("KUYRUĞU BAŞLAT", (d, w) -> {
                    String raw = input.getText() == null ? "" : input.getText().toString();
                    String[] lines = raw.split("\\r?\\n");
                    taskQueue.clear();
                    for (String line : lines) {
                        String command = line.trim();
                        if (!command.isEmpty()) taskQueue.add(command);
                    }
                    taskQueueIndex = 0;
                    if (taskQueue.isEmpty()) {
                        say("Kuyrukta çalıştırılacak komut bulunmuyor efendim.");
                        return;
                    }
                    runNextQueuedTask();
                })
                .setNegativeButton("İPTAL", null)
                .show();
    }

    private void runNextQueuedTask() {
        if (taskQueueIndex >= taskQueue.size()) {
            taskQueue.clear();
            taskQueueIndex = 0;
            taskQueueRunner = null;
            say("Görev kuyruğu tamamlandı efendim.");
            return;
        }
        String command = taskQueue.get(taskQueueIndex++);
        say("Sıradaki görev: " + command);
        main.postDelayed(() -> {
            if (destroyed) return;
            submit(command);
            taskQueueRunner = () -> {
                if (destroyed) return;
                // Sonraki komut; AI yanıtı, sesli okuma veya izin/onay işlemi bitmeden gönderilmez.
                if (aiBusy || speakingNow || pendingAction != null || pendingSensitive != null
                        || queueWaitingForDialog) {
                    main.postDelayed(taskQueueRunner, 500L);
                    return;
                }
                runNextQueuedTask();
            };
            main.postDelayed(taskQueueRunner, 500L);
        }, 900L);
    }

    private void showMorningBriefing() {
        String date = new SimpleDateFormat("EEEE, d MMMM yyyy", new Locale("tr", "TR"))
                .format(new Date());
        String time = new SimpleDateFormat("HH:mm", new Locale("tr", "TR"))
                .format(new Date());
        String report = "Günaydın efendim. Bugün " + date + ", saat " + time + ". "
                + deviceStatusText()
                + " Kayıtlı not sayınız: " + notes.size() + ".";
        queueWaitingForDialog = true;
        AlertDialog briefingDialog = new AlertDialog.Builder(this)
                .setTitle("JARVIS SABAH BİLGİLENDİRMESİ")
                .setMessage(report)
                .setPositiveButton("SESLİ OKU", (d, w) -> say(report))
                .setNegativeButton("KAPAT", null)
                .create();
        briefingDialog.setOnDismissListener(dialog -> queueWaitingForDialog = false);
        briefingDialog.show();
    }

    private void showJarvisMemory() {
        Set<String> saved = new HashSet<>(prefs.getStringSet("jarvis_memory", new HashSet<>()));
        StringBuilder text = new StringBuilder();
        if (saved.isEmpty()) text.append("Henüz kaydedilmiş bir hafıza notu yok.");
        else {
            for (String item : saved) text.append("• ").append(item).append("\n");
        }
        new AlertDialog.Builder(this)
                .setTitle("JARVIS HAFIZASI")
                .setMessage(text.toString())
                .setPositiveButton("YENİ BİLGİ EKLE", (d, w) -> {
                    EditText input = new EditText(this);
                    input.setHint("Hatırlamamı istediğiniz bilgi...");
                    input.setTextColor(C_TEXT);
                    input.setHintTextColor(C_MUTED);
                    new AlertDialog.Builder(this).setTitle("Hafızaya kaydet")
                            .setView(input)
                            .setPositiveButton("KAYDET", (d2, w2) -> {
                                String value = input.getText() == null ? "" : input.getText().toString().trim();
                                if (!value.isEmpty()) {
                                    Set<String> next = new HashSet<>(prefs.getStringSet("jarvis_memory", new HashSet<>()));
                                    next.add(value);
                                    prefs.edit().putStringSet("jarvis_memory", next).apply();
                                    say("Bilgiyi cihazınızdaki JARVIS hafızasına kaydettim efendim.");
                                }
                            })
                            .setNegativeButton("İPTAL", null).show();
                })
                .setNeutralButton("HAFIZAYI TEMİZLE", (d, w) ->
                        new AlertDialog.Builder(this).setTitle("Hafıza temizlensin mi?")
                                .setMessage("Kaydedilmiş tüm hafıza notları silinecek.")
                                .setPositiveButton("SİL", (d2, w2) -> {
                                    prefs.edit().remove("jarvis_memory").apply();
                                    say("Hafıza notlarını temizledim efendim.");
                                })
                                .setNegativeButton("VAZGEÇ", null).show())
                .setNegativeButton("KAPAT", null)
                .show();
    }

    private void showRoutineCreator() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(12), dp(18), dp(4));
        EditText trigger = new EditText(this);
        trigger.setSingleLine(true);
        trigger.setHint("Tetikleyici: ör. ders modu");
        trigger.setTextColor(C_TEXT);
        trigger.setHintTextColor(C_MUTED);
        EditText action = new EditText(this);
        action.setSingleLine(true);
        action.setHint("Yapılacak komut: ör. sesi kıs");
        action.setTextColor(C_TEXT);
        action.setHintTextColor(C_MUTED);
        panel.addView(trigger);
        panel.addView(action);
        new AlertDialog.Builder(this).setTitle("YENİ AKILLI RUTİN")
                .setMessage("Bir ifade söylediğinizde JARVIS'in çalıştıracağı komutu tanımlayın.")
                .setView(panel)
                .setPositiveButton("KAYDET", (d, w) -> {
                    String key = trigger.getText() == null ? "" : trigger.getText().toString().trim();
                    String value = action.getText() == null ? "" : action.getText().toString().trim();
                    if (key.isEmpty() || value.isEmpty() || norm(key).equals(norm(value))) {
                        say("Rutin için farklı bir tetikleyici ve geçerli bir komut girin efendim.");
                        return;
                    }
                    try {
                        JSONObject routines = new JSONObject(prefs.getString("jarvis_routines", "{}"));
                        routines.put(norm(key), value);
                        prefs.edit().putString("jarvis_routines", routines.toString()).apply();
                        say("Akıllı rutini kaydettim efendim. " + key + " dediğinizde çalıştıracağım.");
                    } catch (Exception e) {
                        say("Rutin kaydedilemedi efendim.");
                    }
                })
                .setNegativeButton("İPTAL", null).show();
    }

    private boolean runCustomRoutine(String normalizedCommand) {
        try {
            JSONObject routines = new JSONObject(prefs.getString("jarvis_routines", "{}"));
            String action = routines.optString(normalizedCommand, "");
            if (action.isEmpty()) return false;
            say("Akıllı rutininizi çalıştırıyorum efendim.");
            main.post(() -> submit(action));
            return true;
        } catch (Exception e) {
            Log.w(TAG, "routine read failed", e);
            return false;
        }
    }

    private void showDeviceDiagnostics() {
        StringBuilder report = new StringBuilder(deviceStatusText());
        try {
            android.app.ActivityManager activityManager =
                    (android.app.ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            android.app.ActivityManager.MemoryInfo memory = new android.app.ActivityManager.MemoryInfo();
            if (activityManager != null) {
                activityManager.getMemoryInfo(memory);
                report.append("\nRAM: kullanılabilir ")
                        .append(android.text.format.Formatter.formatFileSize(this, memory.availMem))
                        .append(", toplam ")
                        .append(android.text.format.Formatter.formatFileSize(this, memory.totalMem))
                        .append(".");
            }
        } catch (Exception e) {
            report.append("\nRAM bilgisi alınamadı.");
        }
        new AlertDialog.Builder(this).setTitle("SİSTEM SAĞLIK MERKEZİ")
                .setMessage(report.toString())
                .setPositiveButton("YENİLE", (d, w) -> showDeviceDiagnostics())
                .setNegativeButton("KAPAT", null).show();
    }

    private void showCommandHistory() {
        StringBuilder report = new StringBuilder();
        int start = Math.max(0, history.size() - 20);
        for (int i = start; i < history.size(); i++) {
            String[] entry = history.get(i);
            if (entry == null) continue;
            for (String part : entry) {
                if (part != null && !part.trim().isEmpty()) report.append(part.trim()).append("\n");
            }
        }
        if (report.length() == 0) report.append("Bu oturumda henüz komut geçmişi yok.");
        new AlertDialog.Builder(this).setTitle("SON KOMUTLAR")
                .setMessage(report.toString())
                .setPositiveButton("KAPAT", null).show();
    }

    private void showTranslationDialog() {
        EditText input = new EditText(this);
        input.setHint("Çevrilecek metni yazın...");
        input.setTextColor(C_TEXT);
        input.setHintTextColor(C_MUTED);
        new AlertDialog.Builder(this).setTitle("CANLI ÇEVİRİ")
                .setMessage("Metni Google Çeviri'de açar. Çeviri için internet bağlantısı gerekir.")
                .setView(input)
                .setPositiveButton("ÇEVİR", (d, w) -> {
                    String value = input.getText() == null ? "" : input.getText().toString().trim();
                    if (!value.isEmpty()) {
                        openUrl("https://translate.google.com/?sl=auto&tl=en&text="
                                + Uri.encode(value) + "&op=translate");
                    }
                })
                .setNegativeButton("İPTAL", null).show();
    }

    private void showSecurityCenter() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL); panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(dp(18), dp(14), dp(18), dp(12));
        TextView orb = new TextView(this);
        orb.setText("◉"); orb.setTextColor(C_RED_SOFT); orb.setTextSize(64); orb.setGravity(Gravity.CENTER); orb.setShadowLayer(dp(18), 0, 0, C_RED);
        panel.addView(orb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(112)));
        TextView status = new TextView(this); status.setText("GÜVENLİK SİSTEMİ HAZIR"); status.setTextColor(C_TEXT); status.setTextSize(14); status.setGravity(Gravity.CENTER); status.setTypeface(Typeface.MONOSPACE, Typeface.BOLD); panel.addView(status);
        TextView detail = new TextView(this); detail.setText("Tarama yalnızca siz başlattığınızda yapılır."); detail.setTextColor(C_MUTED); detail.setTextSize(12); detail.setGravity(Gravity.CENTER); detail.setPadding(0, dp(6), 0, dp(12)); panel.addView(detail);
        android.widget.ProgressBar progress = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); progress.setMax(100); progress.setProgress(0);
        panel.addView(progress, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)));
        TextView result = new TextView(this); result.setTextColor(C_TEXT); result.setTextSize(12); result.setPadding(0, dp(12), 0, dp(8)); panel.addView(result);
        Button scan = smallButton("TARAMAYI BAŞLAT"); panel.addView(scan);
        Button protect = smallButton("GOOGLE PLAY PROTECT'İ AÇ");
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); pp.topMargin = dp(8); panel.addView(protect, pp);
        protect.setOnClickListener(v -> { try { Intent i = new Intent("com.google.android.gms.security.settings"); if (i.resolveActivity(getPackageManager()) == null) i = new Intent(Settings.ACTION_SECURITY_SETTINGS); startActivity(i); } catch (Exception e) { openPermissionSettings(Settings.ACTION_SECURITY_SETTINGS); } });
        final String[] frames = {"◉", "◎", "⦿", "◉"}; final int[] frame = {0}; final int[] pct = {0}; final boolean[] running = {false};
        final Runnable animation = new Runnable() { @Override public void run() { if (!running[0]) return; frame[0] = (frame[0] + 1) % frames.length; orb.setText(frames[frame[0]]); if (pct[0] < 90) pct[0] = Math.min(90, pct[0] + 3); progress.setProgress(pct[0]); status.setText("TARAMA SÜRÜYOR  " + pct[0] + "%"); main.postDelayed(this, 110); } };
        scan.setOnClickListener(v -> {
            if (running[0]) return; running[0] = true; pct[0] = 0; result.setText(""); scan.setEnabled(false); detail.setText("Yüklü ve başlatılabilir uygulamalar inceleniyor..."); main.post(animation);
            new Thread(() -> {
                int appCount = 0; int permissionAttention = 0; StringBuilder names = new StringBuilder();
                try {
                    Intent launcher = new Intent(Intent.ACTION_MAIN, null); launcher.addCategory(Intent.CATEGORY_LAUNCHER);
                    List<ResolveInfo> apps = getPackageManager().queryIntentActivities(launcher, 0); Set<String> seen = new HashSet<>();
                    for (ResolveInfo info : apps) {
                        if (info.activityInfo == null || info.activityInfo.packageName == null) continue;
                        String pkg = info.activityInfo.packageName; if (!seen.add(pkg)) continue; appCount++;
                        try {
                            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(pkg, PackageManager.GET_PERMISSIONS);
                            String[] requested = pi.requestedPermissions; boolean sensitive = false;
                            if (requested != null) for (String permission : requested) {
                                if (Manifest.permission.RECORD_AUDIO.equals(permission) || Manifest.permission.CAMERA.equals(permission) || Manifest.permission.ACCESS_FINE_LOCATION.equals(permission) || Manifest.permission.ACCESS_COARSE_LOCATION.equals(permission) || Manifest.permission.READ_CONTACTS.equals(permission) || Manifest.permission.READ_SMS.equals(permission) || Manifest.permission.SEND_SMS.equals(permission)) { sensitive = true; break; }
                            }
                            if (sensitive) { permissionAttention++; if (names.length() < 420) { CharSequence label = info.loadLabel(getPackageManager()); names.append("• ").append(label == null ? pkg : label.toString()).append("\n"); } }
                        } catch (Exception ignored) { }
                    }
                } catch (Exception e) { Log.e(TAG, "Security inventory failed", e); }
                final int total = appCount; final int attention = permissionAttention; final String appNames = names.toString();
                main.post(() -> {
                    running[0] = false; main.removeCallbacks(animation); pct[0] = 100; progress.setProgress(100); orb.setText("◉"); status.setText("KONTROL TAMAMLANDI  100%"); detail.setText("İncelenen başlatılabilir uygulama: " + total);
                    String report = "Uygulama envanteri: " + total + "\nİncelenmesi faydalı izinler isteyen uygulama: " + attention + "\n\nBu izinler tek başına zararlı yazılım kanıtı değildir. JARVIS uygulamaların dosyalarını veya kodlarını virüs imzalarına karşı taramaz." + (appNames.isEmpty() ? "" : "\n\nİzin isteği bulunan uygulamalardan bazıları:\n" + appNames) + "\nCihazın zararlı yazılım taraması için Google Play Protect kullanın.";
                    result.setText(report); scan.setEnabled(true);
                });
            }).start();
        });
        new AlertDialog.Builder(this).setTitle("JARVIS GÜVENLİK MERKEZİ").setView(panel).setPositiveButton("KAPAT", (d, w) -> { running[0] = false; main.removeCallbacks(animation); }).show();
    }
    private void showPermissionsSettings() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(12), dp(16), dp(12));

        TextView info = new TextView(this);
        info.setText("JARVIS'in kullanacağınız özellikleri için gereken izinleri buradan verebilirsiniz. İstemediğiniz izinleri vermek zorunda değilsiniz.");
        info.setTextColor(C_MUTED);
        info.setTextSize(12);
        info.setPadding(0, 0, 0, dp(12));
        layout.addView(info);

        addPermissionRow(layout, "Mikrofon", "Sesli komutları dinlemek için",
                hasPermissions(Manifest.permission.RECORD_AUDIO),
                () -> requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC));

        addPermissionRow(layout, "Kamera", "Fotoğraf çekme özelliği için",
                hasPermissions(Manifest.permission.CAMERA),
                () -> requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM));

        addPermissionRow(layout, "Konum", "Konum ve harita komutları için",
                hasPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                () -> requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION));

        addPermissionRow(layout, "Rehber ve arama", "Kişi bulma ve arama komutları için",
                hasPermissions(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE),
                () -> requestPermissions(new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE}, REQ_CALL));

        addPermissionRow(layout, "Takvim", "Takvim etkinliklerini okuyabilmek için",
                hasPermissions(Manifest.permission.READ_CALENDAR),
                () -> requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, REQ_CAL));

        if (Build.VERSION.SDK_INT >= 33) {
            addPermissionRow(layout, "Bildirim gönderme", "JARVIS bildirimleri için",
                    hasPermissions(Manifest.permission.POST_NOTIFICATIONS),
                    () -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF));
        } else {
            addPermissionRow(layout, "Bildirim gönderme", "Bu Android sürümünde ayrıca izin gerekmiyor",
                    true, () -> { });
        }

        addPermissionRow(layout, "Bildirim erişimi", "Bildirimleri okuyabilmek için özel erişim",
                isNotificationAccessEnabled(),
                () -> openPermissionSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));

        addPermissionRow(layout, "Erişilebilirlik erişimi", "Ekrandaki öğelerle işlem yapabilmek için özel erişim",
                isAccessibilityEnabled(),
                () -> openPermissionSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS));

        Button appSettings = smallButton("UYGULAMA İZİN AYARLARINI AÇ");
        appSettings.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });
        layout.addView(appSettings);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        new AlertDialog.Builder(this)
                .setTitle("İZİNLER")
                .setView(scroll)
                .setPositiveButton("TAMAM", null)
                .show();
    }

    private void addPermissionRow(LinearLayout parent, String title, String description,
                                  boolean granted, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(10), dp(9), dp(10), dp(9));

        GradientDrawable background = new GradientDrawable();
        background.setColor(C_CARD);
        background.setCornerRadius(dp(10));
        row.setBackground(background);

        TextView name = new TextView(this);
        name.setText(title);
        name.setTextColor(C_TEXT);
        name.setTextSize(14);
        name.setTypeface(null, Typeface.BOLD);
        row.addView(name);

        TextView detail = new TextView(this);
        detail.setText(description);
        detail.setTextColor(C_MUTED);
        detail.setTextSize(11);
        row.addView(detail);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setOrientation(LinearLayout.HORIZONTAL);

        TextView status = new TextView(this);
        status.setText(granted ? "İzin verildi" : "İzin gerekli");
        status.setTextColor(granted ? 0xFF79E8B0 : C_RED_SOFT);
        status.setTextSize(12);
        bottom.addView(status, new LinearLayout.LayoutParams(0, dp(40), 1));

        Button button = smallButton(granted ? "AYARLA" : "İZİN VER");
        button.setOnClickListener(v -> action.run());
        bottom.addView(button);
        row.addView(bottom);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(8);
        parent.addView(row, params);
    }

    private boolean hasPermissions(String... permissions) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        for (String permission : permissions) {
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) return false;
        }
        return true;
    }

    private boolean isNotificationAccessEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.contains(getPackageName());
    }

    private boolean isAccessibilityEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled != null && enabled.contains(getPackageName());
    }

    private void openPermissionSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            Toast.makeText(this, "Ayar ekranı açılamadı.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showPersonalizationSettings() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(16), dp(20), dp(10));

        TextView info = new TextView(this);
        info.setText("JARVIS'in görünümünü ve konuşma sesini değiştirin.");
        info.setTextColor(C_MUTED);
        info.setTextSize(12);
        info.setPadding(0, 0, 0, dp(12));
        layout.addView(info);

        Button themeButton = smallButton("ARAYÜZ RENGİNİ DEĞİŞTİR");
        themeButton.setOnClickListener(v -> showThemePicker());
        layout.addView(themeButton);

        Button voiceButton = smallButton("JARVIS SESİNİ DEĞİŞTİR");
        voiceButton.setOnClickListener(v -> showVoicePicker());
        layout.addView(voiceButton);

        final CheckBox proactive = new CheckBox(this);
        proactive.setText("Nöbet modu");
        proactive.setTextColor(C_TEXT);
        proactive.setButtonTintList(ColorStateList.valueOf(C_RED_SOFT));
        proactive.setChecked(proactiveOn);
        layout.addView(proactive);

        new AlertDialog.Builder(this)
                .setTitle("KİŞİSELLEŞTİRME")
                .setView(layout)
                .setPositiveButton("KAYDET", (dialog, which) -> {
                    prefs.edit().putBoolean("voice", true).putBoolean("wake", false).apply();
                    wakeOn = false;

                    boolean newProactive = proactive.isChecked();
                    if (newProactive != proactiveOn) setProactive(newProactive);
                    syncJarvisService();

                    stopListening();
                })
                .setNegativeButton("KAPAT", null)
                .show();
    }

    /**
     * Gerçek OpenGL ES 1.x sahnesi. Karakter perspektifli 3B geometriyle çizilir;
     * parçalar derinlik tamponu, yüzey normalleri ve ışıklandırma kullanır.
     */
    /**
     * Yuvarlatılmış, ışıklandırılmış 3B android sahnesi.
     * Bu yerel prosedürel modeldir; gerçek rig'li karakter modelleri daha sonra
     * GLB/GLTF varlıklarıyla değiştirilebilir.
     */
    private class ReactorView extends GLSurfaceView implements GLSurfaceView.Renderer {
        private volatile int state = 0;
        private volatile String activeTheme = "red";
        private volatile long startedAt = System.currentTimeMillis();
        private float rotation = 0f;
        private FloatBuffer sphereVertices;
        private FloatBuffer sphereNormals;
        private int sphereVertexCount;
        private FloatBuffer cubeVertices;
        private FloatBuffer cubeNormals;
        private int cubeVertexCount;
        private final float[] mat = new float[4];
        private int glow = 0xFFFF3448;
        private float pulse = 0f;

        ReactorView(Activity context) {
            super(context);
            setEGLContextClientVersion(1);
            setEGLConfigChooser(8, 8, 8, 8, 16, 0);
            getHolder().setFormat(android.graphics.PixelFormat.TRANSLUCENT);
            setZOrderMediaOverlay(true);
            setRenderer(this);
            setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
            setPreserveEGLContextOnPause(true);
        }

        public void setState(int value) { state = value; }

        @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
            gl.glClearColor(0f, 0f, 0f, 0f);
            gl.glEnable(GL10.GL_DEPTH_TEST);
            gl.glDepthFunc(GL10.GL_LEQUAL);
            gl.glEnable(GL10.GL_BLEND);
            gl.glBlendFunc(GL10.GL_SRC_ALPHA, GL10.GL_ONE_MINUS_SRC_ALPHA);
            gl.glEnable(GL10.GL_CULL_FACE);
            gl.glCullFace(GL10.GL_BACK);
            gl.glEnable(GL10.GL_LIGHTING);
            gl.glEnable(GL10.GL_LIGHT0);
            gl.glShadeModel(GL10.GL_SMOOTH);
            gl.glEnableClientState(GL10.GL_VERTEX_ARRAY);
            gl.glEnableClientState(GL10.GL_NORMAL_ARRAY);
            buildSphereMesh();
            buildCubeMesh();
            float[] ambient = {0.24f, 0.27f, 0.34f, 1f};
            float[] diffuse = {0.92f, 0.95f, 1f, 1f};
            float[] position = {-3f, 5f, 7f, 1f};
            gl.glLightfv(GL10.GL_LIGHT0, GL10.GL_AMBIENT, ambient, 0);
            gl.glLightfv(GL10.GL_LIGHT0, GL10.GL_DIFFUSE, diffuse, 0);
            gl.glLightfv(GL10.GL_LIGHT0, GL10.GL_POSITION, position, 0);
        }

        private void buildSphereMesh() {
            final int stacks = 18;
            final int slices = 24;
            float[] vertices = new float[stacks * slices * 6 * 3];
            float[] normals = new float[vertices.length];
            int p = 0;
            for (int i = 0; i < stacks; i++) {
                double phi0 = Math.PI * i / stacks;
                double phi1 = Math.PI * (i + 1) / stacks;
                for (int j = 0; j < slices; j++) {
                    double theta0 = 2.0 * Math.PI * j / slices;
                    double theta1 = 2.0 * Math.PI * (j + 1) / slices;
                    // Dışa bakan üçgen sırası: ön yüzler culling ile korunur.
                    p = putSphereVertex(vertices, normals, p, phi0, theta0);
                    p = putSphereVertex(vertices, normals, p, phi1, theta1);
                    p = putSphereVertex(vertices, normals, p, phi1, theta0);
                    p = putSphereVertex(vertices, normals, p, phi0, theta0);
                    p = putSphereVertex(vertices, normals, p, phi0, theta1);
                    p = putSphereVertex(vertices, normals, p, phi1, theta1);
                }
            }
            sphereVertexCount = p / 3;
            ByteBuffer vb = ByteBuffer.allocateDirect(p * 4).order(ByteOrder.nativeOrder());
            sphereVertices = vb.asFloatBuffer();
            sphereVertices.put(vertices, 0, p).position(0);
            ByteBuffer nb = ByteBuffer.allocateDirect(p * 4).order(ByteOrder.nativeOrder());
            sphereNormals = nb.asFloatBuffer();
            sphereNormals.put(normals, 0, p).position(0);
        }

        private void buildCubeMesh() {
            float[] v = {
                -1,-1,1,  1,-1,1,  1,1,1,  -1,-1,1,  1,1,1,  -1,1,1,
                 1,-1,-1, -1,-1,-1, -1,1,-1,  1,-1,-1, -1,1,-1,  1,1,-1,
                -1,-1,-1, -1,-1,1, -1,1,1, -1,-1,-1, -1,1,1, -1,1,-1,
                 1,-1,1,  1,-1,-1, 1,1,-1,  1,-1,1,  1,1,-1, 1,1,1,
                -1,1,1,  1,1,1,  1,1,-1, -1,1,1,  1,1,-1, -1,1,-1,
                -1,-1,-1, 1,-1,-1, 1,-1,1, -1,-1,-1, 1,-1,1, -1,-1,1
            };
            float[] n = new float[v.length];
            for (int face = 0; face < 6; face++) {
                float nx = face == 2 ? -1f : face == 3 ? 1f : 0f;
                float ny = face == 4 ? 1f : face == 5 ? -1f : 0f;
                float nz = face == 0 ? 1f : face == 1 ? -1f : 0f;
                for (int i = 0; i < 18; i += 3) {
                    int p = face * 18 + i;
                    n[p] = nx; n[p + 1] = ny; n[p + 2] = nz;
                }
            }
            cubeVertexCount = v.length / 3;
            ByteBuffer vb = ByteBuffer.allocateDirect(v.length * 4).order(ByteOrder.nativeOrder());
            cubeVertices = vb.asFloatBuffer();
            cubeVertices.put(v).position(0);
            ByteBuffer nb = ByteBuffer.allocateDirect(n.length * 4).order(ByteOrder.nativeOrder());
            cubeNormals = nb.asFloatBuffer();
            cubeNormals.put(n).position(0);
        }

        private void armorBox(GL10 gl, float x, float y, float z,
                              float sx, float sy, float sz,
                              float r, float g, float b) {
            gl.glPushMatrix();
            gl.glTranslatef(x, y, z);
            gl.glScalef(sx, sy, sz);
            setMetal(gl, r, g, b);
            cubeVertices.position(0);
            cubeNormals.position(0);
            gl.glVertexPointer(3, GL10.GL_FLOAT, 0, cubeVertices);
            gl.glNormalPointer(GL10.GL_FLOAT, 0, cubeNormals);
            gl.glDrawArrays(GL10.GL_TRIANGLES, 0, cubeVertexCount);
            gl.glPopMatrix();
        }

        private int putSphereVertex(float[] vertices, float[] normals, int p,
                                   double phi, double theta) {
            float x = (float)(Math.sin(phi) * Math.cos(theta));
            float y = (float)Math.cos(phi);
            float z = (float)(Math.sin(phi) * Math.sin(theta));
            vertices[p] = x; normals[p++] = x;
            vertices[p] = y; normals[p++] = y;
            vertices[p] = z; normals[p++] = z;
            return p;
        }

        @Override public void onSurfaceChanged(GL10 gl, int width, int height) {
            int safeHeight = Math.max(1, height);
            gl.glViewport(0, 0, width, safeHeight);
            gl.glMatrixMode(GL10.GL_PROJECTION);
            gl.glLoadIdentity();
            GLU.gluPerspective(gl, 38f, (float)width / safeHeight, 1f, 80f);
            gl.glMatrixMode(GL10.GL_MODELVIEW);
        }

        @Override public void onDrawFrame(GL10 gl) {
            String theme = prefs == null ? "red" : prefs.getString("theme", "red");
            activeTheme = theme;
            glow = themeColor(theme);
            long elapsed = System.currentTimeMillis() - startedAt;
            pulse = (float)Math.sin(elapsed / (state == 1 ? 145.0 : 420.0));
            // Sahnenin zemini de arayüzün aktif tema arka planını kullanır.
            // Böylece animasyon alanında sabit siyah bir dikdörtgen görünmez.
            int bg = C_BG;
            gl.glClearColor(
                    ((bg >> 16) & 0xFF) / 255f,
                    ((bg >> 8) & 0xFF) / 255f,
                    (bg & 0xFF) / 255f,
                    1f
            );
            gl.glClear(GL10.GL_COLOR_BUFFER_BIT | GL10.GL_DEPTH_BUFFER_BIT);
            gl.glMatrixMode(GL10.GL_MODELVIEW);
            gl.glLoadIdentity();
            gl.glTranslatef(0f, 0f, -8.2f);
            gl.glRotatef(-17f, 1f, 0f, 0f);
            gl.glRotatef((elapsed % 60000L) * 0.0018f, 0f, 1f, 0f);
            drawReactor(gl, elapsed);
        }

        // Büyük, çok katmanlı ve 3B holografik enerji reaktörü.
        // Her tema kendi hareket karakterini kullanır; renk SharedPreferences'tan canlı okunur.
        private void drawReactor(GL10 gl, long elapsed) {
            gl.glDisable(GL10.GL_LIGHTING);
            gl.glDisable(GL10.GL_CULL_FACE);
            gl.glEnable(GL10.GL_BLEND);
            gl.glBlendFunc(GL10.GL_SRC_ALPHA, GL10.GL_ONE);
            gl.glDepthMask(false);

            float cr = ((glow >> 16) & 255) / 255f;
            float cg = ((glow >> 8) & 255) / 255f;
            float cb = (glow & 255) / 255f;
            boolean redMode = "red".equals(activeTheme);
            boolean blueMode = "blue".equals(activeTheme);
            boolean greenMode = "green".equals(activeTheme);
            boolean whiteMode = "white".equals(activeTheme);
            boolean blackMode = "black".equals(activeTheme);
            float speed = redMode ? 1.75f : greenMode ? 0.72f : blackMode ? 0.48f : 1.0f;
            float t = elapsed * 0.001f * speed;
            float beat = 0.5f + 0.5f * (float)Math.sin(t * (redMode ? 4.8f : 2.0f));
            float breathe = 1f + 0.035f * (float)Math.sin(t * (whiteMode ? 1.2f : 2.1f));

            // Arka plan parçacıkları kaldırıldı; yalnızca reaktör görünür.

            gl.glPushMatrix();
            // Levitasyon ve kamera açısı reaktöre hacim kazandırır.
            float bob = (float)Math.sin(t * 0.8f) * 0.045f;
            gl.glTranslatef(0f, bob, 0f);
            gl.glScalef(1.30f, 1.30f, 1.30f);
            gl.glRotatef(-18f, 1f, 0f, 0f);
            gl.glRotatef(t * (blackMode ? -10f : 13f), 0f, 1f, 0f);

            // Dış enerji çemberleri: farklı düzlemlerde dönen üç boyutlu halkalar.
            drawReactorRing(gl, 1.62f, 0.60f, 8f, -t * 13f, 0.30f, 112, cr, cg, cb);
            drawReactorRing(gl, 1.43f, 0.68f, -22f, t * (redMode ? 74f : 31f), 0.62f, 112, cr, cg, cb);
            drawReactorRing(gl, 1.22f, 0.76f, 31f, -t * (greenMode ? 88f : 24f), 0.72f, 96, cr, cg, cb);
            drawReactorRing(gl, 0.98f, 0.82f, 4f, t * (whiteMode ? 18f : 43f), 0.88f, 96,
                    Math.min(1f, cr + 0.12f), Math.min(1f, cg + 0.12f), Math.min(1f, cb + 0.12f));

            // İçteki ince teknik halkalar ve merkez bağlantıları.
            drawReactorRing(gl, 0.73f * breathe, 0.90f, 58f, -t * 58f, 0.95f, 80, cr, cg, cb);
            drawReactorRing(gl, 0.56f * breathe, 1.0f, -12f, t * 67f, 0.72f, 72, cr, cg, cb);

            // Merkez enerji çekirdeği: nokta ağı küre ve parlayan iç katman.
            float core = (redMode ? 0.24f : 0.205f) * (1f + beat * 0.10f);
            drawHoloSphere(gl, core, glow, t * 42f, 16, 24);
            drawHoloSphere(gl, core * 0.58f, 0xFFFFFFFF, -t * 58f, 10, 16);

            // Her moda özel hareket: Ultron'da darbe, taramada radar, beyazda genişleme,
            // gölgede ters akış; JARVIS'te dengeli veri akışı.
            if (greenMode) {
                float scanAngle = (elapsed % 2600L) * (360f / 2600f);
                gl.glPushMatrix();
                gl.glRotatef(scanAngle, 0f, 0f, 1f);
                float[] scan = {0f, 0f, 0.10f, 1.48f, 0f, 0.10f};
                gl.glColor4f(cr, cg, cb, 0.92f);
                gl.glLineWidth(2.4f);
                drawLines(gl, scan, GL10.GL_LINES, 2);
                gl.glPopMatrix();
            } else if (redMode) {
                float burst = 1.02f + beat * 0.28f;
                drawReactorRing(gl, burst, 0.74f, 0f, t * 115f, 0.90f, 72, cr, cg, cb);
                float[] spikes = new float[24 * 6];
                for (int i = 0; i < 24; i++) {
                    double a = Math.PI * 2 * i / 24.0 + t * 0.7;
                    int p = i * 6;
                    spikes[p] = (float)Math.cos(a) * 0.62f;
                    spikes[p + 1] = (float)Math.sin(a) * 0.62f;
                    spikes[p + 2] = 0.02f;
                    spikes[p + 3] = (float)Math.cos(a) * (1.0f + beat * 0.30f);
                    spikes[p + 4] = (float)Math.sin(a) * (1.0f + beat * 0.30f);
                    spikes[p + 5] = 0.02f;
                }
                gl.glColor4f(cr, cg * 0.55f, cb * 0.55f, 0.78f);
                gl.glLineWidth(1.4f);
                drawLines(gl, spikes, GL10.GL_LINES, 48);
            } else if (whiteMode) {
                float expansion = 1.0f + 0.12f * (float)Math.sin(t * 1.15f);
                drawReactorRing(gl, 1.78f * expansion, 0.52f, 18f, -t * 8f, 0.48f, 128,
                        1f, 1f, 1f);
            } else if (blackMode) {
                drawReactorRing(gl, 1.05f + beat * 0.22f, 0.78f, 74f, -t * 96f, 0.54f, 88,
                        cr * 0.72f, cg * 0.72f, cb * 0.72f);
            } else {
                // JARVIS: çekirdeğe bağlanan sakin, senkronize veri ışınları.
                float[] links = new float[16 * 6];
                for (int i = 0; i < 16; i++) {
                    double a = Math.PI * 2 * i / 16.0 + t * 0.35;
                    int p = i * 6;
                    links[p] = (float)Math.cos(a) * 0.48f;
                    links[p + 1] = (float)Math.sin(a) * 0.48f;
                    links[p + 2] = 0f;
                    links[p + 3] = (float)Math.cos(a) * 1.18f;
                    links[p + 4] = (float)Math.sin(a) * 1.18f;
                    links[p + 5] = 0f;
                }
                gl.glColor4f(cr, cg, cb, 0.52f);
                gl.glLineWidth(1.1f);
                drawLines(gl, links, GL10.GL_LINES, 32);
            }

            // Eşit aralıklı düğümler; dış halkaya ince çizgilerle bağlanır.
            float[] nodes = new float[32 * 3];
            float[] spokes = new float[32 * 6];
            for (int i = 0; i < 32; i++) {
                double a = Math.PI * 2 * i / 32.0 + t * (greenMode ? 0.24 : 0.12);
                float x = (float)Math.cos(a);
                float y = (float)Math.sin(a) * 0.72f;
                nodes[i * 3] = x * 1.43f;
                nodes[i * 3 + 1] = y * 1.43f;
                nodes[i * 3 + 2] = 0.035f;
                int p = i * 6;
                spokes[p] = x * 0.74f;
                spokes[p + 1] = y * 0.74f;
                spokes[p + 2] = 0f;
                spokes[p + 3] = x * 1.43f;
                spokes[p + 4] = y * 1.43f;
                spokes[p + 5] = 0.035f;
            }
            gl.glColor4f(cr, cg, cb, 0.34f);
            gl.glLineWidth(0.8f);
            drawLines(gl, spokes, GL10.GL_LINES, 64);
            gl.glColor4f(1f, 1f, 1f, 0.86f);
            gl.glPointSize(3.4f);
            drawLines(gl, nodes, GL10.GL_POINTS, 32);

            gl.glPopMatrix();
            gl.glDepthMask(true);
            gl.glEnable(GL10.GL_CULL_FACE);
            gl.glEnable(GL10.GL_LIGHTING);
            gl.glBlendFunc(GL10.GL_SRC_ALPHA, GL10.GL_ONE_MINUS_SRC_ALPHA);
        }

        private void drawReactorRing(GL10 gl, float radius, float yScale, float tilt,
                                     float spin, float alpha, int count,
                                     float r, float g, float b) {
            gl.glPushMatrix();
            gl.glRotatef(tilt, 1f, 0f, 0f);
            gl.glRotatef(spin, 0f, 1f, 0f);
            float[] ring = new float[count * 3];
            float[] dots = new float[count * 3];
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2.0 * i / count;
                float x = (float)Math.cos(a) * radius;
                float y = (float)Math.sin(a) * radius * yScale;
                float z = (float)Math.sin(a * 2.0) * 0.025f;
                ring[i * 3] = x;
                ring[i * 3 + 1] = y;
                ring[i * 3 + 2] = z;
                dots[i * 3] = x;
                dots[i * 3 + 1] = y;
                dots[i * 3 + 2] = z + 0.012f;
            }
            gl.glColor4f(r, g, b, alpha);
            gl.glLineWidth(1.35f);
            drawLines(gl, ring, GL10.GL_LINE_LOOP, count);
            gl.glColor4f(Math.min(1f, r + 0.24f), Math.min(1f, g + 0.24f),
                    Math.min(1f, b + 0.24f), Math.min(1f, alpha + 0.12f));
            gl.glPointSize(2.1f);
            drawLines(gl, dots, GL10.GL_POINTS, count);
            gl.glPopMatrix();
        }

        // Nokta-çizgi ağıyla oluşturulmuş, sürekli hareket eden holografik Güneş Sistemi.
        private void drawSolarSystem(GL10 gl, long elapsed) {
            gl.glDisable(GL10.GL_LIGHTING);
            gl.glDisable(GL10.GL_CULL_FACE);
            gl.glEnable(GL10.GL_BLEND);
            gl.glBlendFunc(GL10.GL_SRC_ALPHA, GL10.GL_ONE_MINUS_SRC_ALPHA);

            // Derinlik hissi veren sabit yıldız noktaları.
            float[] stars = new float[150 * 3];
            for (int i = 0; i < 150; i++) {
                double a = i * 2.399963229728653;
                double z = ((i * 37) % 101) / 100.0;
                double radius = 3.0 + ((i * 17) % 90) / 100.0;
                stars[i * 3] = (float)(Math.cos(a) * radius);
                stars[i * 3 + 1] = (float)((z - 0.5) * 4.8);
                stars[i * 3 + 2] = (float)(Math.sin(a) * radius * 0.55);
            }
            gl.glColor4f(0.40f, 0.62f, 0.90f, 0.52f);
            gl.glPointSize(2f);
            drawLines(gl, stars, GL10.GL_POINTS, 150);

            // Güneş çevresindeki ince, kesintisiz yörünge çizgileri.
            float[] orbitRadii = {0.48f, 0.72f, 0.99f, 1.29f, 1.68f, 2.06f};
            for (int i = 0; i < orbitRadii.length; i++) {
                float[] orbit = new float[96 * 3];
                for (int p = 0; p < 96; p++) {
                    double a = Math.PI * 2.0 * p / 96.0;
                    orbit[p * 3] = (float)Math.cos(a) * orbitRadii[i];
                    orbit[p * 3 + 1] = 0f;
                    orbit[p * 3 + 2] = (float)Math.sin(a) * orbitRadii[i] * 0.58f;
                }
                gl.glColor4f(0.24f, 0.58f, 0.88f, 0.32f);
                gl.glLineWidth(1f);
                drawLines(gl, orbit, GL10.GL_LINE_LOOP, 96);
            }

            // Güneş: yoğun altın renkli düğümler ve onları birleştiren ağ.
            gl.glPushMatrix();
            float sunPulse = 1f + (float)Math.sin(elapsed / 430.0) * 0.045f;
            gl.glScalef(sunPulse, sunPulse, sunPulse);
            drawHoloSphere(gl, 0.235f, 0xFFFFB43B, elapsed * 0.018f, 12, 18);
            gl.glPopMatrix();

            int[] colors = {0xFFB9A18A, 0xFFE4B66A, 0xFF55B9FF, 0xFFFF765A, 0xFFD8B28B, 0xFFE6D5B5};
            float[] sizes = {0.045f, 0.067f, 0.078f, 0.060f, 0.155f, 0.128f};
            float[] speeds = {1.25f, 0.92f, 0.70f, 0.52f, 0.23f, 0.17f};
            for (int i = 0; i < orbitRadii.length; i++) {
                double angle = elapsed * 0.00022 * speeds[i] + i * 1.17;
                float x = (float)Math.cos(angle) * orbitRadii[i];
                float z = (float)Math.sin(angle) * orbitRadii[i] * 0.58f;
                float y = (float)Math.sin(angle * 0.7 + i) * 0.035f;
                gl.glPushMatrix();
                gl.glTranslatef(x, y, z);
                float spin = (elapsed * speeds[i] * 0.025f) % 360f;
                drawHoloSphere(gl, sizes[i], colors[i], spin, 7, 11);
                // Gezegenin arkasında kısa bir veri izi.
                gl.glColor4f(((colors[i] >> 16) & 255) / 255f,
                        ((colors[i] >> 8) & 255) / 255f,
                        (colors[i] & 255) / 255f, 0.48f);
                float[] trail = {-0.10f, 0f, -0.025f, -0.22f, 0f, -0.055f};
                gl.glLineWidth(1.2f);
                drawLines(gl, trail, GL10.GL_LINES, 2);
                gl.glPopMatrix();
            }

            // Güneşten dış yörüngelere uzanan çok ince veri bağlantıları.
            float[] links = {
                0f, 0f, 0f, 0.48f, 0f, 0f,
                0f, 0f, 0f, -0.72f, 0f, 0f,
                0f, 0f, 0f, 0f, 0f, 0.99f,
                0f, 0f, 0f, 0f, 0f, -1.29f
            };
            gl.glColor4f(0.30f, 0.68f, 1f, 0.16f);
            drawLines(gl, links, GL10.GL_LINES, 8);
            gl.glEnable(GL10.GL_CULL_FACE);
            gl.glEnable(GL10.GL_LIGHTING);
        }

        // Küresel yüzey, yalnızca parlak düğümler ve bağlantı çizgilerinden oluşur.
        private void drawHoloSphere(GL10 gl, float radius, int color, float spin,
                                   int latitudeCount, int longitudeCount) {
            gl.glPushMatrix();
            gl.glRotatef(spin, 0f, 1f, 0f);
            float red = ((color >> 16) & 255) / 255f;
            float green = ((color >> 8) & 255) / 255f;
            float blue = (color & 255) / 255f;
            float[] points = new float[(latitudeCount + 1) * longitudeCount * 3];
            int index = 0;
            for (int lat = 0; lat <= latitudeCount; lat++) {
                double phi = Math.PI * lat / latitudeCount;
                for (int lon = 0; lon < longitudeCount; lon++) {
                    double theta = Math.PI * 2.0 * lon / longitudeCount;
                    points[index++] = (float)(Math.sin(phi) * Math.cos(theta)) * radius;
                    points[index++] = (float)Math.cos(phi) * radius;
                    points[index++] = (float)(Math.sin(phi) * Math.sin(theta)) * radius;
                }
            }
            float[] edges = new float[latitudeCount * longitudeCount * 6 + (latitudeCount + 1) * longitudeCount * 6];
            int e = 0;
            for (int lat = 0; lat <= latitudeCount; lat++) {
                for (int lon = 0; lon < longitudeCount; lon++) {
                    int a = (lat * longitudeCount + lon) * 3;
                    int b = (lat * longitudeCount + (lon + 1) % longitudeCount) * 3;
                    edges[e++] = points[a]; edges[e++] = points[a + 1]; edges[e++] = points[a + 2];
                    edges[e++] = points[b]; edges[e++] = points[b + 1]; edges[e++] = points[b + 2];
                    if (lat < latitudeCount) {
                        int c = ((lat + 1) * longitudeCount + lon) * 3;
                        edges[e++] = points[a]; edges[e++] = points[a + 1]; edges[e++] = points[a + 2];
                        edges[e++] = points[c]; edges[e++] = points[c + 1]; edges[e++] = points[c + 2];
                    }
                }
            }
            gl.glColor4f(red, green, blue, 0.78f);
            gl.glLineWidth(1f);
            drawLines(gl, edges, GL10.GL_LINES, e / 3);
            gl.glColor4f(Math.min(1f, red + 0.22f), Math.min(1f, green + 0.22f),
                    Math.min(1f, blue + 0.22f), 0.98f);
            gl.glPointSize(radius > 0.1f ? 3f : 2.4f);
            drawLines(gl, points, GL10.GL_POINTS, points.length / 3);
            gl.glPopMatrix();
        }

        private int themeColor(String theme) {
            if ("blue".equals(theme)) return 0xFF55B8FF;
            if ("purple".equals(theme)) return 0xFFB77BFF;
            if ("green".equals(theme)) return 0xFF54E69A;
            if ("cyan".equals(theme)) return 0xFF51F0F4;
            if ("orange".equals(theme)) return 0xFFFF9A43;
            if ("gold".equals(theme)) return 0xFFFFD36A;
            if ("pink".equals(theme)) return 0xFFFF83C4;
            if ("white".equals(theme)) return 0xFFEAF3FF;
            if ("black".equals(theme)) return 0xFF7895C7;
            return 0xFFFF3448;
        }

        private void setMetal(GL10 gl, float r, float g, float b) {
            gl.glEnable(GL10.GL_LIGHTING);
            // Koyu metal yerine seçili karakter rengini taşıyan yarı saydam
            // hologram malzemesi. Her zırh parçası aynı spektruma bağlanır.
            float tr = ((glow >> 16) & 255) / 255f;
            float tg = ((glow >> 8) & 255) / 255f;
            float tb = (glow & 255) / 255f;
            mat[0] = r * 0.28f + tr * 0.72f;
            mat[1] = g * 0.28f + tg * 0.72f;
            mat[2] = b * 0.28f + tb * 0.72f;
            mat[3] = 0.43f;
            gl.glMaterialfv(GL10.GL_FRONT_AND_BACK, GL10.GL_AMBIENT_AND_DIFFUSE, mat, 0);
            float[] specular = {0.82f, 0.92f, 1f, 0.72f};
            float[] emission = {tr * 0.20f, tg * 0.20f, tb * 0.20f, 0.43f};
            gl.glMaterialfv(GL10.GL_FRONT_AND_BACK, GL10.GL_SPECULAR, specular, 0);
            gl.glMaterialfv(GL10.GL_FRONT_AND_BACK, GL10.GL_EMISSION, emission, 0);
            gl.glMaterialf(GL10.GL_FRONT_AND_BACK, GL10.GL_SHININESS, 92f);
        }

        private void ellipsoid(GL10 gl, float x, float y, float z,
                               float sx, float sy, float sz,
                               float r, float g, float b) {
            gl.glPushMatrix();
            gl.glTranslatef(x, y, z);
            gl.glScalef(sx, sy, sz);
            setMetal(gl, r, g, b);
            sphereVertices.position(0);
            sphereNormals.position(0);
            gl.glVertexPointer(3, GL10.GL_FLOAT, 0, sphereVertices);
            gl.glNormalPointer(GL10.GL_FLOAT, 0, sphereNormals);
            gl.glDrawArrays(GL10.GL_TRIANGLES, 0, sphereVertexCount);
            gl.glPopMatrix();
        }

        private void glowOrb(GL10 gl, float x, float y, float z,
                             float sx, float sy, float sz, int color) {
            float r = ((color >> 16) & 255) / 255f;
            float g = ((color >> 8) & 255) / 255f;
            float b = (color & 255) / 255f;
            gl.glPushMatrix();
            gl.glTranslatef(x, y, z);
            gl.glScalef(sx, sy, sz);
            gl.glDisable(GL10.GL_LIGHTING);
            gl.glColor4f(r, g, b, 0.88f);
            sphereVertices.position(0);
            gl.glVertexPointer(3, GL10.GL_FLOAT, 0, sphereVertices);
            gl.glDrawArrays(GL10.GL_TRIANGLES, 0, sphereVertexCount);
            gl.glEnable(GL10.GL_LIGHTING);
            gl.glPopMatrix();
        }

        private void drawHero(GL10 gl, long elapsed) {
            boolean shadow = "black".equals(activeTheme);
            float motion = (float)Math.sin(elapsed / (state == 1 ? 260.0 : 720.0));
            float armMotion = motion * (state == 1 ? 7.0f : 2.0f);
            float baseR = shadow ? 0.018f : 0.105f;
            float baseG = shadow ? 0.022f : 0.145f;
            float baseB = shadow ? 0.040f : 0.205f;
            float steelR = shadow ? 0.055f : 0.30f;
            float steelG = shadow ? 0.065f : 0.36f;
            float steelB = shadow ? 0.095f : 0.45f;

            // Siluet: katmanlı sert zırh panelleri, belirgin eklemler ve mekanik oranlar.
            armorBox(gl, 0f, 0.00f, -0.25f, 0.43f, 0.78f, 0.13f,
                    shadow ? 0.006f : 0.025f, 0.030f, 0.055f);

            // Bacaklar: kalça, ayrı uyluk plakaları, diz kapakları, baldır ve bot.
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.225f;
                ellipsoid(gl, x, -0.52f, 0f, 0.15f, 0.17f, 0.15f, 0.12f, 0.16f, 0.23f);
                armorBox(gl, x, -0.76f, 0.015f, 0.175f, 0.27f, 0.19f,
                        baseR * 1.5f, baseG * 1.5f, baseB * 1.5f);
                armorBox(gl, x, -0.70f, 0.18f, 0.125f, 0.15f, 0.045f,
                        steelR, steelG, steelB);
                ellipsoid(gl, x, -1.00f, 0.025f, 0.13f, 0.12f, 0.14f, 0.055f, 0.075f, 0.11f);
                armorBox(gl, x, -1.22f, 0.035f, 0.145f, 0.25f, 0.16f,
                        steelR * 0.72f, steelG * 0.72f, steelB * 0.72f);
                armorBox(gl, x, -1.42f, 0.115f, 0.19f, 0.105f, 0.29f,
                        0.025f, 0.035f, 0.055f);
                armorBox(gl, x, -1.35f, 0.31f, 0.13f, 0.035f, 0.025f,
                        ((glow >> 16) & 255) / 255f,
                        ((glow >> 8) & 255) / 255f, (glow & 255) / 255f);
            }

            // Bel ve gövde: ayrı göğüs plakaları, karın segmentleri ve yan zırh.
            armorBox(gl, 0f, -0.43f, 0.015f, 0.32f, 0.18f, 0.23f,
                    0.045f, 0.060f, 0.095f);
            armorBox(gl, 0f, -0.20f, 0.015f, 0.36f, 0.16f, 0.245f,
                    steelR * 0.72f, steelG * 0.72f, steelB * 0.72f);
            armorBox(gl, 0f, 0.075f, 0.015f, 0.43f, 0.39f, 0.25f,
                    baseR, baseG, baseB);
            armorBox(gl, 0f, 0.265f, 0.12f, 0.35f, 0.19f, 0.17f,
                    steelR, steelG, steelB);
            armorBox(gl, 0f, 0.045f, 0.275f, 0.265f, 0.115f, 0.035f,
                    0.025f, 0.035f, 0.055f);
            armorBox(gl, 0f, -0.115f, 0.255f, 0.22f, 0.045f, 0.035f,
                    steelR * 0.65f, steelG * 0.65f, steelB * 0.65f);
            for (int i = 0; i < 3; i++) {
                armorBox(gl, 0f, -0.19f - i * 0.09f, 0.255f,
                        0.16f - i * 0.018f, 0.025f, 0.025f,
                        0.12f, 0.16f, 0.22f);
            }
            armorBox(gl, -0.355f, 0.03f, 0.015f, 0.075f, 0.27f, 0.19f,
                    baseR * 1.25f, baseG * 1.25f, baseB * 1.25f);
            armorBox(gl, 0.355f, 0.03f, 0.015f, 0.075f, 0.27f, 0.19f,
                    baseR * 1.25f, baseG * 1.25f, baseB * 1.25f);

            // Omuzlar ve kollar: hareketli, çok parçalı mekanik uzuvlar.
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.50f;
                ellipsoid(gl, x, 0.36f, 0f, 0.18f, 0.19f, 0.18f, 0.07f, 0.09f, 0.14f);
                armorBox(gl, x, 0.40f, 0.015f, 0.235f, 0.18f, 0.22f,
                        steelR, steelG, steelB);
                armorBox(gl, x, 0.42f, 0.205f, 0.17f, 0.055f, 0.035f,
                        baseR * 1.8f, baseG * 1.8f, baseB * 1.8f);
                gl.glPushMatrix();
                gl.glTranslatef(x, 0.19f, 0f);
                gl.glRotatef(side * armMotion, 1f, 0f, 0f);
                ellipsoid(gl, 0f, -0.08f, 0f, 0.115f, 0.13f, 0.12f,
                        0.055f, 0.075f, 0.11f);
                armorBox(gl, 0f, -0.27f, 0f, 0.135f, 0.22f, 0.145f,
                        baseR * 1.45f, baseG * 1.45f, baseB * 1.45f);
                armorBox(gl, 0f, -0.27f, 0.14f, 0.095f, 0.13f, 0.025f,
                        steelR * 0.8f, steelG * 0.8f, steelB * 0.8f);
                ellipsoid(gl, 0f, -0.51f, 0.01f, 0.105f, 0.095f, 0.11f,
                        0.07f, 0.09f, 0.13f);
                armorBox(gl, 0f, -0.70f, 0.015f, 0.12f, 0.20f, 0.13f,
                        steelR * 0.82f, steelG * 0.82f, steelB * 0.82f);
                armorBox(gl, 0f, -0.88f, 0.055f, 0.115f, 0.09f, 0.13f,
                        0.035f, 0.045f, 0.065f);
                gl.glPopMatrix();
            }

            // Boyun ve keskin hatlı miğfer.
            armorBox(gl, 0f, 0.53f, 0f, 0.13f, 0.12f, 0.13f,
                    0.08f, 0.11f, 0.16f);
            armorBox(gl, 0f, 0.82f, 0f, 0.275f, 0.29f, 0.235f,
                    baseR * 1.45f, baseG * 1.45f, baseB * 1.45f);
            armorBox(gl, 0f, 1.055f, 0.015f, 0.30f, 0.095f, 0.255f,
                    steelR, steelG, steelB);
            armorBox(gl, 0f, 0.80f, 0.226f, 0.225f, 0.115f, 0.045f,
                    0.004f, 0.009f, 0.018f);
            armorBox(gl, 0f, 0.66f, 0.17f, 0.17f, 0.045f, 0.045f,
                    0.035f, 0.045f, 0.065f);
            glowOrb(gl, -0.105f, 0.82f, 0.277f, 0.055f, 0.018f, 0.018f, glow);
            glowOrb(gl, 0.105f, 0.82f, 0.277f, 0.055f, 0.018f, 0.018f, glow);
            glowOrb(gl, 0f, 0.99f, 0.24f, 0.10f, 0.018f, 0.02f, glow);

            // Göğüs reaktörü ve ince ışık kanalları.
            glowOrb(gl, 0f, 0.10f, 0.326f, 0.105f, 0.105f, 0.026f, glow);
            glowOrb(gl, 0f, -0.12f, 0.292f, 0.018f, 0.12f, 0.016f, glow);
            glowOrb(gl, -0.25f, 0.08f, 0.255f, 0.018f, 0.12f, 0.016f, glow);
            glowOrb(gl, 0.25f, 0.08f, 0.255f, 0.018f, 0.12f, 0.016f, glow);

            // Her karaktere farklı bir başlık/omuz silueti.
            if ("red".equals(activeTheme)) {
                armorBox(gl, -0.22f, 1.19f, -0.015f, 0.075f, 0.19f, 0.09f, 0.55f, 0.035f, 0.075f);
                armorBox(gl, 0.22f, 1.19f, -0.015f, 0.075f, 0.19f, 0.09f, 0.55f, 0.035f, 0.075f);
                armorBox(gl, 0f, 1.16f, 0.02f, 0.11f, 0.10f, 0.12f, 0.42f, 0.025f, 0.055f);
            } else if ("blue".equals(activeTheme)) {
                armorBox(gl, -0.36f, 0.43f, -0.015f, 0.08f, 0.31f, 0.10f, 0.07f, 0.28f, 0.55f);
                armorBox(gl, 0.36f, 0.43f, -0.015f, 0.08f, 0.31f, 0.10f, 0.07f, 0.28f, 0.55f);
                armorBox(gl, 0f, 1.13f, 0f, 0.045f, 0.17f, 0.05f, 0.08f, 0.40f, 0.68f);
            } else if ("purple".equals(activeTheme)) {
                armorBox(gl, 0f, 1.20f, -0.02f, 0.09f, 0.20f, 0.09f, 0.30f, 0.08f, 0.52f);
                armorBox(gl, -0.30f, 0.40f, 0f, 0.06f, 0.22f, 0.08f, 0.25f, 0.08f, 0.40f);
                armorBox(gl, 0.30f, 0.40f, 0f, 0.06f, 0.22f, 0.08f, 0.25f, 0.08f, 0.40f);
            } else if ("green".equals(activeTheme)) {
                armorBox(gl, -0.66f, 0.48f, -0.03f, 0.10f, 0.27f, 0.06f, 0.06f, 0.30f, 0.16f);
                armorBox(gl, 0.66f, 0.48f, -0.03f, 0.10f, 0.27f, 0.06f, 0.06f, 0.30f, 0.16f);
                armorBox(gl, 0f, 1.13f, 0f, 0.08f, 0.12f, 0.07f, 0.08f, 0.36f, 0.20f);
            } else if ("cyan".equals(activeTheme)) {
                armorBox(gl, -0.40f, 0.18f, -0.02f, 0.055f, 0.39f, 0.07f, 0.035f, 0.27f, 0.34f);
                armorBox(gl, 0.40f, 0.18f, -0.02f, 0.055f, 0.39f, 0.07f, 0.035f, 0.27f, 0.34f);
            } else if ("orange".equals(activeTheme)) {
                armorBox(gl, -0.53f, 0.42f, 0.04f, 0.24f, 0.075f, 0.20f, 0.48f, 0.19f, 0.035f);
                armorBox(gl, 0.53f, 0.42f, 0.04f, 0.24f, 0.075f, 0.20f, 0.48f, 0.19f, 0.035f);
            } else if ("gold".equals(activeTheme)) {
                armorBox(gl, 0f, 1.20f, -0.02f, 0.09f, 0.19f, 0.09f, 0.72f, 0.48f, 0.10f);
                armorBox(gl, -0.45f, 0.40f, 0.02f, 0.10f, 0.16f, 0.10f, 0.62f, 0.43f, 0.10f);
                armorBox(gl, 0.45f, 0.40f, 0.02f, 0.10f, 0.16f, 0.10f, 0.62f, 0.43f, 0.10f);
            } else if ("pink".equals(activeTheme)) {
                armorBox(gl, -0.33f, 0.63f, -0.10f, 0.10f, 0.30f, 0.06f, 0.45f, 0.10f, 0.27f);
                armorBox(gl, 0.33f, 0.63f, -0.10f, 0.10f, 0.30f, 0.06f, 0.45f, 0.10f, 0.27f);
                armorBox(gl, 0f, 1.12f, 0f, 0.07f, 0.13f, 0.06f, 0.50f, 0.12f, 0.30f);
            } else if ("white".equals(activeTheme)) {
                armorBox(gl, -0.40f, 0.02f, -0.10f, 0.07f, 0.60f, 0.07f, 0.62f, 0.69f, 0.78f);
                armorBox(gl, 0.40f, 0.02f, -0.10f, 0.07f, 0.60f, 0.07f, 0.62f, 0.69f, 0.78f);
                armorBox(gl, 0f, 1.13f, 0f, 0.06f, 0.13f, 0.06f, 0.72f, 0.78f, 0.86f);
            } else if (shadow) {
                armorBox(gl, -0.48f, 0.02f, -0.24f, 0.18f, 0.76f, 0.045f, 0.004f, 0.006f, 0.014f);
                armorBox(gl, 0.48f, 0.02f, -0.24f, 0.18f, 0.76f, 0.045f, 0.004f, 0.006f, 0.014f);
                glowOrb(gl, 0f, 0.10f, 0.36f, 0.15f, 0.15f, 0.025f, glow);
            }

            // Karakter kimliğini siluete taşıyan imza parçaları.
            if ("red".equals(activeTheme)) {
                // ULTRON: keskin alın tacı, dar göz yarıkları ve katmanlı çene maskesi.
                armorBox(gl, 0f, 1.145f, 0.015f, 0.105f, 0.16f, 0.105f,
                        0.42f, 0.018f, 0.045f);
                armorBox(gl, -0.155f, 0.79f, 0.245f, 0.09f, 0.13f, 0.035f,
                        0.31f, 0.025f, 0.045f);
                armorBox(gl, 0.155f, 0.79f, 0.245f, 0.09f, 0.13f, 0.035f,
                        0.31f, 0.025f, 0.045f);
                glowOrb(gl, -0.105f, 0.835f, 0.291f, 0.065f, 0.012f, 0.012f, glow);
                glowOrb(gl, 0.105f, 0.835f, 0.291f, 0.065f, 0.012f, 0.012f, glow);
                armorBox(gl, 0f, 0.665f, 0.235f, 0.15f, 0.055f, 0.055f,
                        0.22f, 0.018f, 0.032f);
                armorBox(gl, -0.29f, 0.35f, 0.08f, 0.10f, 0.23f, 0.16f,
                        0.30f, 0.025f, 0.05f);
                armorBox(gl, 0.29f, 0.35f, 0.08f, 0.10f, 0.23f, 0.16f,
                        0.30f, 0.025f, 0.05f);
                glowOrb(gl, 0f, 0.10f, 0.365f, 0.14f, 0.14f, 0.025f, glow);
            } else if ("blue".equals(activeTheme)) {
                // JARVIS: temiz alın anteni ve simetrik mavi omuz kanatçıkları.
                armorBox(gl, 0f, 1.17f, 0f, 0.035f, 0.18f, 0.04f, 0.10f, 0.42f, 0.78f);
                armorBox(gl, -0.59f, 0.48f, -0.02f, 0.13f, 0.29f, 0.09f, 0.06f, 0.30f, 0.62f);
                armorBox(gl, 0.59f, 0.48f, -0.02f, 0.13f, 0.29f, 0.09f, 0.06f, 0.30f, 0.62f);
                glowOrb(gl, 0f, 0.10f, 0.37f, 0.13f, 0.13f, 0.025f, glow);
            } else if ("purple".equals(activeTheme)) {
                // ORACLE: baş arkasında veri halkası etkisi veren dikey kristal tepe.
                armorBox(gl, 0f, 1.22f, -0.02f, 0.075f, 0.22f, 0.075f, 0.34f, 0.12f, 0.62f);
                armorBox(gl, -0.36f, 0.39f, 0.02f, 0.075f, 0.22f, 0.12f, 0.30f, 0.10f, 0.52f);
                armorBox(gl, 0.36f, 0.39f, 0.02f, 0.075f, 0.22f, 0.12f, 0.30f, 0.10f, 0.52f);
                glowOrb(gl, 0f, 0.10f, 0.37f, 0.13f, 0.13f, 0.025f, glow);
            } else if ("green".equals(activeTheme)) {
                // GAIA: yaprak biçimli omuz panelleri ve yeşil göğüs çekirdeği.
                armorBox(gl, -0.65f, 0.52f, 0f, 0.10f, 0.30f, 0.07f, 0.08f, 0.42f, 0.23f);
                armorBox(gl, 0.65f, 0.52f, 0f, 0.10f, 0.30f, 0.07f, 0.08f, 0.42f, 0.23f);
                armorBox(gl, 0f, 1.15f, 0f, 0.07f, 0.13f, 0.07f, 0.10f, 0.48f, 0.26f);
                glowOrb(gl, 0f, 0.10f, 0.37f, 0.13f, 0.13f, 0.025f, glow);
            } else if ("cyan".equals(activeTheme)) {
                // SONIC: geriye uzanan aerodinamik sırt yüzgeçleri.
                armorBox(gl, -0.43f, 0.20f, -0.20f, 0.075f, 0.40f, 0.20f, 0.035f, 0.34f, 0.42f);
                armorBox(gl, 0.43f, 0.20f, -0.20f, 0.075f, 0.40f, 0.20f, 0.035f, 0.34f, 0.42f);
                armorBox(gl, 0f, 1.12f, 0f, 0.045f, 0.12f, 0.045f, 0.04f, 0.48f, 0.52f);
                glowOrb(gl, 0f, 0.10f, 0.37f, 0.13f, 0.13f, 0.025f, glow);
            } else if ("orange".equals(activeTheme)) {
                // FORGE: geniş mühendislik omuzları ve çift enerji modülü.
                armorBox(gl, -0.56f, 0.43f, 0.02f, 0.25f, 0.12f, 0.23f, 0.56f, 0.24f, 0.055f);
                armorBox(gl, 0.56f, 0.43f, 0.02f, 0.25f, 0.12f, 0.23f, 0.56f, 0.24f, 0.055f);
                glowOrb(gl, -0.56f, 0.43f, 0.255f, 0.08f, 0.08f, 0.025f, glow);
                glowOrb(gl, 0.56f, 0.43f, 0.255f, 0.08f, 0.08f, 0.025f, glow);
            } else if ("gold".equals(activeTheme)) {
                // AEGIS: yüksek komuta tacı ve geniş göğüs amblemi.
                armorBox(gl, 0f, 1.22f, 0f, 0.095f, 0.20f, 0.09f, 0.78f, 0.59f, 0.16f);
                armorBox(gl, -0.55f, 0.40f, 0.02f, 0.18f, 0.16f, 0.18f, 0.66f, 0.48f, 0.12f);
                armorBox(gl, 0.55f, 0.40f, 0.02f, 0.18f, 0.16f, 0.18f, 0.66f, 0.48f, 0.12f);
                glowOrb(gl, 0f, 0.10f, 0.37f, 0.14f, 0.14f, 0.025f, glow);
            } else if ("pink".equals(activeTheme)) {
                // ECHO: ince, çift yan yüzgeç ve yumuşak ışık halkaları.
                armorBox(gl, -0.34f, 0.67f, -0.08f, 0.095f, 0.30f, 0.07f, 0.56f, 0.16f, 0.36f);
                armorBox(gl, 0.34f, 0.67f, -0.08f, 0.095f, 0.30f, 0.07f, 0.56f, 0.16f, 0.36f);
                glowOrb(gl, 0f, 0.10f, 0.37f, 0.12f, 0.12f, 0.025f, glow);
            } else if ("white".equals(activeTheme)) {
                // SENTINEL: yüksek koruyucu omuz kalkanları ve beyaz tepe plakası.
                armorBox(gl, -0.62f, 0.40f, -0.02f, 0.17f, 0.30f, 0.12f, 0.72f, 0.79f, 0.88f);
                armorBox(gl, 0.62f, 0.40f, -0.02f, 0.17f, 0.30f, 0.12f, 0.72f, 0.79f, 0.88f);
                armorBox(gl, 0f, 1.16f, 0f, 0.06f, 0.15f, 0.06f, 0.78f, 0.84f, 0.92f);
            } else if (shadow) {
                // WRAITH: gövdenin arkasına açılan uzun gölge pelerini.
                armorBox(gl, -0.55f, 0.02f, -0.31f, 0.22f, 0.78f, 0.055f, 0.006f, 0.008f, 0.018f);
                armorBox(gl, 0.55f, 0.02f, -0.31f, 0.22f, 0.78f, 0.055f, 0.006f, 0.008f, 0.018f);
                armorBox(gl, 0f, 1.13f, -0.02f, 0.10f, 0.14f, 0.09f, 0.012f, 0.016f, 0.032f);
                glowOrb(gl, 0f, 0.10f, 0.37f, 0.15f, 0.15f, 0.025f, glow);
            }

            // Hologram tarayıcı çizgisi: gövde boyunca sürekli kayan ışık bandı.
            float scanY = -1.25f + (float)((elapsed % 2600L) / 2600.0) * 2.45f;
            glowOrb(gl, 0f, scanY, 0.335f, 0.47f, 0.008f, 0.012f, glow);

            // Omuzlardaki küçük metal bağlantı plakaları.
            for (int side = -1; side <= 1; side += 2) {
                armorBox(gl, side * 0.50f, 0.39f, 0.245f, 0.10f, 0.035f, 0.018f,
                        0.58f, 0.64f, 0.72f);
            }
        }

        private void drawPlatform(GL10 gl, long elapsed) {
            // Hologram platform halkaları yavaş ve sürekli döner.
            float spin = (elapsed % 8000L) * 0.045f;
            gl.glPushMatrix();
            gl.glTranslatef(0f, -1.55f, 0f);
            gl.glRotatef(spin, 0f, 1f, 0f);
            gl.glDisable(GL10.GL_LIGHTING);
            gl.glColor4f(((glow >> 16) & 255) / 255f,
                    ((glow >> 8) & 255) / 255f, (glow & 255) / 255f, 0.9f);
            for (int ring = 0; ring < 3; ring++) {
                float radius = 0.92f + ring * 0.19f;
                float[] points = new float[64 * 3];
                for (int i = 0; i < 64; i++) {
                    double angle = Math.PI * 2 * i / 64.0;
                    points[i * 3] = (float)Math.cos(angle) * radius;
                    points[i * 3 + 1] = 0f;
                    points[i * 3 + 2] = (float)Math.sin(angle) * radius * 0.42f;
                }
                drawLines(gl, points, GL10.GL_LINE_LOOP, 64);
            }
            gl.glPopMatrix();
            gl.glEnable(GL10.GL_LIGHTING);
            // Hologram projektöründen yükselen ince veri ışınları.
            gl.glDisable(GL10.GL_LIGHTING);
            float[] beams = {
                -0.72f, -1.53f, 0f, -0.72f, -0.15f, 0f,
                 0.72f, -1.53f, 0f,  0.72f, -0.15f, 0f,
                 0f, -1.53f, -0.52f, 0f, -0.15f, -0.52f
            };
            gl.glColor4f(((glow >> 16) & 255) / 255f,
                    ((glow >> 8) & 255) / 255f, (glow & 255) / 255f, 0.28f);
            gl.glLineWidth(1f);
            drawLines(gl, beams, GL10.GL_LINES, 6);
            gl.glEnable(GL10.GL_LIGHTING);
        }

        private void drawLines(GL10 gl, float[] points, int mode, int count) {
            ByteBuffer bytes = ByteBuffer.allocateDirect(points.length * 4).order(ByteOrder.nativeOrder());
            FloatBuffer buffer = bytes.asFloatBuffer();
            buffer.put(points).position(0);
            gl.glEnableClientState(GL10.GL_VERTEX_ARRAY);
            gl.glVertexPointer(3, GL10.GL_FLOAT, 0, buffer);
            gl.glDrawArrays(mode, 0, count);
        }
    }

    /* ============================ ekran kontrol servisi (ic sinif) ============================ */

    public static class ScreenService extends AccessibilityService {

        public static ScreenService instance;

        @Override
        protected void onServiceConnected() {
            super.onServiceConnected();
            instance = this;
        }

        @Override
        public void onAccessibilityEvent(AccessibilityEvent event) {
        }

        @Override
        public void onInterrupt() {
        }

        @Override
        public boolean onUnbind(Intent intent) {
            instance = null;
            return super.onUnbind(intent);
        }

        @Override
        public void onDestroy() {
            instance = null;
            super.onDestroy();
        }

        public String readScreen() {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) return "Ekran okunamadı.";
            StringBuilder sb = new StringBuilder();
            CharSequence pkg = root.getPackageName();
            sb.append("Uygulama: ").append(pkg == null ? "?" : pkg).append("\n");
            collect(root, sb, false, 0);
            if (sb.length() < 30) sb.append("(okunabilir yazı yok)");
            return sb.toString();
        }

        private void collect(AccessibilityNodeInfo node, StringBuilder sb, boolean parentClickable, int depth) {
            if (node == null || sb.length() > 3500 || depth > 28) return;
            if (!node.isVisibleToUser()) return;

            CharSequence t = node.getText();
            CharSequence d = node.getContentDescription();
            boolean clickable = node.isClickable();
            String label = (t != null && t.length() > 0) ? t.toString() : (d != null ? d.toString() : "");
            if (node.isPassword()) label = "[şifre alanı]";
            if (label.length() > 120) label = label.substring(0, 120);

            if (!label.isEmpty()) {
                sb.append((clickable || parentClickable) ? "* " : "- ").append(label.replace("\n", " "));
                if (node.isEditable()) sb.append(" [yazı alanı]");
                if (node.isFocused()) sb.append(" [odaklı]");
                sb.append("\n");
            } else if (node.isEditable()) {
                sb.append("- [boş yazı alanı]").append(node.isFocused() ? " [odaklı]" : "").append("\n");
            }

            for (int i = 0; i < node.getChildCount(); i++) {
                collect(node.getChild(i), sb, clickable || parentClickable, depth + 1);
            }
        }

        public boolean click(String text) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null || text == null || text.trim().isEmpty()) return false;
            List<AccessibilityNodeInfo> list = root.findAccessibilityNodeInfosByText(text);
            if (list != null) {
                for (AccessibilityNodeInfo n : list) {
                    if (n == null || !n.isVisibleToUser()) continue;
                    AccessibilityNodeInfo c = n;
                    while (c != null && !c.isClickable()) {
                        c = c.getParent();
                    }
                    if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        return true;
                    }
                }
            }
            return clickFuzzy(root, norm(text), 0);
        }

        private boolean clickFuzzy(AccessibilityNodeInfo node, String targetNorm, int depth) {
            if (node == null || depth > 28 || targetNorm.isEmpty()) return false;
            if (node.isVisibleToUser()) {
                CharSequence t = node.getText();
                CharSequence d = node.getContentDescription();
                String nt = t != null ? norm(t.toString()) : "";
                String nd = d != null ? norm(d.toString()) : "";
                if ((!nt.isEmpty() && (nt.contains(targetNorm) || targetNorm.contains(nt)))
                        || (!nd.isEmpty() && (nd.contains(targetNorm) || targetNorm.contains(nd)))) {
                    AccessibilityNodeInfo c = node;
                    while (c != null && !c.isClickable()) {
                        c = c.getParent();
                    }
                    if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        return true;
                    }
                }
            }
            for (int i = 0; i < node.getChildCount(); i++) {
                if (clickFuzzy(node.getChild(i), targetNorm, depth + 1)) {
                    return true;
                }
            }
            return false;
        }

        public String type(String text) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) return "Ekran okunamadı.";
            AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
            if (f == null || !f.isEditable()) f = findEditable(root, 0);
            if (f == null) return "Yazı alanı bulunamadı.";
            if (f.isPassword()) return "Şifre alanına yazmayı reddettim.";
            f.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            return f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) ? "Yazıldı." : "Yazılamadı.";
        }

        private AccessibilityNodeInfo findEditable(AccessibilityNodeInfo node, int depth) {
            if (node == null || depth > 28) return null;
            if (node.isEditable() && node.isVisibleToUser()) return node;
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo r = findEditable(node.getChild(i), depth + 1);
                if (r != null) return r;
            }
            return null;
        }

        private AccessibilityNodeInfo findScrollable(AccessibilityNodeInfo node, int depth) {
            if (node == null || depth > 28) return null;
            if (node.isScrollable() && node.isVisibleToUser()) return node;
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo r = findScrollable(node.getChild(i), depth + 1);
                if (r != null) return r;
            }
            return null;
        }

        public boolean scroll(boolean down) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            AccessibilityNodeInfo s = findScrollable(root, 0);
            if (s == null) return false;
            return s.performAction(down
                    ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                    : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
        }

        public String press(String key) {
            String k = key == null ? "" : key.toLowerCase(Locale.US).trim();
            boolean ok;
            switch (k) {
                case "back":
                    ok = performGlobalAction(GLOBAL_ACTION_BACK);
                    break;
                case "home":
                    ok = performGlobalAction(GLOBAL_ACTION_HOME);
                    break;
                case "recents":
                    ok = performGlobalAction(GLOBAL_ACTION_RECENTS);
                    break;
                case "notifications":
                    ok = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS);
                    break;
                case "enter": {
                    ok = false;
                    if (Build.VERSION.SDK_INT >= 30) {
                        AccessibilityNodeInfo root = getRootInActiveWindow();
                        AccessibilityNodeInfo f = root == null ? null : root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
                        if (f != null) {
                            ok = f.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId());
                        }
                    }
                    break;
                }
                default:
                    return "Bilinmeyen tuş.";
            }
            return ok ? "Tuşa basıldı." : "Tuşa basılamadı.";
        }
    }

    /* ============================ nobet servisi (ic sinif) ============================ */

    public static class JarvisService extends Service implements TextToSpeech.OnInitListener, RecognitionListener {

        public static JarvisService instance;
        private static volatile boolean activityVisible = false;

        private TextToSpeech tts;
        private SpeechRecognizer wakeRecognizer;
        private Intent wakeIntent;
        private boolean wakeListening = false;
        private boolean wakeEnabled = false;
        private boolean serviceDestroyed = false;
        private long lastWakeNotificationAt = 0L;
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
            wakeEnabled = getSharedPreferences("jarvis", MODE_PRIVATE).getBoolean("wake", false);
            createNotificationChannels();
            startForegroundCompat(buildOngoingNotification(), wakeEnabled && hasPerm(Manifest.permission.RECORD_AUDIO));

            registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            receiverRegistered = true;
            handler.postDelayed(loop, 5000);
        }

        @Override
        public int onStartCommand(Intent intent, int flags, int startId) {
            wakeEnabled = getSharedPreferences("jarvis", MODE_PRIVATE).getBoolean("wake", false);
            updateOngoingNotification();
            if (wakeEnabled && hasPerm(Manifest.permission.RECORD_AUDIO)) {
                refreshMicrophoneForegroundType();
                if (!activityVisible) handler.post(this::startWakeListening);
            } else {
                stopWakeListening();
            }
            return START_STICKY;
        }

        private void createNotificationChannels() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel serviceChannel = new NotificationChannel(
                        "jarvis", "JARVIS servis durumu", NotificationManager.IMPORTANCE_LOW);
                serviceChannel.setDescription("JARVIS nöbet ve mikrofon durumu");
                nm.createNotificationChannel(serviceChannel);
                NotificationChannel wakeChannel = new NotificationChannel(
                        "jarvis_wake", "JARVIS uyandırma bildirimi", NotificationManager.IMPORTANCE_DEFAULT);
                wakeChannel.setDescription("JARVIS uyandırma sözcüğünü algıladığında gösterilir");
                nm.createNotificationChannel(wakeChannel);
            }
        }

        private PendingIntent openAppPendingIntent() {
            Intent open = new Intent(this, MainActivity.class);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
            return PendingIntent.getActivity(this, 701, open, flags);
        }

        private Notification buildOngoingNotification() {
            String title = wakeEnabled ? "JARVIS mikrofonu dinliyor" : "JARVIS nöbette";
            String message = wakeEnabled
                    ? "Mikrofon açık · ‘JARVIS’ uyandırma sözcüğünü bekliyor"
                    : "Pil, takvim ve hava durumu kontrolleri etkin";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                return new Notification.Builder(this, "jarvis")
                        .setContentTitle(title)
                        .setContentText(message)
                        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                        .setContentIntent(openAppPendingIntent())
                        .setOngoing(true)
                        .setOnlyAlertOnce(true)
                        .build();
            }
            return new Notification.Builder(this)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                    .setContentIntent(openAppPendingIntent())
                    .setOngoing(true)
                    .build();
        }

        private void updateOngoingNotification() {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.notify(1, buildOngoingNotification());
        }

        private void startForegroundCompat(Notification notification, boolean withMicrophone) {
            try {
                if (Build.VERSION.SDK_INT >= 34) {
                    int type = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE;
                    if (withMicrophone) type |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
                    startForeground(1, notification, type);
                } else if (Build.VERSION.SDK_INT >= 30 && withMicrophone) {
                    startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
                } else {
                    startForeground(1, notification);
                }
            } catch (SecurityException e) {
                Log.e(TAG, "Foreground service type could not be enabled", e);
                startForeground(1, notification);
            }
        }

        public static void setActivityVisible(boolean visible) {
            activityVisible = visible;
            JarvisService service = instance;
            if (service == null) return;
            if (visible) {
                service.handler.post(service::stopWakeListening);
            } else {
                service.handler.postDelayed(service::startWakeListening, 350L);
            }
        }

        public static void refreshMicrophoneForegroundType() {
            JarvisService service = instance;
            if (service == null) return;
            service.handler.post(() -> {
                service.wakeEnabled = service.getSharedPreferences("jarvis", MODE_PRIVATE).getBoolean("wake", false);
                if (service.wakeEnabled && service.hasPerm(Manifest.permission.RECORD_AUDIO)) {
                    service.startForegroundCompat(service.buildOngoingNotification(), true);
                    if (!activityVisible) service.startWakeListening();
                } else {
                    service.updateOngoingNotification();
                }
            });
        }

        private void startWakeListening() {
            if (serviceDestroyed || !wakeEnabled || activityVisible || wakeListening) return;
            if (!hasPerm(Manifest.permission.RECORD_AUDIO)) {
                Log.w(TAG, "Wake listener waiting for microphone permission");
                return;
            }
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                Log.w(TAG, "Speech recognition is not available on this device");
                return;
            }
            try {
                if (wakeRecognizer == null) {
                    wakeRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                    wakeRecognizer.setRecognitionListener(this);
                }
                if (wakeIntent == null) {
                    wakeIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    wakeIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    wakeIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR");
                    wakeIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR");
                    wakeIntent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
                    wakeIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
                    wakeIntent.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false);
                }
                wakeListening = true;
                wakeRecognizer.startListening(wakeIntent);
                Log.d(TAG, "Background wake-word listening started");
            } catch (Exception e) {
                wakeListening = false;
                Log.w(TAG, "Background wake listener start failed", e);
                scheduleWakeRetry(1800L);
            }
        }

        private void stopWakeListening() {
            wakeListening = false;
            if (wakeRecognizer != null) {
                try { wakeRecognizer.cancel(); } catch (Exception ignored) { }
                try { wakeRecognizer.destroy(); } catch (Exception ignored) { }
                wakeRecognizer = null;
            }
        }

        private void scheduleWakeRetry(long delayMs) {
            handler.removeCallbacks(wakeRetry);
            if (!serviceDestroyed && wakeEnabled && !activityVisible) {
                handler.postDelayed(wakeRetry, delayMs);
            }
        }

        private final Runnable wakeRetry = this::startWakeListening;

        private void handleWakeResult(Bundle results) {
            wakeListening = false;
            ArrayList<String> matches = results == null ? null
                    : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            boolean detected = false;
            if (matches != null) {
                for (String match : matches) {
                    if (match != null && WAKE_NORM.matcher(norm(match)).find()) {
                        detected = true;
                        break;
                    }
                }
            }
            if (detected) showWakeNotification();
            scheduleWakeRetry(detected ? 2200L : 500L);
        }

        private void showWakeNotification() {
            long now = System.currentTimeMillis();
            if (now - lastWakeNotificationAt < 12000L) return;
            lastWakeNotificationAt = now;
            Notification n;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                n = new Notification.Builder(this, "jarvis_wake")
                        .setContentTitle("JARVIS seni duydu")
                        .setContentText("Uygulamayı açmak için dokun.")
                        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                        .setContentIntent(openAppPendingIntent())
                        .setAutoCancel(true)
                        .build();
            } else {
                n = new Notification.Builder(this)
                        .setContentTitle("JARVIS seni duydu")
                        .setContentText("Uygulamayı açmak için dokun.")
                        .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                        .setContentIntent(openAppPendingIntent())
                        .setAutoCancel(true)
                        .build();
            }
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            nm.notify(2, n);
        }

        @Override public void onReadyForSpeech(Bundle params) { }
        @Override public void onBeginningOfSpeech() { }
        @Override public void onRmsChanged(float rmsdB) { }
        @Override public void onBufferReceived(byte[] buffer) { }
        @Override public void onEndOfSpeech() { }
        @Override public void onError(int error) {
            wakeListening = false;
            stopWakeRecognizerOnly();
            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                Log.w(TAG, "Background wake listener has no microphone permission");
                return;
            }
            scheduleWakeRetry(error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 2200L : 1200L);
        }
        @Override public void onResults(Bundle results) {
            stopWakeRecognizerOnly();
            handleWakeResult(results);
        }
        @Override public void onPartialResults(Bundle partialResults) { }
        @Override public void onEvent(int eventType, Bundle params) { }

        private void stopWakeRecognizerOnly() {
            if (wakeRecognizer != null) {
                try { wakeRecognizer.destroy(); } catch (Exception ignored) { }
                wakeRecognizer = null;
            }
            wakeIntent = null;
        }

        @Override
        public void onInit(int status) {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("tr", "TR"));
                tts.setPitch(1.0f);
                tts.setSpeechRate(1.05f);
                ttsReady = true;
                speak("Nöbet modu etkin, efendim.");
            }
        }

        public void speak(String text) {
            if (ttsReady && tts != null) {
                String theme = getSharedPreferences("jarvis", MODE_PRIVATE).getString("theme", "red");
                applyCharacterVoiceProfile(tts, theme, getSharedPreferences("jarvis", MODE_PRIVATE));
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
            if (!hasPerm(Manifest.permission.READ_CALENDAR)) return;
            long now = System.currentTimeMillis();
            Uri.Builder b = CalendarContract.Instances.CONTENT_URI.buildUpon();
            ContentUris.appendId(b, now);
            ContentUris.appendId(b, now + 30 * 60_000L);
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
            if (!hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)) return;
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
            serviceDestroyed = true;
            handler.removeCallbacksAndMessages(null);
            stopWakeListening();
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

    public static class Listener extends NotificationListenerService {
        private String lastSpokenKey = "";
        private long lastSpokenAt = 0L;

        @Override
        public void onNotificationPosted(StatusBarNotification sbn) {
            if (JarvisService.instance == null || sbn == null) return;
            if ((sbn.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

            String pkg = sbn.getPackageName();
            if (!(pkg.contains("whatsapp") || pkg.contains("telegram")
                    || pkg.contains("messaging") || pkg.contains("google.android.gm"))) return;

            CharSequence title = sbn.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
            if (title != null && title.length() > 0) {
                String sender = title.toString().trim();
                long now = System.currentTimeMillis();
                String key = pkg + "|" + sender;
                if (key.equals(lastSpokenKey) && (now - lastSpokenAt) < 15_000L) {
                    return;
                }
                lastSpokenKey = key;
                lastSpokenAt = now;
                JarvisService.instance.speak("Efendim, " + sender + " size mesaj gönderdi.");
            }
        }
    }
}