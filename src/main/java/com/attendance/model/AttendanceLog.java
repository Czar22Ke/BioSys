package com.attendance.model;

import java.time.LocalDateTime;

public record AttendanceLog(
    int id,
    String matricNo,
    LocalDateTime timestamp,
    String status // e.g., "PRESENT", "LATE", "UNKNOWN"
) {}