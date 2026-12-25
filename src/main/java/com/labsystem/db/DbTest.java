package com.labsystem.db;

import java.sql.Connection;
import java.time.LocalDateTime;

public class DbTest {
    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            ResourceDAO resourceDAO = new ResourceDAO(conn);
            BookingDAO bookingDAO = new BookingDAO(conn);

            String status = resourceDAO.getResourceStatus("WS-001");
            System.out.println("WS-001 status: " + status);

            LocalDateTime start = LocalDateTime.of(2026, 12, 26, 10, 0);
            LocalDateTime end = LocalDateTime.of(2026, 12, 26, 11, 0);

            bookingDAO.createBooking("WS-001", 1, start, end);
            System.out.println("Booking created successfully (PENDING).");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}