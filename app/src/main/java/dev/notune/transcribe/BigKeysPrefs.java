package dev.notune.transcribe;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Properties;

/**
 * The Big keys settings: one small properties file in the app's files dir,
 * like the other settings files, read by the keyboard service each time it
 * opens. The quick replies are the user's own phrases for the speak
 * screen; they stay on the phone and never go into the metrics.
 */
final class BigKeysPrefs {
    private static final String TAG = "BigKeysPrefs";
    private static final String FILE_NAME = "big_keys.properties";

    static final int REPLY_COUNT = 6;
    static final int EMOJI_COUNT = 4;

    /** What the favourite emoji keys go round, in this order. */
    static final String[] EMOJI_CHOICES = {"❤️", "😘", "👍", "😂", "🙏", "😊", "🌹", "👋", "🎉", "😢"};

    private static final String ENABLED = "enabled";
    private static final String EXTRA_LARGE = "extra_large";
    private static final String QWERTY = "qwerty";
    private static final String LIFT_TO_TYPE = "lift_to_type";
    private static final String START_ON_SPEAK = "start_on_speak";
    private static final String READ_ALOUD = "read_aloud";
    private static final String REPLY = "reply_";
    private static final String EMOJI = "emoji_";

    private BigKeysPrefs() {}

    static boolean isEnabled(Context c) {
        return load(c).getProperty(ENABLED, "false").equals("true");
    }

    /** Large: about half the screen's height; Extra large: a bit more. */
    static boolean isExtraLarge(Context c) {
        return load(c).getProperty(EXTRA_LARGE, "false").equals("true");
    }

    /** AZERTY unless chosen otherwise; QWERTY by default where French isn't the phone's language. */
    static boolean isQwerty(Context c) {
        String v = load(c).getProperty(QWERTY);
        if (v != null) return v.equals("true");
        return !"fr".equals(Locale.getDefault().getLanguage());
    }

    static boolean liftToType(Context c) {
        return load(c).getProperty(LIFT_TO_TYPE, "true").equals("true");
    }

    static boolean startOnSpeak(Context c) {
        return load(c).getProperty(START_ON_SPEAK, "true").equals("true");
    }

    static boolean readAloud(Context c) {
        return load(c).getProperty(READ_ALOUD, "true").equals("true");
    }

    /**
     * The six quick replies: the user's own, or the defaults of the
     * language the context's resources are in.
     */
    static String[] replies(Context c) {
        Properties p = load(c);
        String[] defaults = c.getResources().getStringArray(R.array.big_keys_default_replies);
        String[] out = new String[REPLY_COUNT];
        for (int i = 0; i < REPLY_COUNT; i++) {
            String v = p.getProperty(REPLY + i);
            out[i] = v != null && !v.trim().isEmpty() ? v.trim()
                    : i < defaults.length ? defaults[i] : "";
        }
        return out;
    }

    /** True once the user has typed their own text for this reply. */
    static boolean isOwnReply(Context c, int i) {
        String v = load(c).getProperty(REPLY + i);
        return v != null && !v.trim().isEmpty();
    }

    static String[] emoji(Context c) {
        Properties p = load(c);
        String[] out = new String[EMOJI_COUNT];
        for (int i = 0; i < EMOJI_COUNT; i++) {
            out[i] = p.getProperty(EMOJI + i, EMOJI_CHOICES[i]);
        }
        return out;
    }

    static void setEnabled(Context c, boolean on) { set(c, ENABLED, on); }
    static void setExtraLarge(Context c, boolean on) { set(c, EXTRA_LARGE, on); }
    static void setQwerty(Context c, boolean on) { set(c, QWERTY, on); }
    static void setLiftToType(Context c, boolean on) { set(c, LIFT_TO_TYPE, on); }
    static void setStartOnSpeak(Context c, boolean on) { set(c, START_ON_SPEAK, on); }
    static void setReadAloud(Context c, boolean on) { set(c, READ_ALOUD, on); }

    /** An empty text goes back to the default reply. */
    static void setReply(Context c, int i, String text) {
        Properties p = load(c);
        if (text == null || text.trim().isEmpty()) p.remove(REPLY + i);
        else p.setProperty(REPLY + i, text.trim());
        save(c, p);
    }

    static void setEmoji(Context c, int i, String emoji) {
        Properties p = load(c);
        p.setProperty(EMOJI + i, emoji);
        save(c, p);
    }

    /** Changes when any setting changes: the keyboard rebuilds its view then. */
    static long stamp(Context c) {
        File f = file(c);
        return saves * 31 + (f.exists() ? f.lastModified() : 0);
    }

    /** Saves in this process (the app and the keyboard share it). */
    private static volatile long saves;

    private static void set(Context c, String key, boolean on) {
        Properties p = load(c);
        p.setProperty(key, on ? "true" : "false");
        save(c, p);
    }

    private static File file(Context c) {
        return new File(c.getFilesDir(), FILE_NAME);
    }

    private static Properties load(Context c) {
        Properties p = new Properties();
        File f = file(c);
        if (!f.exists()) return p;
        try (FileInputStream in = new FileInputStream(f)) {
            p.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) {
            Log.w(TAG, "Could not read the Big keys settings", e);
        }
        return p;
    }

    private static void save(Context c, Properties p) {
        try (FileOutputStream out = new FileOutputStream(file(c))) {
            java.io.Writer w = new java.io.OutputStreamWriter(out, java.nio.charset.StandardCharsets.UTF_8);
            p.store(w, null);
            w.flush();
            saves++;
        } catch (IOException e) {
            Log.w(TAG, "Could not save the Big keys settings", e);
        }
    }
}
