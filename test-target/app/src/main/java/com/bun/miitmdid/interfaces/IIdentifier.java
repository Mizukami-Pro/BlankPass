package com.bun.miitmdid.interfaces;

public interface IIdentifier {
    String getOAID();
    String getVAID();
    String getAAID();
    String getUDID();
    boolean isSupported();
}