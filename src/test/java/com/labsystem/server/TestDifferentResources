package com.labsystem.server;

import com.labsystem.protocol.Message;
import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class TestDifferentResources {

    //booking info 
    private static final String[] RESOURCE_IDS = {"WS-001", "HK-001"};
    private static final String START_TIME = "2027-01-13T10:00:00";
    private static final String END_TIME = "2027-01-13T11:00:00";
    

    private static final int CLIENT_COUNT = RESOURCE_IDS.length;

    private static final CountDownLatch ready =
            new CountDownLatch(CLIENT_COUNT);

    private static final CountDownLatch start =
            new CountDownLatch(1);

    private static final CountDownLatch done =
            new CountDownLatch(CLIENT_COUNT);

    private static final AtomicInteger successCount = new AtomicInteger();
    private static final AtomicInteger otherCount = new AtomicInteger();

    private static void sendBookingRequest(int clientNumber, String resourceId) {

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
                            "resourceId", resourceId,
                            "userId", "1",
                            "startTime", START_TIME,
                            "endTime", END_TIME
                    )
            );

            out.writeObject(request);
            out.flush();

            Message response = (Message) in.readObject();

            System.out.println(
                    "Client " + clientNumber + " (" + resourceId + ")" +
                    " received: " + response.getType()
            );

            if ("BOOK_SUCCESS".equals(response.getType())) {
                successCount.incrementAndGet();
            } else {
                otherCount.incrementAndGet();
            }

            if (response.getData().containsKey("reason")) {
                System.out.println(
                        "Reason: " +
                        response.getData().get("reason")
                );
            }

        } catch (Exception e) {

            otherCount.incrementAndGet();

            System.out.println(
                    "Client " + clientNumber + " (" + resourceId + ")" +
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

        for (int i = 0; i < CLIENT_COUNT; i++) {
            final int clientNumber = i + 1;
            final String resourceId = RESOURCE_IDS[i];
            new Thread(() -> sendBookingRequest(clientNumber, resourceId)).start();
        }

        ready.await();

        System.out.println("All " + CLIENT_COUNT + " clients are ready.");

        start.countDown();

        done.await();

        System.out.println("Different resources test finished.");
    }
}
