package com.labsystem.server;

import com.labsystem.db.BookingDAO;
import com.labsystem.db.DatabaseConnection;
import com.labsystem.db.ResourceDAO;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.Connection;

public class LabServer {

    private static final int PORT = 5000;

    public static void main(String[] args) throws Exception {

    Connection dbConnection = DatabaseConnection.getConnection();
    ResourceDAO resourceDAO = new ResourceDAO(dbConnection);
    BookingDAO bookingDAO = new BookingDAO(dbConnection);
    BookingService bookingService = new BookingService(bookingDAO);
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("Server started on port " + PORT);

            while (true) {

                Socket clientSocket = serverSocket.accept();

                System.out.println("New client connected");

              Thread clientThread =
                    new Thread(new ClientHandler(clientSocket, bookingService));

                clientThread.start();
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}