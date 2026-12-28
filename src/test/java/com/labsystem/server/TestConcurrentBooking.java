package com.labsystem.server;

import com.labsystem.protocol.Message;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

public class TestConcurrentBooking {

   private static final CountDownLatch ready = new CountDownLatch(5);

   private static final CountDownLatch start = new CountDownLatch(1);

   private static final CountDownLatch done = new CountDownLatch(5);

    private static void sendBookingRequest(int clientNumber) {

        boolean signaled = false;

        try (Socket socket = new Socket("localhost", 5000)) {

            ObjectOutputStream out =
                    new ObjectOutputStream(socket.getOutputStream());

            out.flush();

            ObjectInputStream in =
                    new ObjectInputStream(socket.getInputStream());

            ready.countDown();
            signaled = true;

           
            start.await();

            Message request = new Message(
                    "BOOK_REQUEST",
                    Map.of(
                            "resourceId", "WS-001",
                            "userId", "1",
                            "startTime", "2027-01-05T10:00:00",
                            "endTime", "2027-01-06T11:00:00"
                    )
            );

            out.writeObject(request);
            out.flush();

            Message response = (Message) in.readObject();

            System.out.println(
                    "Client " + clientNumber +
                    " received: " + response.getType()
            );

            if (response.getData().containsKey("reason")) {
                System.out.println(
                        "Reason: " +
                        response.getData().get("reason")
                );
            }

        } catch (Exception e) {

            System.out.println(
                    "Client " + clientNumber +
                    " error: " + e.getMessage()
            );

        } finally {

            if (!signaled) {
                ready.countDown();
            }

            done.countDown();
        }
    }

    public static void main(String[] args) throws InterruptedException {

       for (int i = 1; i <= 5; i++) {
    final int clientNumber = i;
    new Thread(() -> sendBookingRequest(clientNumber)).start();
        }

        ready.await();

        System.out.println("clients are ready.");

        start.countDown();

        done.await();

        System.out.println("Concurrent booking test finished.");
    }
}
