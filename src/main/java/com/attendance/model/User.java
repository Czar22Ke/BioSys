package com.attendance.model;

/**
 * Robust User Record.
 * Updated to match the offline SQLite Database Schema.
 */
public record User(String matricNo, String name, String gender, byte[] fingerprintTemplate, String imagePath) {}