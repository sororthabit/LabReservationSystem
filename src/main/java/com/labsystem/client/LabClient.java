package com.labsystem.client;

import com.labsystem.protocol.Message;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.Map;

public class LabClient {

    // Reusable method for sending requests to the server
    public static Message sendRequest(Message request) throws Exception {

        try (Socket socket = new Socket("localhost", 5000);
             ObjectOutputStream out =
                     new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream in =
                     new ObjectInputStream(socket.getInputStream())) {

            out.writeObject(request);
            out.flush();

            return (Message) in.readObject();
        }
    }

    public static void main(String[] args) throws Exception {

        Message request = new Message(
                "BOOK_REQUEST",
                Map.of(
                        "sessionId", "demo-session",
                        "resourceId", "WS-001",
                        "userId", "1",
                        "startTime", "2026-12-30T10:00:00",
                        "endTime", "2026-12-30T11:00:00"
                )
        );

        Message response = sendRequest(request);

        System.out.println(
                "Server replied: " +
                response.getType() +
                " - " +
                response.getData()
        );
    }
}