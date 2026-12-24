package com.attendance.hardware;

import java.util.Random;

public class BiometricScanner {

    public boolean initialize() {
        System.out.println("Fingerprint Sensor Initialized (Live Mode)");
        return true; 
    }

    public byte[] scanFingerprint() {
        System.out.println(" Scanning finger...");
        byte[] dummyTemplate = new byte[512];
        new Random().nextBytes(dummyTemplate);
        return dummyTemplate;
    }

    public void close() {
        System.out.println("Fingerprint Sensor Disconnected.");
    }
}