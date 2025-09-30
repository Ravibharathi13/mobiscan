package com.example.mobiscan;

import android.content.Context;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;

public class AlarmPlayer {
    private static Ringtone ringtone;
    public static void playIfAuthorized(Context ctx, String senderNumber) {
        try {
            // Compare normalized phone numbers to handle +91 / 0-prefix / spaces, etc.
            String alt = PrefsManager.getAlternateNumber(ctx);
            if (isSameNumber(alt, senderNumber)) {
                forceAudible(ctx);
                ensureRingtone(ctx);
                if (ringtone != null && !ringtone.isPlaying()) ringtone.play();
            } else {
                // Not authorized → do nothing
            }
        } catch (Exception ignored) { }
    }

    public static void play(Context ctx) {
        try {
            forceAudible(ctx);
            ensureRingtone(ctx);
            if (ringtone != null && !ringtone.isPlaying()) ringtone.play();
        } catch (Exception ignored) { }
    }

    public static void stop(Context ctx) {
        try {
            if (ringtone != null && ringtone.isPlaying()) ringtone.stop();
            // Reset so next play() re-initializes cleanly
            ringtone = null;
        } catch (Exception ignored) { }
    }

    public static boolean isPlaying() {
        return ringtone != null && ringtone.isPlaying();
    }

    private static void forceAudible(Context ctx) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            try {
                am.setStreamVolume(AudioManager.STREAM_ALARM,
                        am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
                am.setStreamVolume(AudioManager.STREAM_MUSIC,
                        am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
            } catch (Exception ignored) { }
        }
    }

    private static void ensureRingtone(Context ctx) {
        if (ringtone == null) {
            Uri tone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (tone == null) tone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            ringtone = RingtoneManager.getRingtone(ctx, tone);
        }
    }

    private static boolean isSameNumber(String a, String b) {
        String na = normalize(a);
        String nb = normalize(b);
        if (na.isEmpty() || nb.isEmpty()) return false;
        return na.equals(nb) || na.endsWith(nb) || nb.endsWith(na);
    }

    private static String normalize(String s) {
        if (s == null) return "";
        // Keep only digits; drop spaces, +, -, etc. Also drop leading zeros.
        String digits = s.replaceAll("[^0-9]", "");
        return digits.replaceFirst("^0+", "");
    }
}
