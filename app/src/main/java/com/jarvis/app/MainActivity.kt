package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.InputType
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private lateinit var rec: SpeechRecognizer
    private lateinit var out: TextView
    private lateinit var keyBox: EditText
    private val history = JSONArray()
    private var chatMode = false
    private val system = "Sen Jarvis'sin: kibar, zeki, hafif esprili, soğukkanlı. " +
        "Kullanıcıya efendim diye hitap et. Cevapların kısa olsun, liste ve başlık kullanma. " +
        "Kullanıcı aşağıdaki işlerden birini isterse SADECE ilgili JSON'u yaz, başka hiçbir şey yazma. " +
        "Alarm (saat 24 saatlik, istenen saati yaz): " +
        "{\"action\":\"alarm\",\"hour\":7,\"minute\":30,\"say\":\"Alarmı kurdum efendim.\"} " +
        "Zamanlayıcı (süreyi saniye olarak yaz): " +
        "{\"action\":\"timer\",\"seconds\":600,\"say\":\"Zamanlayıcı başladı efendim.\"} " +
        "Wi-Fi ayarları: " +
        "{\"action\":\"wifi\",\"say\":\"Wi-Fi ayarlarını açıyorum efendim.\"} " +
        "Bluetooth ayarları: " +
        "{\"action\":\"bluetooth\",\"say\":\"Bluetooth ayarlarını açıyorum efendim.\"} " +
        "Genel ayarlar: " +
        "{\"action\":\"settings\",\"say\":\"Ayarları açıyorum efendim.\"} " +
        "Kamera: " +
        "{\"action\":\"camera\",\"say\":\"Kamerayı açıyorum efendim.\"} " +
        "Sesi artırma: " +
        "{\"action\":\"volume_up\",\"say\":\"Sesi artırıyorum efendim.\"} " +
        "Sesi kısma: " +
        "{\"action\":\"volume_down\",\"say\":\"Sesi kısıyorum efendim.\"} " +
        "Sessize alma: " +
        "{\"action\":\"mute\",\"say\":\"Sessize aldım efendim.\"} " +
        "Uygulama açma (sadece uygulamanın adını yaz): " +
        "{\"action\":\"open_app\",\"name\":\"YouTube\",\"say\":\"YouTube'u açıyorum efendim.\"} " +
        "İnternette arama (Google): " +
        "{\"action\":\"web_search\",\"query\":\"yarınki hava durumu\",\"say\":\"Aratıyorum efendim.\"} " +
        "YouTube'da arama: " +
        "{\"action\":\"youtube_search\",\"query\":\"sakin müzik\",\"say\":\"YouTube'da arıyorum efendim.\"} " +
        "Haritada yer gösterme ya da yol tarifi: " +
        "{\"action\":\"map\",\"place\":\"Kızılay Ankara\",\"say\":\"Haritada gösteriyorum efendim.\"} " +
        "Telefon numarası tuşlama (sadece rakamları yaz, arama ekranı açılır): " +
        "{\"action\":\"dial\",\"number\":\"05551234567\",\"say\":\"Numarayı tuşladım efendim.\"} " +
        "Rehberdeki kişiyi arama (kişi adını yalın hâliyle yaz, örneğin Anneyi için Anne, Ali'yi için Ali): " +
        "{\"action\":\"call_contact\",\"name\":\"Anne\",\"say\":\"Anneyi arıyorum efendim.\"} " +
        "Rehberdeki kişiye mesaj hazırlama (kişi adı yalın hâlde, mesaj metnini kullanıcının söylediği gibi yaz): " +
        "{\"action\":\"sms\",\"name\":\"Ali\",\"text\":\"Geliyorum\",\"say\":\"Mesajı hazırladım efendim, gönder tuşuna basmanız yeterli.\"} " +
        "Bunların dışındaki her durumda normal, kısa bir cevap ver."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissions(
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS), 1
        )
        tts = TextToSpeech(this, this)
        val prefs = getSharedPreferences("j", MODE_PRIVATE)

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(48, 120, 48, 48)

        keyBox = EditText(this)
        keyBox.hint = "Gemini API anahtarı"
        keyBox.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        keyBox.setText(prefs.getString("key", ""))

        val save = Button(this)
        save.text = "Anahtarı kaydet"
        save.setOnClickListener {
            prefs.edit().putString("key", keyBox.text.toString().trim()).apply()
            out.text = "Kaydedildi efendim."
        }

        val talk = Button(this)
        talk.text = "Konuş"
        talk.setOnClickListener {
            chatMode = !chatMode
            talk.text = if (chatMode) "Durdur" else "Konuş"
            if (chatMode) {
                listen()
            } else {
                tts.stop()
                rec.cancel()
                out.text = "Dinlemeyi bıraktım efendim."
            }
        }

        out = TextView(this)
        out.textSize = 20f
        out.text = "Hizmetinizdeyim efendim."

        box.addView(keyBox); box.addView(save); box.addView(talk); box.addView(out)
        setContentView(box)

        rec = SpeechRecognizer.createSpeechRecognizer(this)
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) {
                if (chatMode && (error == 6 || error == 7)) listen()
                else out.text = "Sizi duyamadım efendim. (hata $error)"
            }
            override fun onResults(results: Bundle?) {
                val t = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (t != null) ask(t)
            }
        })
    }

    override fun onInit(status: Int) {
        tts.language = Locale("tr", "TR")
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onError(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                if (chatMode) runOnUiThread { listen() }
            }
        })
    }

    private fun listen() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
        out.text = "Dinliyorum efendim..."
        rec.startListening(i)
    }

    private fun say(text: String) {
        out.text = text
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "j")
    }

    private fun findNumber(name: String): String? {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
        val want = name.lowercase(Locale("tr")).trim()
        if (want.isEmpty()) return null
        val cur = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null, null, null
        ) ?: return null
        cur.use {
            while (it.moveToNext()) {
                val n = it.getString(0)?.lowercase(Locale("tr")) ?: continue
                if (n.contains(want)) return it.getString(1)
            }
        }
        return null
    }

    private fun runAction(a: String): String? {
        val s = a.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        if (!s.startsWith("{")) return null

        return try {
            val j = JSONObject(s)
            val sayText = j.optString("say", "Tamamdır efendim.")

            when (j.getString("action")) {
                "alarm" -> startActivity(
                    Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, j.getInt("hour"))
                        .putExtra(AlarmClock.EXTRA_MINUTES, j.getInt("minute"))
                        .putExtra(AlarmClock.EXTRA_MESSAGE, "Jarvis")
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                )
                "timer" -> startActivity(
                    Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, j.getInt("seconds"))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                )
                "wifi" -> startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))
                "bluetooth" -> startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                "settings" -> startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                "camera" -> startActivity(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE))
                "volume_up" -> {
                    val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                }
                "volume_down" -> {
                    val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                }
                "mute" -> {
                    val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                }
                "open_app" -> {
                    val name = j.getString("name").lowercase(Locale("tr"))
                    val pm = packageManager
                    val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    val app = pm.queryIntentActivities(launch, 0).firstOrNull {
                        it.loadLabel(pm).toString().lowercase(Locale("tr")).contains(name)
                    }
                    if (app == null) return "$name adlı uygulamayı bulamadım efendim."
                    pm.getLaunchIntentForPackage(app.activityInfo.packageName)?.let { startActivity(it) }
                }
                "web_search" -> startActivity(
                    Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.google.com/search?q=" + Uri.encode(j.getString("query"))))
                )
                "youtube_search" -> startActivity(
                    Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(j.getString("query"))))
                )
                "map" -> startActivity(
                    Intent(Intent.ACTION_VIEW,
                        Uri.parse("geo:0,0?q=" + Uri.encode(j.getString("place"))))
                )
                "dial" -> {
                    val num = j.getString("number").filter { it.isDigit() || it == '+' }
                    if (num.isEmpty()) return "Numarayı anlayamadım efendim."
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
                }
                "call_contact" -> {
                    val who = j.getString("name")
                    val raw = findNumber(who)
                        ?: return "Rehberde $who adlı kişiyi bulamadım efendim. Rehber iznini verdiniz mi?"
                    val num = raw.filter { it.isDigit() || it == '+' }
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
                }
                "sms" -> {
                    val who = j.getString("name")
                    val raw = findNumber(who)
                        ?: return "Rehberde $who adlı kişiyi bulamadım efendim. Rehber iznini verdiniz mi?"
                    val num = raw.filter { it.isDigit() || it == '+' }
                    startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$num"))
                            .putExtra("sms_body", j.optString("text", ""))
                    )
                }
                else -> return null
            }

            sayText
        } catch (e: Exception) {
            "Bu işi yapamadım efendim."
        }
    }

    private fun msg(role: String, text: String): JSONObject =
        JSONObject().put("role", role)
            .put("parts", JSONArray().put(JSONObject().put("text", text)))

    private fun ask(text: String) {
        out.text = "Siz: $text"
        val key = getSharedPreferences("j", MODE_PRIVATE).getString("key", "") ?: ""
        history.put(msg("user", text))
        thread {
            val answer = try {
                val body = JSONObject()
                    .put("systemInstruction", JSONObject().put("parts",
                        JSONArray().put(JSONObject().put("text", system))))
                    .put("contents", history)
                val c = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-lite-latest:generateContent")
                    .openConnection() as HttpURLConnection
                c.requestMethod = "POST"
                c.connectTimeout = 15000
                c.readTimeout = 40000
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("x-goog-api-key", key)
                c.doOutput = true
                c.outputStream.write(body.toString().toByteArray())
                val ok = c.responseCode in 200..299
                val resp = (if (ok) c.inputStream else c.errorStream).bufferedReader().readText()
                if (ok) {
                    val a = JSONObject(resp).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                    history.put(msg("model", a))
                    a
                } else {
                    history.remove(history.length() - 1)
                    "Bir sorun çıktı efendim: " + resp.take(150)
                }
            } catch (e: Exception) {
                history.remove(history.length() - 1)
                "Bağlantı sorunu efendim: " + (e.message ?: "")
            }
            runOnUiThread { say(runAction(answer) ?: answer) }
        }
    }
}
