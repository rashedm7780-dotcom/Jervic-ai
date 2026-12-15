package com.example.jarvis;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView webView;
    private static final int PERMISSION_REQUEST = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.addJavascriptInterface(new AndroidBridge(), "Android");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                            == PackageManager.PERMISSION_GRANTED) {
                        request.grant(request.getResources());
                    } else {
                        request.deny();
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},
                                PERMISSION_REQUEST);
                    }
                });
            }
        });
        requestNeededPermissions();
        webView.loadUrl("file:///android_asset/index.html");
    }

    private void requestNeededPermissions() {
        java.util.ArrayList<String> needed = new java.util.ArrayList<>();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.RECORD_AUDIO);
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        if (!needed.isEmpty())
            requestPermissions(needed.toArray(new String[0]), PERMISSION_REQUEST);
    }

    private class AndroidBridge {
        @android.webkit.JavascriptInterface
        public void startAlwaysListening() {
            runOnUiThread(() -> {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(MainActivity.this, "Please allow microphone permission first.", Toast.LENGTH_LONG).show();
                    requestNeededPermissions();
                    return;
                }
                Intent intent = new Intent(MainActivity.this, AlwaysListeningService.class);
                intent.setAction(AlwaysListeningService.ACTION_START);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent);
                else startService(intent);
                Toast.makeText(MainActivity.this, "JARVIS background listening started", Toast.LENGTH_SHORT).show();
            });
        }

        @android.webkit.JavascriptInterface
        public void stopAlwaysListening() {
            Intent intent = new Intent(MainActivity.this, AlwaysListeningService.class);
            intent.setAction(AlwaysListeningService.ACTION_STOP);
            startService(intent);
        }

        @android.webkit.JavascriptInterface
        public void openApp(String key) {
            runOnUiThread(() -> launchApp(key));
        }
    }

    private void launchApp(String key) {
        String pkg;
        String url;
        switch (key) {
            case "youtube": pkg="com.google.android.youtube"; url="https://www.youtube.com"; break;
            case "whatsapp": pkg="com.whatsapp"; url="https://www.whatsapp.com"; break;
            case "facebook": pkg="com.facebook.katana"; url="https://www.facebook.com"; break;
            case "chrome": pkg="com.android.chrome"; url="https://www.google.com"; break;
            case "maps": pkg="com.google.android.apps.maps"; url="https://maps.google.com"; break;
            case "gmail": pkg="com.google.android.gm"; url="https://mail.google.com"; break;
            default: return;
        }
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        try {
            if (launch != null) startActivity(launch);
            else startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Could not open app", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
