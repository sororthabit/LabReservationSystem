package com.labsystem.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class BookingDAO {

    private final Connection connection;

    public BookingDAO(Connection connection) {
        this.connection = connection;
    }

    // الدالة القديمة: نحتفظ بها كما كانت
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

    // 1. فحص وجود حجز يتداخل مع الفترة الجديدة
    public boolean hasOverlappingBooking(
            String resourceId,
            LocalDateTime startTime,
            LocalDateTime endTime) throws SQLException {

        String sql =
                "SELECT COUNT(*) " +
                "FROM time_slot_bookings " +
                "WHERE resource_id = ? " +
                "AND status IN ('PENDING', 'CONFIRMED') " +
                "AND start_time < ? " +
                "AND end_time > ?";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setString(1, resourceId);
            ps.setTimestamp(2, Timestamp.valueOf(endTime));
            ps.setTimestamp(3, Timestamp.valueOf(startTime));

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // 2. إنشاء حجز داخل Transaction
    public int createBookingTransactional(
            String resourceId,
            int userId,
            LocalDateTime startTime,
            LocalDateTime endTime) throws SQLException {

        if (resourceId == null || resourceId.trim().isEmpty()) {
            throw new SQLException("Resource ID is required.");
        }

        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new SQLException("Invalid booking time.");
        }

        boolean oldAutoCommit = connection.getAutoCommit();

        try {
            connection.setAutoCommit(false);

            String lockSql =
                    "SELECT status FROM lab_resources " +
                    "WHERE resource_id = ? FOR UPDATE";

            try (PreparedStatement lockStatement =
                         connection.prepareStatement(lockSql)) {

                lockStatement.setString(1, resourceId);

                try (ResultSet rs = lockStatement.executeQuery()) {

                    if (!rs.next()) {
                        throw new SQLException("Resource does not exist.");
                    }

                    String resourceStatus = rs.getString("status");

                    if (!"AVAILABLE".equals(resourceStatus)) {
                        throw new SQLException(
                                "Resource is not available. Status: "
                                        + resourceStatus
                        );
                    }
                }
            }

            if (hasOverlappingBooking(resourceId, startTime, endTime)) {
                throw new SQLException(
                        "Booking rejected: this resource is already booked "
                                + "during the selected time."
                );
            }

            String insertSql =
                    "INSERT INTO time_slot_bookings " +
                    "(resource_id, user_id, start_time, end_time, status) " +
                    "VALUES (?, ?, ?, ?, ?)";

            int bookingId;

            try (PreparedStatement ps = connection.prepareStatement(
                    insertSql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, resourceId);
                ps.setInt(2, userId);
                ps.setTimestamp(3, Timestamp.valueOf(startTime));
                ps.setTimestamp(4, Timestamp.valueOf(endTime));
                ps.setString(5, "CONFIRMED");

                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {

                    if (!keys.next()) {
                        throw new SQLException(
                                "Could not retrieve booking ID."
                        );
                    }

                    bookingId = keys.getInt(1);
                }
            }

            connection.commit();
            return bookingId;

        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(oldAutoCommit);
        }
    }
}