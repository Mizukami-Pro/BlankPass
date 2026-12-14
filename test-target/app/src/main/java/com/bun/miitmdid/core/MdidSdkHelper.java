package com.bun.miitmdid.core;

import android.content.Context;
import com.bun.miitmdid.interfaces.IIdentifier;
import com.bun.miitmdid.interfaces.IIdentifierListener;

/** Fake MSA SDK used to verify the module's OAID interception path. */
public final class MdidSdkHelper {
    public static int InitSdk(Context context, boolean isCode, IIdentifierListener listener) {
        listener.OnSupport(true, new FakeIdentifier());
        return 0;
    }

    private static final class FakeIdentifier implements IIdentifier {
        @Override public String getOAID() { return "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"; }
        @Override public String getVAID() { return "REAL_VAID_FROM_FAKE_SDK_1234567890ABCDEFGHI"; }
        @Override public String getAAID() { return "11111111111111111111111111111111"; }
        @Override public String getUDID() { return "123456789012345"; }
        @Override public boolean isSupported() { return true; }
    }
}