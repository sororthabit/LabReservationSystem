package com.labsystem.server;

import com.labsystem.db.BookingDAO;
import com.labsystem.db.DatabaseConnection;
import com.labsystem.exceptions.DoubleBookingException;
import com.labsystem.exceptions.InvalidSessionException;
import com.labsystem.exceptions.ResourceUnavailableException;
import com.labsystem.protocol.Message;
import com.labsystem.util.AppLogger;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.Map;

public class ClientHandler implements Runnable {

    private final Socket socket;

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {

        try {

            ObjectOutputStream out =
                    new ObjectOutputStream(socket.getOutputStream());

            out.flush();

            ObjectInputStream in =
                    new ObjectInputStream(socket.getInputStream());

            Message request = (Message) in.readObject();

            Message response;

            try {

                // Validate request
                if (request == null) {
                    throw new InvalidSessionException("Request is null");
                }

                if (request.getData() == null) {
                    throw new InvalidSessionException("Request data is missing");
                }

                // Validate session ID
                String sessionId = request.getData().get("sessionId");

                if (sessionId == null || sessionId.isBlank()) {
                    throw new InvalidSessionException(
                            "sessionId is missing or empty"
                    );
                }

                AppLogger.info("Received request: " + request.getType());

                // Handle booking request
                if ("BOOK_REQUEST".equals(request.getType())) {

                    try {

                        String resourceId =
                                request.getData().get("resourceId");

                        int userId = Integer.parseInt(
                                request.getData().get("userId")
                        );

                        LocalDateTime start = LocalDateTime.parse(
                                request.getData().get("startTime")
                        );

                        LocalDateTime end = LocalDateTime.parse(
                                request.getData().get("endTime")
                        );

                        try (Connection connection =
                                     DatabaseConnection.getConnection()) {

                            BookingDAO bookingDAO =
                                    new BookingDAO(connection);

                            BookingService bookingService =
                                    new BookingService(bookingDAO);

                            int bookingId = bookingService.bookResource(
                                    resourceId,
                                    userId,
                                    start,
                                    end
                            );

                            response = new Message(
                                    "BOOK_SUCCESS",
                                    Map.of(
                                            "bookingId",
                                            String.valueOf(bookingId)
                                    )
                            );

                            AppLogger.info(
                                    "Booking successful. Booking ID: " + bookingId
                            );
                        }

                    } catch (DoubleBookingException |
                             ResourceUnavailableException ex) {

                        AppLogger.warning(
                                "Booking rejected: " + ex.getMessage()
                        );
                        response = new Message(
                                "BOOK_FAILED",
                                Map.of("reason", ex.getMessage())
                        );

                    } catch (Exception ex) {

                        AppLogger.error("Booking processing error", ex);

                        response = new Message(
                                "BOOK_FAILED",
                                Map.of("reason", "Server error: " + ex.getMessage())
                        );
                    }

                } else {

                    response = new Message(
                            "ACK",
                            Map.of("status", "received")
                    );
                }

            } catch (InvalidSessionException ex) {

                AppLogger.warning(
                        "Invalid session request: " + ex.getMessage()
                );

                response = new Message(
                        "BOOK_FAILED",
                        Map.of(
                                "reason",
                                "Invalid session: " + ex.getMessage()
                        )
                );
            }

            // Send response to client
            out.writeObject(response);
            out.flush();

        } catch (IOException | ClassNotFoundException e) {

            AppLogger.error("Client communication error", e);

        } finally {

            try {
                socket.close();
            } catch (IOException e) {
                AppLogger.error("Could not close client socket", e);
            }
        }
    }
}