package com.labsystem.client;

import com.labsystem.protocol.Message;

import java.io.*;
import java.net.Socket;
import java.util.Map;

public class LabClient {

    public static void main(String[] args) {

        try (Socket socket = new Socket("localhost", 5000)) {

            ObjectOutputStream out =
                new ObjectOutputStream(socket.getOutputStream());

            out.flush();

            ObjectInputStream in =
                new ObjectInputStream(socket.getInputStream());

            Message request = new Message(
                "BOOK_REQUEST",
                Map.of("resourceId", "WS-001")
            );

            out.writeObject(request);
            out.flush();

            Message response = (Message) in.readObject();

            System.out.println("Server replied: " + response.getType());

        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}
