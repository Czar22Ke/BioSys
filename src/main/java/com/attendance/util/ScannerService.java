package com.attendance.util; // Adjust package name as needed

import com.attendance.hardware.BiometricScanner; // Import your scanner class

public class ScannerService {
    // The single, static instance of your scanner
    private static BiometricScanner instance;

    // Private constructor prevents anyone from doing 'new ScannerService()'
    private ScannerService() {}

    // Global access point
    public static BiometricScanner getInstance() {
        if (instance == null) {
            System.out.println("Initializing Biometric Scanner Hardware...");
            instance = new BiometricScanner(); 
        }
        return instance;
    }
}
