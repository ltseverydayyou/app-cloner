package com.vyperia.appcloner;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

public class Admin extends DeviceAdminReceiver {
    @Override public void onProfileProvisioningComplete(Context ctx, Intent intent) {
        Profile.configure(ctx);
    }
}
