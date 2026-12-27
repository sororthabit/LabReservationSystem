package com.labsystem.server;

import com.labsystem.db.BookingDAO;
import com.labsystem.db.DatabaseConnection;
import com.labsystem.exceptions.DoubleBookingException;
import com.labsystem.exceptions.ResourceUnavailableException;
import com.labsystem.protocol.Message;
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

            System.out.println("Received request: " + request.getType());

            Message response;

            if ("BOOK_REQUEST".equals(request.getType())) {
                try {
                    String resourceId = request.getData().get("resourceId");
                    int userId = Integer.parseInt(request.getData().get("userId"));
                    LocalDateTime start = LocalDateTime.parse(request.getData().get("startTime"));
                    LocalDateTime end = LocalDateTime.parse(request.getData().get("endTime"));

                    try (Connection connection = DatabaseConnection.getConnection()) {
                        BookingDAO bookingDAO = new BookingDAO(connection);
                        BookingService bookingService = new BookingService(bookingDAO);
                        int bookingId =
                                bookingService.bookResource(resourceId, userId, start, end);

                        response = new Message(
                                "BOOK_SUCCESS",
                                Map.of("bookingId", String.valueOf(bookingId))
                        );
                    }

                } catch (DoubleBookingException | ResourceUnavailableException ex) {
                    response = new Message("BOOK_FAILED", Map.of("reason", ex.getMessage()));
                } catch (Exception ex) {
                    response = new Message("BOOK_FAILED", Map.of("reason", "Server error: " + ex.getMessage()));
                }
            } else {
                response = new Message("ACK", Map.of("status", "received"));
            }

            out.writeObject(response);
            out.flush();

        } catch (IOException | ClassNotFoundException e) {

            System.out.println("Client communication error: " + e.getMessage());

        } finally {

            try {
                socket.close();
            } catch (IOException e) {
                System.out.println("Could not close socket");
            }
        }
    }
}