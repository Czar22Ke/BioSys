package com.attendance.hardware;

import java.util.Random;

public class BiometricScanner {

    public boolean initialize() {
        System.out.println("[HARDWARE] Fingerprint Sensor Initialized (SIMULATION MODE)");
        return true; 
    }

    public byte[] scanFingerprint() {
        System.out.println("[HARDWARE] Scanning finger...");
        byte[] dummyTemplate = new byte[512];
        new Random().nextBytes(dummyTemplate);
        return dummyTemplate;
    }

    public void close() {
        System.out.println("[HARDWARE] Sensor Disconnected.");
    }
}