package com.boomys.jarvis;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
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
import android.speech.tts.UtteranceProgressListener;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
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
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity implements RecognitionListener {

    private static final String TAG = "jarvis";

    private static final int C_BG = 0xFF070305;
    private static final int C_RED = 0xFFFF2B3D;
    private static final int C_RED_SOFT = 0xFFFF5F6D;
    private static final int C_TEXT = 0xFFFFE9EC;
    private static final int C_MUTED = 0xFFC98F97;
    private static final int C_CARD = 0xFF16070A;

    private static final String GEMINI_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent";
    private static final String SYSTEM_PROMPT =
            "Sen J.A.R.V.I.S.'sin: kibar, zeki, hafif esprili, soğukkanlı bir Türkçe sesli asistansın. "
                    + "Kullanıcıya 'efendim' diye hitap et. Cevapların kısa olsun, çünkü sesli dinleniyor. "
                    + "Liste, başlık, yıldız ya da markdown kullanma. Önce sonucu söyle, gerekirse sonra kısaca açıkla.";

    private static final int REQ_MIC = 101;
    private static final int REQ_CAMERA_PERM = 102;
    private static final int REQ_LOCATION = 103;
    private static final int REQ_NOTIF = 104;
    private static final int REQ_CALL = 105;
    private static final int REQ_CAL = 106;
    private static final int REQ_CAMERA_INTENT = 201;

    private LinearLayout chat;
    private ScrollView chatScroll;
    private TextView subText;
    private TextView micButton;
    private EditText input;
    private ReactorView reactor;

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private AudioManager audioManager;
    private AudioFocusRequest audioFocusRequest;

    private SpeechRecognizer recognizer;
    private Intent recIntent;
    private boolean listening = false;
    private boolean awaitingCommand = false;
    private boolean speakingNow = false;
    private boolean destroyed = false;

    private boolean voiceOn = true;
    private boolean wakeOn = false;
    private boolean proactiveOn = false;
    private boolean torchOn = false;

    private SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<String[]> history = new ArrayList<>();
    private final List<String[]> notes = new ArrayList<>();
    private Runnable pendingAction;
    private Runnable ttsFallbackRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("jarvis", MODE_PRIVATE);
        voiceOn = prefs.getBoolean("voice", true);
        wakeOn = prefs.getBoolean("wake", false);
        proactiveOn = prefs.getBoolean("proactive", false);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        loadNotes();

        getWindow().setStatusBarColor(C_BG);
        getWindow().setNavigationBarColor(C_BG);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        buildUi();
        initTts();
        addBubble("Efendim, emrinizdeyim. Mikrofona dokunun ya da yazın.", false);
        setState(0);
        checkAiStatus();
        if (proactiveOn) startProactive();
    }

    @Override
    protected void onStop() {
        super.onStop();
        stopListening();
        abandonTtsAudioFocus();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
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

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        root.setPadding(dp(16), dp(18), dp(16), dp(14));

        TextView brand = new TextView(this);
        brand.setText("J . A . R . V . I . S");
        brand.setTextColor(C_RED_SOFT);
        brand.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        brand.setLetterSpacing(0.18f);
        brand.setTextSize(14);
        root.addView(brand);

        reactor = new ReactorView(this);
        root.addView(reactor, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(210)));

        subText = new TextView(this);
        subText.setText("Efendim, emrinizdeyim.");
        subText.setTextColor(C_MUTED);
        subText.setTextSize(12.5f);
        subText.setGravity(Gravity.CENTER);
        subText.setPadding(0, dp(2), 0, dp(10));
        root.addView(subText);

        chatScroll = new ScrollView(this);
        chatScroll.setFillViewport(true);
        chat = new LinearLayout(this);
        chat.setOrientation(LinearLayout.VERTICAL);
        chatScroll.addView(chat, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(chatScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        inputRow.setPadding(0, dp(8), 0, dp(6));

        input = new EditText(this);
        input.setHint("Yazın efendim…");
        input.setHintTextColor(0x99C98F97);
        input.setTextColor(C_TEXT);
        input.setTextSize(14);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setBackground(roundBg(C_CARD, 0x55FF2B3D, 22));
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        inputRow.addView(input, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button send = new Button(this);
        send.setText("↑");
        send.setTextSize(16);
        send.setTextColor(Color.WHITE);
        send.setBackground(roundBg(C_RED, 0, 22));
        send.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(46), dp(44));
        sp.leftMargin = dp(8);
        inputRow.addView(send, sp);
        send.setOnClickListener(v -> submit(input.getText().toString()));
        input.setOnEditorActionListener((v, actionId, event) -> {
            submit(input.getText().toString());
            return true;
        });
        root.addView(inputRow);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);

        Button settings = smallButton("AYARLAR");
        settings.setOnClickListener(v -> showSettings());
        controls.addView(settings);
        controls.addView(spacer());

        micButton = new TextView(this);
        micButton.setText("🎙");
        micButton.setTextSize(26);
        micButton.setGravity(Gravity.CENTER);
        micButton.setTextColor(Color.WHITE);
        micButton.setBackground(roundBg(C_RED, 0x88FFD9DE, 40));
        micButton.setOnClickListener(v -> {
            if (listening) stopListening();
            else startListening();
        });
        controls.addView(micButton, new LinearLayout.LayoutParams(dp(76), dp(76)));
        controls.addView(spacer());

        Button stop = smallButton("DUR");
        stop.setOnClickListener(v -> {
            stopListening();
            speakingNow = false;
            abandonTtsAudioFocus();
            if (ttsFallbackRunnable != null) main.removeCallbacks(ttsFallbackRunnable);
            if (tts != null && ttsReady) {
                try {
                    tts.stop();
                } catch (Exception ignored) {
                }
            }
            setState(0);
            subText.setText("Efendim, emrinizdeyim.");
        });
        controls.addView(stop);

        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.topMargin = dp(4);
        root.addView(controls, cp);

        setContentView(root);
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

    private void addBubble(String text, boolean user) {
        if (destroyed || chat == null) return;
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrapper.setGravity(user ? Gravity.END : Gravity.START);

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setTextColor(user ? Color.WHITE : C_TEXT);
        tv.setPadding(dp(12), dp(9), dp(12), dp(9));
        tv.setBackground(roundBg(user ? 0x22FFFFFF : C_CARD, user ? 0x22FFFFFF : 0x55FF2B3D, 14));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = dp(4);
        tp.bottomMargin = dp(4);
        wrapper.addView(tv, tp);

        chat.addView(wrapper);
        scrollToBottom();
    }

    private void addImage(Bitmap bmp) {
        if (destroyed || chat == null || bmp == null) return;
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(bmp);
        iv.setAdjustViewBounds(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(200), dp(200));
        p.topMargin = dp(4);
        chat.addView(iv, p);
        scrollToBottom();
    }

    private void scrollToBottom() {
        if (chatScroll == null) return;
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void setState(int s) {
        if (reactor != null) {
            reactor.setState(s);
        }
        if (micButton != null) {
            if (s == 1) {
                micButton.setBackground(roundBg(0xFFFF6A75, 0xCCFFFFFF, 40));
            } else {
                micButton.setBackground(roundBg(C_RED, 0x88FFD9DE, 40));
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

    private void setProactive(boolean on) {
        proactiveOn = on;
        prefs.edit().putBoolean("proactive", on).apply();
        if (on) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                    && (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED
                    || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)) {
                requestPermissions(new String[]{
                        Manifest.permission.READ_CALENDAR,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_CAL);
            }
            startProactive();
        } else {
            stopProactive();
        }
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
                tts.setSpeechRate(1.0f);
                tts.setPitch(0.92f);
                ttsReady = !(r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED);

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
        if (wakeOn && !listening) {
            main.postDelayed(() -> {
                if (!destroyed && wakeOn && !listening && !speakingNow) {
                    startListening();
                }
            }, 450L);
        } else {
            setState(0);
        }
    }

    private void speak(String text) {
        if (destroyed || text == null) return;
        if (subText != null) {
            subText.setText(text.length() > 120 ? text.substring(0, 117) + "…" : text);
        }

        releaseRecognizer();
        listening = false;

        if (ttsFallbackRunnable != null) {
            main.removeCallbacks(ttsFallbackRunnable);
        }

        if (!voiceOn || !ttsReady || tts == null) {
            speakingNow = false;
            abandonTtsAudioFocus();
            onSpeechFinished();
            return;
        }

        requestTtsAudioFocus();
        speakingNow = true;
        setState(3);

        Bundle params = new Bundle();
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "jarvis_utt");
        int res = TextToSpeech.ERROR;
        try {
            res = tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "jarvis_utt");
        } catch (Exception e) {
            Log.w(TAG, "tts speak error", e);
        }

        if (res == TextToSpeech.ERROR) {
            speakingNow = false;
            abandonTtsAudioFocus();
            onSpeechFinished();
            return;
        }

        long estMs = Math.max(2500L, Math.min(15000L, 1200L + text.length() * 80L));
        ttsFallbackRunnable = () -> {
            if (!destroyed && speakingNow) {
                speakingNow = false;
                abandonTtsAudioFocus();
                onSpeechFinished();
            }
        };
        main.postDelayed(ttsFallbackRunnable, estMs);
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
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 800L);
        return intent;
    }

    private void initRecognizer() {
        releaseRecognizer();
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            if (subText != null) {
                subText.setText("Konuşma tanıma servisi bulunamadı; yazabilirsiniz.");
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
        }
    }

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
            say("Konuşma tanıma hazır değil efendim, yazarak komut verebilirsiniz.");
            return;
        }

        try {
            listening = true;
            setState(1);
            if (subText != null) {
                subText.setText(wakeOn && !awaitingCommand
                        ? "\"Jarvis\" demenizi bekliyorum…"
                        : "Dinliyorum efendim…");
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
            if (subText != null) subText.setText("Efendim, emrinizdeyim.");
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
                return "Ses algılanamadı efendim, tekrar deneyin.";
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

        if (wakeOn && !speakingNow) {
            long retryDelay = (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) ? 1600L : 1100L;
            main.postDelayed(() -> {
                if (!destroyed && wakeOn && !listening && !speakingNow) {
                    startListening();
                }
            }, retryDelay);
        }
    }

    @Override
    public void onResults(Bundle results) {
        listening = false;
        releaseRecognizer();
        if (destroyed) return;

        ArrayList<String> list = results != null
                ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                : null;
        String text = (list != null && !list.isEmpty() && list.get(0) != null) ? list.get(0).trim() : "";
        Log.d(TAG, "onResults: \"" + text + "\"");

        if (!text.isEmpty()) {
            onHeard(text);
        } else {
            if (!speakingNow) {
                setState(0);
                if (subText != null) subText.setText("Ses anlaşılamadı efendim.");
            }
            if (wakeOn && !listening && !speakingNow) {
                main.postDelayed(() -> {
                    if (!destroyed && wakeOn && !listening && !speakingNow) {
                        startListening();
                    }
                }, 900L);
            }
        }
    }

    @Override
    public void onPartialResults(Bundle partialResults) {
        if (subText == null || partialResults == null) return;
        ArrayList<String> list = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        if (list != null && !list.isEmpty() && list.get(0) != null && !list.get(0).trim().isEmpty()) {
            subText.setText(list.get(0));
        }
    }

    @Override
    public void onEvent(int eventType, Bundle params) {
    }

    // "Jarvis" kelimesinin yanlis duyulan hallerini de yakalar: jarviz, carvis, carviz, garvis, jarvus...
    private static final Pattern WAKE_NORM =
            Pattern.compile("\\b[jcg]ar[vw][iu][sz]\\w*");
    private static final Pattern WAKE_RAW =
            Pattern.compile("(?iu)\\b[jcgç]ar[vw][iıu][sszş]\\w*[,:\\s]*");

    private void onHeard(String text) {
        if (wakeOn && !awaitingCommand) {
            String t = norm(text);
            boolean hasWake = WAKE_NORM.matcher(t).find();
            if (!hasWake) {
                if (subText != null) subText.setText("Duyuldu: \"" + text + "\" (\"Jarvis\" bekleniyor)");
                main.postDelayed(() -> {
                    if (!destroyed && wakeOn && !listening && !speakingNow) {
                        startListening();
                    }
                }, 500L);
                return;
            }
            String stripped = WAKE_RAW.matcher(text).replaceAll("").trim();
            if (!stripped.isEmpty()) {
                awaitingCommand = false;
                submit(stripped);
                return;
            }
            awaitingCommand = true;
            addBubble(text, true);
            say("Efendim?");
            return;
        }
        awaitingCommand = false;
        submit(text);
    }

    /* ============================ giris akisi ============================ */

    private void submit(String raw) {
        final String text = raw == null ? "" : raw.trim();
        if (text.isEmpty()) return;
        if (input != null) input.setText("");

        listening = false;
        awaitingCommand = false;
        releaseRecognizer();

        addBubble(text, true);

        if (!runCommand(text)) {
            askAi(text);
        }
    }

    /* ============================ komut motoru ============================ */

    private static String norm(String s) {
        String lower = s.toLowerCase(new Locale("tr", "TR"))
                .replace('\u2019', '\'')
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

    private boolean runCommand(String raw) {
        String t = norm(raw);
        Log.d(TAG, "runCommand: raw=\"" + raw + "\" norm=\"" + t + "\"");

        // Selamlama / kimlik
        if (t.matches("^(selam|merhaba|hey|gunaydin|iyi aksamlar|iyi geceler|alo)\\b.*") || t.equals("jarvis")) {
            say("Efendim, hoş geldiniz. Emrinizdeyim.");
            return true;
        }
        if (has(t, "sen kimsin", "adin ne", "kimsin", "kendini tanit")) {
            say("Ben J.A.R.V.I.S., efendim. Sizin kişisel asistanınızım. Uygulama açma, arama, kamera, flaş, konum, not, alarm, ses ayarı ve sohbet işlerinizi yapabilirim.");
            return true;
        }
        if (has(t, "tesekkur", "sag ol", "sagol", "eyvallah")) {
            say("Rica ederim efendim. Her zaman.");
            return true;
        }

        // Proaktif mod
        if (has(t, "proaktif", "nobet modu")) {
            boolean off = has(t, "kapat", "durdur", "iptal");
            setProactive(!off);
            say(off ? "Nöbet modu kapatıldı efendim." : "Nöbet modu açıldı efendim. Önemli gelişmeleri size kendiliğimden bildireceğim.");
            return true;
        }

        // Sohbet ekranını temizle
        if (has(t, "ekrani temizle", "sohbeti temizle", "konusmayi temizle")) {
            if (chat != null) chat.removeAllViews();
            history.clear();
            say("Ekranı temizledim efendim.");
            return true;
        }

        // Saat / tarih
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

        // Pil
        if (has(t, "pil", "sarj", "batarya")) {
            Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b == null) {
                say("Pil bilgisini okuyamadım efendim.");
                return true;
            }
            int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int pct = scale > 0 && level >= 0 ? (int) (level * 100f / scale) : -1;
            int st = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            say("Pil yüzde " + pct + " efendim, " + (charging ? "şarj oluyor." : "şarjda değil."));
            return true;
        }

        // Ses seviyesi kontrolü
        if (has(t, "sesi ac", "sesi yukselt", "sesi arttir")) {
            adjustVolume(true);
            return true;
        }
        if (has(t, "sesi kis", "sesi azalt", "sessize al")) {
            adjustVolume(false);
            return true;
        }

        // Alarm / zamanlayıcı
        if (has(t, "alarm kur", "alarm ac", "zamanlayici", "kronometre")) {
            openAlarmApp(t);
            return true;
        }

        // Fotoğraf / kamera
        if (has(t, "fotograf cek", "resim cek", "selfie", "foto cek", "kamera ac", "kamerayi ac", "kamerayi baslat") || t.equals("kamera")) {
            takePhoto();
            return true;
        }

        // Flas / fener
        if (has(t, "flas", "fener", "isigi ac", "isigi kapat", "el feneri")) {
            toggleTorch();
            return true;
        }

        // Konum
        if (has(t, "haritada goster", "haritayi ac")) {
            findLocation(true);
            return true;
        }
        if (has(t, "konum", "neredeyim", "neredeyiz")) {
            findLocation(false);
            return true;
        }

        // Notlar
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

        // Saka
        if (has(t, "saka", "fikra")) {
            String[] jokes = {
                    "Efendim, yapay zekâlar tatil yapmaz; çünkü sürekli işlem halindedir.",
                    "Efendim, bilgisayar neden denize girmiş? Dalgaları yakalamak için.",
                    "Efendim, bir programcı karanlıkta neden yürüyemez? Yolu debug etmesi gerekir."
            };
            say(jokes[(int) (Math.random() * jokes.length)]);
            return true;
        }

        // Muzik / sarki
        if (has(t, "muzik ac", "sarki ac", "muzik cal", "sarki cal")) {
            String track = raw.replaceAll("(?iu).*?(müzik|muzik|şarkı|sarki)\\s*(aç|ac|çal|cal)?\\s*", "").trim();
            openUrl(track.isEmpty()
                    ? "https://open.spotify.com"
                    : "https://www.youtube.com/results?search_query=" + Uri.encode(track));
            say(track.isEmpty() ? "Müzik uygulamasını açıyorum efendim." : track + " çalıyorum efendim.");
            return true;
        }

        // Arama (web)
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

        // Telefon aramasi: "Ahmet'i ara", "annemi ara", "05321234567 ara"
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

        // Mesaj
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

        // Uygulama acma
        boolean wantsOpen = has(t, "ac", "baslat", "calistir", "gir", "uygulamasi", "uygulamayi");
        for (Map.Entry<String, String[]> e : APPS.entrySet()) {
            String keyNorm = norm(e.getKey());
            if (t.contains(keyNorm) && (wantsOpen || t.split("\\s+").length <= 3)) {
                String[] v = e.getValue();
                say(v[0] + " açılıyor efendim.");
                launchApp(v[0], v[1], v[2], v[3]);
                return true;
            }
        }

        if (has(t, "yardim", "neler yapabilirsin", "komutlar")) {
            say("Efendim; uygulama açma, arama, kamera ve flaş, saat/tarih/pil/konum, not alma, alarm, ses ayarı ve nöbet modu işlerini yapabilirim.");
            addBubble("WhatsApp'ı aç · Ahmet'i ara · kamerayı aç · flaşı aç · not al … · pil durumu · konumum neresi · sesi aç/kıs · nöbet modunu aç/kapat · ekranı temizle", false);
            return true;
        }

        return false;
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
        String[] found = null;
        String[] variants = new String[]{
                name,
                name.length() > 2 ? name.substring(0, name.length() - 1) : null,
                name.length() > 3 ? name.substring(0, name.length() - 2) : null
        };
        for (String v : variants) {
            if (v == null || v.trim().length() < 2) continue;
            found = findContact(v.trim());
            if (found != null) break;
        }
        if (found == null) {
            say(name + " adında bir kişiyi rehberde bulamadım efendim.");
            return;
        }
        placeCall(found[0], found[1]);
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

    private void placeCall(String label, String number) {
        String clean = number.replaceAll("[^0-9+*#]", "");
        Uri uri = Uri.fromParts("tel", clean, null);
        boolean canCall = Build.VERSION.SDK_INT < Build.VERSION_CODES.M
                || checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        try {
            say(label + " aranıyor efendim.");
            Intent i = new Intent(canCall ? Intent.ACTION_CALL : Intent.ACTION_DIAL, uri);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (SecurityException se) {
            try {
                Intent i = new Intent(Intent.ACTION_DIAL, uri);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
                say("Arama başlatılamadı efendim.");
            }
        } catch (ActivityNotFoundException e) {
            say("Arama uygulaması bulunamadı efendim.");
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
        if (normText.contains("alarm") && hm.find()) {
            try {
                int hour = Integer.parseInt(hm.group(1));
                int minute = hm.group(2) != null ? Integer.parseInt(hm.group(2)) : 0;
                Intent intent = new Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, hour)
                        .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, false);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                say(String.format(Locale.getDefault(), "%02d:%02d saatine alarm ayarlanıyor efendim.", hour, minute));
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

    private void launchApp(String label, String pkg, String scheme, String web) {
        if ("Ayarlar".equals(label)) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception e) {
                say("Ayarlar açılamadı efendim.");
            }
            return;
        }
        if (pkg != null) {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) {
                try {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    return;
                } catch (Exception ignored) {
                }
            }
        }
        if (scheme != null) {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(scheme));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                return;
            } catch (ActivityNotFoundException ignored) {
            }
        }
        if (web != null) {
            openUrl(web);
            return;
        }
        say(label + " bu cihazda kurulu değil efendim.");
    }

    private void openUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            say("Açacak bir uygulama bulamadım efendim.");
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
        final boolean[] delivered = new boolean[]{false};
        final LocationListener listener = new LocationListener() {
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

        if (requestCode == REQ_CALL) {
            if (all && pendingAction != null) {
                Runnable a = pendingAction;
                pendingAction = null;
                a.run();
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

    /* ============================ Gemini ============================ */

    private void checkAiStatus() {
        String key = BuildConfig.GEMINI_KEY;
        if (key == null || key.trim().isEmpty()) {
            addBubble("AI beyni: anahtar yok. Komutlar çalışıyor efendim; serbest sohbet için Gemini anahtarı gerekli.", false);
        }
    }

    private void askAi(final String text) {
        history.add(new String[]{"user", text});
        if (history.size() > 12) history.remove(0);
        if (subText != null) subText.setText("Düşünüyorum efendim…");
        setState(2);

        new Thread(() -> {
            String reply = null;
            int code = -1;
            HttpURLConnection c = null;
            try {
                JSONArray contents = new JSONArray();
                for (String[] m : history) {
                    JSONObject o = new JSONObject();
                    o.put("role", "assistant".equals(m[0]) ? "model" : "user");
                    o.put("parts", new JSONArray().put(new JSONObject().put("text", m[1])));
                    contents.put(o);
                }
                JSONObject body = new JSONObject();
                body.put("contents", contents);
                body.put("systemInstruction", new JSONObject()
                        .put("parts", new JSONArray().put(new JSONObject().put("text", SYSTEM_PROMPT))));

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

                code = c.getResponseCode();
                InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String resp = readAll(is);
                if (code == 200 && resp != null && !resp.trim().isEmpty()) {
                    reply = new JSONObject(resp)
                            .getJSONArray("candidates").getJSONObject(0)
                            .getJSONObject("content").getJSONArray("parts")
                            .getJSONObject(0).getString("text");
                } else {
                    Log.w(TAG, "gemini " + code + ": " + resp);
                }
            } catch (Exception e) {
                Log.w(TAG, "ai error", e);
            } finally {
                if (c != null) {
                    try {
                        c.disconnect();
                    } catch (Exception ignored) {
                    }
                }
            }

            final String r = reply == null ? null : reply.replace("*", "").replace("#", "").trim();
            final int httpCode = code;
            runOnUiThread(() -> {
                if (destroyed) return;
                setState(0);
                if (r != null && !r.isEmpty()) {
                    history.add(new String[]{"assistant", r});
                    say(r);
                } else if (httpCode == 400 || httpCode == 403) {
                    say("Anahtar ya da model reddedildi efendim, kontrol etmek gerek.");
                } else if (httpCode == 429) {
                    say("Biraz çok soru sordunuz efendim. Birkaç dakika sonra deneyin.");
                } else {
                    say("Anlayamadım efendim. İnternet bağlantınızı kontrol edin ya da 'yardım' deyin.");
                }
            });
        }).start();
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

    private void showSettings() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(dp(20), dp(14), dp(20), dp(6));

        final CheckBox voice = new CheckBox(this);
        voice.setText("Sesli yanıt");
        voice.setTextColor(C_TEXT);
        voice.setChecked(voiceOn);
        ll.addView(voice);

        final CheckBox wake = new CheckBox(this);
        wake.setText("\"Jarvis\" ile uyandır");
        wake.setTextColor(C_TEXT);
        wake.setChecked(wakeOn);
        ll.addView(wake);

        final CheckBox proactive = new CheckBox(this);
        proactive.setText("Nöbet modu (sormadan haber ver)");
        proactive.setTextColor(C_TEXT);
        proactive.setChecked(proactiveOn);
        ll.addView(proactive);

        Button permMic = smallButton("MİKROFON İZNİ");
        permMic.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_MIC);
            }
        });
        ll.addView(permMic);

        Button permCam = smallButton("KAMERA İZNİ");
        permCam.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM);
            }
        });
        ll.addView(permCam);

        Button permLoc = smallButton("KONUM İZNİ");
        permLoc.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            }
        });
        ll.addView(permLoc);

        Button permCall = smallButton("REHBER VE ARAMA İZNİ");
        permCall.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{
                        Manifest.permission.READ_CONTACTS,
                        Manifest.permission.CALL_PHONE}, REQ_CALL);
            }
        });
        ll.addView(permCall);

        Button permCal = smallButton("TAKVİM İZNİ");
        permCal.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(new String[]{
                        Manifest.permission.READ_CALENDAR,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_CAL);
            }
        });
        ll.addView(permCal);

        Button permNotif = smallButton("BİLDİRİM İZNİ");
        permNotif.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            } else {
                Toast.makeText(this, "Bu sürümde bildirim izni gerekmiyor.", Toast.LENGTH_SHORT).show();
            }
        });
        ll.addView(permNotif);

        Button permListener = smallButton("BİLDİRİM ERİŞİMİ (MESAJ OKUMA)");
        permListener.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } catch (Exception e) {
                Toast.makeText(this, "Ayar ekranı açılamadı.", Toast.LENGTH_SHORT).show();
            }
        });
        ll.addView(permListener);

        Button appSettings = smallButton("UYGULAMA AYARLARI");
        appSettings.setOnClickListener(v -> {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        });
        ll.addView(appSettings);

        TextView hint = new TextView(this);
        hint.setText("AI beyni: Gemini\nJARVIS v1.3 · kırmızı tema");
        hint.setTextColor(C_MUTED);
        hint.setTextSize(10);
        hint.setPadding(0, dp(10), 0, 0);
        ll.addView(hint);

        ScrollView sv = new ScrollView(this);
        sv.addView(ll);

        new AlertDialog.Builder(this)
                .setTitle("Sistem ayarları")
                .setView(sv)
                .setPositiveButton("KAYDET", (d, w) -> {
                    voiceOn = voice.isChecked();
                    boolean newWake = wake.isChecked();
                    prefs.edit().putBoolean("voice", voiceOn).putBoolean("wake", newWake).apply();
                    wakeOn = newWake;
                    boolean newProactive = proactive.isChecked();
                    if (newProactive != proactiveOn) {
                        setProactive(newProactive);
                    }
                    if (wakeOn) {
                        say("Uyandırma sözcüğü açık efendim. Adımı söylemeniz yeterli.");
                    } else {
                        stopListening();
                    }
                })
                .setNegativeButton("KAPAT", null)
                .show();
    }

    private class ReactorView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int state = 0;

        public ReactorView(Activity context) {
            super(context);
        }

        public void setState(int value) {
            state = value;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = Math.min(getWidth(), getHeight()) * 0.30f;

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3f);
            paint.setColor(state == 1 ? Color.RED : 0xFFFF5F6D);

            canvas.drawCircle(cx, cy, radius, paint);
            canvas.drawCircle(cx, cy, radius * 0.72f, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(18f);
            canvas.drawText("J.A.R.V.I.S", cx, cy + 7f, paint);
        }
    }

    /* ============================ nöbet servisi (iç sınıf) ============================ */

    public static class JarvisService extends Service implements TextToSpeech.OnInitListener {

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

    public static class Listener extends NotificationListenerService {
        @Override
        public void onNotificationPosted(StatusBarNotification sbn) {
            if (JarvisService.instance == null || sbn == null) return;
            if ((sbn.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

            String pkg = sbn.getPackageName();
            if (!(pkg.contains("whatsapp") || pkg.contains("telegram")
                    || pkg.contains("messaging") || pkg.contains("google.android.gm"))) return;

            CharSequence title = sbn.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
            if (title != null && title.length() > 0) {
                JarvisService.instance.speak("Efendim, " + title + " size mesaj gönderdi.");
            }
        }
    }
            }
