package com.labsystem.server;

import com.labsystem.util.AppLogger;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class LabServer {

    private static final int PORT = 5000;

    public static void main(String[] args) {

        AppLogger.info("Starting Lab Reservation Server...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            AppLogger.info("Server started successfully on port " + PORT);

            while (true) {

                Socket clientSocket = serverSocket.accept();

                AppLogger.info(
                        "New client connected: " +
                        clientSocket.getInetAddress()
                );

                Thread clientThread =
                        new Thread(new ClientHandler(clientSocket));

                clientThread.start();
            }

        } catch (IOException e) {

            AppLogger.error("Server error", e);

        } finally {

            AppLogger.info("Server has been stopped.");
        }
    }
}