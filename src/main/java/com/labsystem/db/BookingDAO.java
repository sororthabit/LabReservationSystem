package com.labsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class BookingDAO {

    private final Connection connection;

    public BookingDAO(Connection connection) {
        this.connection = connection;
    }

    public void createBooking(
            String resourceId,
            int userId,
            LocalDateTime startTime,
            LocalDateTime endTime) throws SQLException {

        String sql =
                "INSERT INTO time_slot_bookings " +
                "(resource_id, user_id, start_time, end_time, status) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, resourceId);
            ps.setInt(2, userId);
            ps.setTimestamp(3, Timestamp.valueOf(startTime));
            ps.setTimestamp(4, Timestamp.valueOf(endTime));
            ps.setString(5, "PENDING");

            ps.executeUpdate();
        }
    }
}