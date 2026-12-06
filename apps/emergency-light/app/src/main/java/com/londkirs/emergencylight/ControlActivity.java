package com.londkirs.emergencylight;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

// A user tap opens a visible activity before starting the camera foreground service.
public class ControlActivity extends MainActivity {
    static Intent intent(Context context) {
        return new Intent(context, ControlActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }
    static PendingIntent tap(Context context) {
        return PendingIntent.getActivity(context, 10, intent(context), PendingIntent.FLAG_IMMUTABLE);
    }
}
