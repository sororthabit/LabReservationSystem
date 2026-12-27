package com.labsystem.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class LabServer {

    private static final int PORT = 5000;

    public static void main(String[] args) throws Exception {

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            System.out.println("Server started on port " + PORT);

            while (true) {

                Socket clientSocket = serverSocket.accept();

                System.out.println("New client connected");

                Thread clientThread =
                        new Thread(new ClientHandler(clientSocket));

                clientThread.start();
            }

        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}