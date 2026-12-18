package com.example.qrattendanceapp.auth;

import android.content.Context;
import android.content.SharedPreferences;

public final class LoginSession {
    private static final String PREFS_NAME = "login_session";
    private static final String KEY_USER_ID = "user_id";

    private LoginSession() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void remember(Context context, long userId) {
        prefs(context).edit().putLong(KEY_USER_ID, userId).apply();
    }

    public static long getRememberedUserId(Context context) {
        return prefs(context).getLong(KEY_USER_ID, -1L);
    }

    public static void clear(Context context) {
        prefs(context).edit().remove(KEY_USER_ID).apply();
    }
}