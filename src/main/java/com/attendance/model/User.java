package com.attendance.model;

/**
 * Robust User Model.
 * Includes 'int id' to match the Database Primary Key.
 */
public record User(int id, String name, String matricNo, byte[] fingerprintTemplate) {
}