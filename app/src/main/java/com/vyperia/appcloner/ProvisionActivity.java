package com.vyperia.appcloner;

import android.app.Activity;
import android.os.Bundle;

public class ProvisionActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Profile.configure(this);
        setResult(RESULT_OK);
        finish();
    }
}
