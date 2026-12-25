package com.labsystem.server;

import com.labsystem.protocol.Message;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.IOException;
import java.net.Socket;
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

            Message response =
                new Message("ACK", Map.of("status", "received"));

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
<<<<<<< Updated upstream
    }
}

=======
>>>>>>> Stashed changes
