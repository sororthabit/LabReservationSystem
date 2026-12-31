package com.labsystem.server;

import com.labsystem.protocol.Message;

import java.io.*;
import java.net.Socket;
import java.util.Map;

public class TestMultiClient {

    private static void connectClient(int clientNumber) {

        try (Socket socket = new Socket("localhost", 5000)) {

            ObjectOutputStream out =
                new ObjectOutputStream(socket.getOutputStream());

            out.flush();

            ObjectInputStream in =
                new ObjectInputStream(socket.getInputStream());

            Message request = new Message(
                "TEST",
                Map.of(
                    "sessionId", "demo-session",
                    "clientId", String.valueOf(clientNumber)
                )
            );

            out.writeObject(request);
            out.flush();

            Message response = (Message) in.readObject();

            System.out.println(
                "Client " + clientNumber +
                " received: " + response.getType()
            );

            if (response.getData() != null
                    && response.getData().containsKey("reason")) {
                System.out.println(
                    "Client " + clientNumber +
                    " reason: " + response.getData().get("reason")
                );
            }

        } catch (Exception e) {

            System.out.println(
                "Client " + clientNumber +
                " failed: " + e.getMessage()
            );
        }
    }

    public static void main(String[] args) {

        for (int i = 1; i <= 3; i++) {

            final int clientNumber = i;

            new Thread(() -> connectClient(clientNumber)).start();
        }
    }
}
