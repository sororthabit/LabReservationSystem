package com.labsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.Map;

public class DbTest {

    public static void main(String[] args) {

        int bookingId = -1;

        LocalDateTime start = LocalDateTime.of(2035, 5, 10, 10, 0);
        LocalDateTime end = LocalDateTime.of(2035, 5, 10, 11, 0);

        try (Connection conn = DatabaseConnection.getConnection()) {

            ResourceDAO resourceDAO = new ResourceDAO(conn);
            BookingDAO bookingDAO = new BookingDAO(conn);

            String status = resourceDAO.getResourceStatus("WS-001");
            System.out.println("Resource status: " + status);

            if (status == null) {
                throw new RuntimeException("WS-001 does not exist.");
            }

            System.out.println("\nAll resources:");
            for (Map<String, String> resource : resourceDAO.getAllResources()) {
                System.out.println(resource);
            }

            bookingId = bookingDAO.createBookingTransactional("WS-001", 1, start, end);
            System.out.println("\nPASS: Booking created. ID = " + bookingId);

            boolean overlap = bookingDAO.hasOverlappingBooking("WS-001", start, end);
            if (overlap) {
                System.out.println("PASS: Overlapping booking detected.");
            } else {
                throw new RuntimeException("FAIL: Overlapping booking was not detected.");
            }

            LocalDateTime nextStart = LocalDateTime.of(2035, 5, 10, 11, 0);
            LocalDateTime nextEnd = LocalDateTime.of(2035, 5, 10, 12, 0);

            boolean nextOverlap = bookingDAO.hasOverlappingBooking("WS-001", nextStart, nextEnd);
            if (!nextOverlap) {
                System.out.println("PASS: Consecutive booking is allowed.");
            } else {
                throw new RuntimeException("FAIL: Consecutive booking was rejected.");
            }

            try {
                bookingDAO.createBookingTransactional("WS-001", 1, start, end);
                throw new RuntimeException("FAIL: Duplicate booking was accepted.");
            } catch (java.sql.SQLException expected) {
                System.out.println("PASS: Duplicate booking was rejected.");
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (bookingId != -1) {
                try (Connection cleanupConnection = DatabaseConnection.getConnection()) {
                    String deleteSql = "DELETE FROM time_slot_bookings WHERE booking_id = ?";
                    try (PreparedStatement ps = cleanupConnection.prepareStatement(deleteSql)) {
                        ps.setInt(1, bookingId);
                        ps.executeUpdate();
                        System.out.println("\nTest booking deleted.");
                    }
                } catch (Exception e) {
                    System.out.println("Could not delete test booking.");
                    e.printStackTrace();
                }
            }
        }
    }
}