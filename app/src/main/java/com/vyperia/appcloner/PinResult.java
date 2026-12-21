package com.vyperia.appcloner;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class PinResult extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        Toast.makeText(ctx, "Shortcut added", Toast.LENGTH_SHORT).show();
    }
}
