package com.labsystem.server;

import com.labsystem.db.BookingDAO;
import com.labsystem.exceptions.DoubleBookingException;
import com.labsystem.exceptions.ResourceUnavailableException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

public class BookingService {
    private static final ConcurrentHashMap<String, Object> resourceLocks =
            new ConcurrentHashMap<>();

    private final BookingDAO bookingDAO;

    public BookingService(BookingDAO bookingDAO) {
        this.bookingDAO = bookingDAO;
    }

    public int bookResource(String resourceId, int userId, LocalDateTime start, LocalDateTime end)
            throws DoubleBookingException, ResourceUnavailableException, SQLException {

        Object lock = resourceLocks.computeIfAbsent(resourceId, id -> new Object());
        synchronized (lock) {
            try {
                return bookingDAO.createBookingTransactional(resourceId, userId, start, end);
            } catch (SQLException e) {
                String msg = e.getMessage() == null ? "" : e.getMessage();
                if (msg.contains("not available")) {
                    throw new ResourceUnavailableException(msg);
                }
                if (msg.contains("already booked")) {
                    throw new DoubleBookingException(msg);
                }
                throw e; // أي خطأ ثاني (اتصال بقاعدة البيانات مثلاً) يطلع زي ما هو
            }
        }
    }
}