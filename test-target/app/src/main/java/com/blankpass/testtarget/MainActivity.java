package com.blankpass.testtarget;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.bun.miitmdid.core.MdidSdkHelper;
import com.bun.miitmdid.interfaces.IIdentifier;
import com.bun.miitmdid.interfaces.IIdentifierListener;

import java.lang.reflect.Method;
import java.util.UUID;

public final class MainActivity extends Activity {
    private TextView output;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(20), dp(20), dp(20));
        root.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("BlankPass Test Target");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTextColor(Color.rgb(20, 90, 75));
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button refresh = new Button(this);
        refresh.setText("重新采集");
        refresh.setOnClickListener(v -> refreshValues());
        root.addView(refresh);

        output = new TextView(this);
        output.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        output.setTextColor(Color.BLACK);
        output.setTypeface(Typeface.MONOSPACE);
        output.setTextIsSelectable(true);
        output.setPadding(0, dp(16), 0, dp(16));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(output, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        refreshValues();
    }

    private void refreshValues() {
        StringBuilder text = new StringBuilder();
        text.append("Android ID: ").append(safe(() ->
                Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID))).append("\n\n");

        text.append("Manufacturer: ").append(Build.MANUFACTURER).append("\n");
        text.append("Brand: ").append(Build.BRAND).append("\n");
        text.append("Model: ").append(Build.MODEL).append("\n");
        text.append("Device: ").append(Build.DEVICE).append("\n");
        text.append("Product: ").append(Build.PRODUCT).append("\n");
        text.append("Board: ").append(Build.BOARD).append("\n");
        text.append("Hardware: ").append(Build.HARDWARE).append("\n\n");

        text.append("OS: Android ").append(Build.VERSION.RELEASE)
                .append(" / API ").append(Build.VERSION.SDK_INT).append("\n");
        text.append("Security patch: ").append(Build.VERSION.SECURITY_PATCH).append("\n");
        text.append("Build.ID: ").append(Build.ID).append("\n");
        text.append("Display: ").append(Build.DISPLAY).append("\n");
        text.append("Fingerprint:\n").append(Build.FINGERPRINT).append("\n\n");

        text.append("UUID.randomUUID(): ").append(UUID.randomUUID()).append("\n");
        text.append("Build.SERIAL: ").append(Build.SERIAL).append("\n");
        text.append("Build.getSerial(): ").append(safe(Build::getSerial)).append("\n");

        TelephonyManager telephony = (TelephonyManager) getSystemService(TELEPHONY_SERVICE);
        text.append("Telephony.getImei(): ").append(safe(telephony::getImei)).append("\n");
        text.append("Telephony.getMeid(): ").append(safe(telephony::getMeid)).append("\n");
        text.append("Telephony.getDeviceId(): ").append(safe(telephony::getDeviceId)).append("\n\n");

        text.append("SystemProperties(ro.product.model): ").append(systemProperty("ro.product.model")).append("\n");
        text.append("SystemProperties(ro.product.brand): ").append(systemProperty("ro.product.brand")).append("\n");
        text.append("SystemProperties(ro.product.device): ").append(systemProperty("ro.product.device")).append("\n");
        text.append("SystemProperties(ro.product.board): ").append(systemProperty("ro.product.board")).append("\n");
        text.append("SystemProperties(ro.build.version.release): ").append(systemProperty("ro.build.version.release")).append("\n");
        text.append("SystemProperties(ro.build.version.sdk): ").append(systemProperty("ro.build.version.sdk")).append("\n");
        text.append("SystemProperties(ro.build.fingerprint): ").append(systemProperty("ro.build.fingerprint")).append("\n\n");

        text.append("OAID: waiting...\nVAID: waiting...\nAAID: waiting...\nUDID: waiting...");
        output.setText(text.toString());

        try {
            MdidSdkHelper.InitSdk(getApplicationContext(), true, new IIdentifierListener() {
                @Override
                public void OnSupport(boolean isSupport, IIdentifier idSupplier) {
                    if (idSupplier == null) {
                        runOnUiThread(() -> output.append("\n\nOAID SDK returned null"));
                        return;
                    }
                    String values = "\n\nOAID: " + idSupplier.getOAID()
                            + "\nVAID: " + idSupplier.getVAID()
                            + "\nAAID: " + idSupplier.getAAID()
                            + "\nUDID: " + idSupplier.getUDID()
                            + "\nOAID supported: " + idSupplier.isSupported();
                    runOnUiThread(() -> output.setText(
                            output.getText().toString().replace(
                                    "OAID: waiting...\nVAID: waiting...\nAAID: waiting...\nUDID: waiting...",
                                    values.substring(2))));
                }
            });
        } catch (Throwable error) {
            output.append("\nOAID SDK error: " + describe(error));
        }
    }

    private String systemProperty(String key) {
        return safe(() -> {
            Class<?> type = Class.forName("android.os.SystemProperties");
            Method get = type.getDeclaredMethod("get", String.class);
            get.setAccessible(true);
            return String.valueOf(get.invoke(null, key));
        });
    }

    private interface ValueSupplier {
        String get() throws Throwable;
    }

    private String safe(ValueSupplier supplier) {
        try {
            String value = supplier.get();
            return value == null ? "null" : value;
        } catch (Throwable error) {
            return "ERROR: " + describe(error);
        }
    }

    private String describe(Throwable error) {
        return error.getClass().getSimpleName() + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}