package com.example.jarvis;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

public class AlwaysListeningService extends Service {
    public static final String ACTION_START = "com.example.jarvis.START_LISTENING";
    public static final String ACTION_STOP = "com.example.jarvis.STOP_LISTENING";
    private static final String CHANNEL_ID = "jarvis_mic_channel";
    private static final int NOTIFICATION_ID = 77;

    private SpeechRecognizer recognizer;
    private boolean running = false;
    private boolean restarting = false;
    private TextToSpeech tts;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(new Locale("bn", "BD"));
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED)
                    tts.setLanguage(Locale.ENGLISH);
            }
        });
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopListeningService();
            return START_NOT_STICKY;
        }
        if (!running) {
            startForeground(NOTIFICATION_ID, buildNotification());
            running = true;
            beginRecognition();
        }
        return START_STICKY;
    }

    private void beginRecognition() {
        if (!running || restarting) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak("ভয়েস রিকগনিশন সার্ভিস পাওয়া যাচ্ছে না।");
            stopListeningService();
            return;
        }
        try {
            if (recognizer != null) {
                recognizer.destroy();
                recognizer = null;
            }
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(android.os.Bundle params) {}
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRแmsReceived(float rmsdB) {}
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() { scheduleRestart(); }
                @Override public void onError(int error) { scheduleRestart(); }
                @Override public void onResults(android.os.Bundle results) {
                    ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) handleCommand(matches.get(0));
                    scheduleRestart();
                }
                @Override public void onPartialResults(android.os.Bundle partialResults) {}
                @Override public void onEvent(int eventType, android.os.Bundle params) {}
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD");
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD");
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
            recognizer.startListening(intent);
        } catch (Exception e) {
            scheduleRestart();
        }
    }

    private void scheduleRestart() {
        if (!running || restarting) return;
        restarting = true;
        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            restarting = false;
            beginRecognition();
        }, 900);
    }

    private void handleCommand(String raw) {
        String c = raw.toLowerCase(Locale.ROOT);
        String pkg = null, url = null, app = null;
        if (c.contains("youtube") || c.contains("ইউটিউব")) { app="YouTube"; pkg="com.google.android.youtube"; url="https://youtube.com"; }
        else if (c.contains("whatsapp") || c.contains("হোয়াটসঅ্যাপ") || c.contains("হোয়াটসঅ্যাপ")) { app="WhatsApp"; pkg="com.whatsapp"; url="https://whatsapp.com"; }
        else if (c.contains("facebook") || c.contains("ফেসবুক")) { app="Facebook"; pkg="com.facebook.katana"; url="https://facebook.com"; }
        else if (c.contains("chrome") || c.contains("ক্রোম")) { app="Chrome"; pkg="com.android.chrome"; url="https://google.com"; }
        else if (c.contains("maps") || c.contains("map") || c.contains("ম্যাপ")) { app="Google Maps"; pkg="com.google.android.apps.maps"; url="https://maps.google.com"; }
        else if (c.contains("gmail") || c.contains("জিমেইল")) { app="Gmail"; pkg="com.google.android.gm"; url="https://mail.google.com"; }

        if (app != null) {
            speak(app + " খুলছি।");
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            try {
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                } else {
                    Intent browser = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
                    browser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(browser);
                }
            } catch (Exception ignored) {}
        }
    }

    private void speak(String text) {
        if (tts != null) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply");
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        return new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("JARVIS is listening")
                .setContentText("Microphone active. Tap to open JARVIS.")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "JARVIS microphone",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Shows when JARVIS background voice listening is active.");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private void stopListeningService() {
        running = false;
        if (recognizer != null) {
            recognizer.cancel();
            recognizer.destroy();
            recognizer = null;
        }
        if (tts != null) tts.stop();
        stopForeground(true);
        stopSelf();
    }

    @Override public void onDestroy() {
        running = false;
        if (recognizer != null) recognizer.destroy();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
