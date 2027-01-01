package com.cubeclash.game;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

/** Native activity, with a conservative rendering path and local crash diagnostics. */
public final class MainActivity extends Activity {
    private static final String TAG = "CubeClash";
    private static final String CRASH_FILE = "startup-crash.txt";
    private static boolean handlerInstalled;
    private CubeClashView gameView;
    private boolean showingError;
    private GameAudio audio;
    private boolean active;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        installCrashRecorder(getApplicationContext());
        try {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            String previous = readCrash();
            if (previous != null) {
                showError(previous);
            } else {
                openGame();
            }
        } catch (RuntimeException | LinkageError error) {
            showStartupError(error);
        }
    }

    private void openGame() {
        showingError = false;
        try {
            gameView = new CubeClashView(this);
            if(audio==null)audio=new GameAudio(this);
            gameView.setAudio(audio);
            if(active)audio.resume();
            setContentView(gameView);
            // The window and its decor are attached before requesting immersive mode.
            gameView.post(this::hideSystemBarsSafely);
        } catch (RuntimeException | LinkageError error) {
            showStartupError(error);
        }
    }

    @Override protected void onResume(){super.onResume();active=true;if(audio!=null&&!showingError)audio.resume();}
    @Override protected void onPause(){active=false;if(gameView!=null)gameView.pauseCombat();if(audio!=null)audio.pause();super.onPause();}
    @Override protected void onDestroy(){if(audio!=null){audio.release();audio=null;}super.onDestroy();}
    @Override public void onBackPressed() {
        if(gameView!=null && gameView.handleBack()) return;
        super.onBackPressed();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused && !showingError) hideSystemBarsSafely();
    }

    private void hideSystemBarsSafely() {
        if (showingError) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsController c = getWindow().getInsetsController();
                if (c != null) {
                    c.hide(WindowInsets.Type.systemBars());
                    c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    return;
                }
            }
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } catch (RuntimeException | LinkageError error) {
            // A vendor-specific immersive mode issue must never prevent the game launching.
            Log.w(TAG, "Immersive mode unavailable; continuing without it.", error);
        }
    }

    void showStartupError(Throwable error) {
        if (showingError) return;
        Log.e(TAG, "Startup failure", error);
        String report = stackTrace(error);
        try { writeCrash(getApplicationContext(), report); }
        catch (Exception ignored) { Log.w(TAG, "Could not save local crash report."); }
        showError(report);
    }

    private void showError(String report) {
        showingError = true;
        if(audio!=null)audio.pause();
        gameView = null;
        final float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(24 * density);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff081a28);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(pad, pad * 2, pad, pad);
        TextView title = new TextView(this);
        title.setText("Cube Clash – Startdiagnose");
        title.setTextSize(22);
        title.setTextColor(0xff70f5d0);
        body.addView(title);
        TextView message = new TextView(this);
        message.setText("Es ist ein Fehler aufgetreten. Schicke bitte einen Screenshot dieser Diagnose an den Entwickler. Es wurden keine Daten übertragen.\n\n"
                + "Android " + Build.VERSION.SDK_INT + " · Cube Clash 0.8.0\n\n" + report);
        message.setTextIsSelectable(true);
        message.setTextSize(14);
        message.setTextColor(0xfff8fbee);
        body.addView(message);
        Button retry = new Button(this);
        retry.setText("Erneut versuchen");
        retry.setOnClickListener(v -> {
            deleteFile(CRASH_FILE);
            openGame();
        });
        body.addView(retry);
        scroll.addView(body);
        setContentView(scroll);
    }

    private String readCrash() {
        File file = new File(getFilesDir(), CRASH_FILE);
        if (!file.isFile()) return null;
        try (FileInputStream in = new FileInputStream(file);
                ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1 && out.size() < 65536) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String stackTrace(Throwable error) {
        StringWriter out = new StringWriter();
        error.printStackTrace(new PrintWriter(out));
        return out.toString();
    }

    private static void writeCrash(Context context, String report) throws java.io.IOException {
        try (FileOutputStream out = context.openFileOutput(CRASH_FILE, Context.MODE_PRIVATE)) {
            out.write(report.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static synchronized void installCrashRecorder(Context context) {
        if (handlerInstalled) return;
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        if (previous == null) return;
        handlerInstalled = true;
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try { writeCrash(context, stackTrace(error)); }
            catch (Exception ignored) { /* Platform handler below still runs. */ }
            finally { previous.uncaughtException(thread, error); }
        });
    }
}
