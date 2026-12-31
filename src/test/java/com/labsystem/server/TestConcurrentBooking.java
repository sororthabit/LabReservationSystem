package com.labsystem.server;

import com.labsystem.protocol.Message;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class TestConcurrentBooking {

    //Settings
    private static final int CLIENT_COUNT = 5;
    private static final String RESOURCE_ID = "WS-001";
    private static final String DEFAULT_DAY = "2027-03-01";
    private static final String SESSION_ID = "demo-session";
    private static String startTime;
    private static String endTime;
    

    private static final CountDownLatch ready =
            new CountDownLatch(CLIENT_COUNT);

    private static final CountDownLatch start =
            new CountDownLatch(1);

    private static final CountDownLatch done =
            new CountDownLatch(CLIENT_COUNT);

    private static final AtomicInteger successCount = new AtomicInteger();
    private static final AtomicInteger failedCount = new AtomicInteger();
    private static final AtomicInteger otherCount = new AtomicInteger();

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

            // انتظار حتى يبدأ كل العملاء معاً
            start.await();

            Message request = new Message(
                    "BOOK_REQUEST",
                    Map.of(
                            "sessionId", SESSION_ID,
                            "resourceId", RESOURCE_ID,
                            "userId", "1",
                            "startTime", startTime,
                            "endTime", endTime
                    )
            );

            out.writeObject(request);
            out.flush();

            Message response = (Message) in.readObject();

            System.out.println(
                    "Client " + clientNumber +
                    " received: " + response.getType()
            );

            if ("BOOK_SUCCESS".equals(response.getType())) {
                successCount.incrementAndGet();
            } else if ("BOOK_FAILED".equals(response.getType())) {
                failedCount.incrementAndGet();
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

      
        String day = args.length > 0 ? args[0] : DEFAULT_DAY;
        java.time.LocalDate.parse(day);
        startTime = day + "T10:00:00";
        endTime = day + "T11:00:00";

        System.out.println("Slot: " + RESOURCE_ID + " " + startTime + " -> " + endTime);

        for (int i = 1; i <= CLIENT_COUNT; i++) {
            final int clientNumber = i;
            new Thread(() -> sendBookingRequest(clientNumber)).start();
        }

        ready.await();

        System.out.println("All " + CLIENT_COUNT + " clients are ready.");

        start.countDown();

        done.await();

        System.out.println("Concurrent booking test finished.");
    }
}
