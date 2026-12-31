package com.labsystem.server;

import com.labsystem.protocol.Message;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Load test: 20 clients send BOOK_REQUEST at (almost) the same moment.
 *
 * Group A (clients 1-10)  : all try to book WS-001 in the SAME slot.
 *                           Expected: exactly 1 BOOK_SUCCESS, 9 rejected.
 * Group B (clients 11-20) : book WS-001 and HK-001 in DIFFERENT, non-overlapping slots.
 *                           Expected: 10 BOOK_SUCCESS, 0 rejected.
 *
 * Usage:  java -cp out com.labsystem.server.TestLoadDeadlock [dayGroupA] [dayGroupB]
 * Example: java -cp out com.labsystem.server.TestLoadDeadlock 2027-02-01 2027-02-02
 * Both days must be EMPTY in the database (check with SELECT first).
 */
public class TestLoadDeadlock {

    // ===== Settings =====
    private static final String HOST = "localhost";
    private static final int PORT = 5000;
    private static final String SESSION_ID = "demo-session";

    private static final int SAME_RESOURCE_CLIENTS = 10;
    private static final int DIFFERENT_RESOURCE_CLIENTS = 10;
    private static final int TOTAL_CLIENTS =
            SAME_RESOURCE_CLIENTS + DIFFERENT_RESOURCE_CLIENTS;

    private static final String DEFAULT_DAY_GROUP_A = "2027-02-01";
    private static final String DEFAULT_DAY_GROUP_B = "2027-02-02";

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 8000;
    private static final int OVERALL_TIMEOUT_SECONDS = 10;
    // ====================

    private static final CountDownLatch ready = new CountDownLatch(TOTAL_CLIENTS);
    private static final CountDownLatch start = new CountDownLatch(1);
    private static final CountDownLatch done = new CountDownLatch(TOTAL_CLIENTS);

    private static final AtomicInteger sent = new AtomicInteger();
    private static final AtomicInteger completed = new AtomicInteger();
    private static final AtomicInteger success = new AtomicInteger();
    private static final AtomicInteger rejected = new AtomicInteger();
    private static final AtomicInteger serverErrors = new AtomicInteger();
    private static final AtomicInteger otherResponses = new AtomicInteger();
    private static final AtomicInteger connectionErrors = new AtomicInteger();
    private static final AtomicInteger timeouts = new AtomicInteger();
    private static final AtomicInteger otherErrors = new AtomicInteger();

    private static final ConcurrentLinkedQueue<Result> results =
            new ConcurrentLinkedQueue<>();

    private static class Req {
        final int clientNumber;
        final String group;
        final String resourceId;
        final String startTime;
        final String endTime;

        Req(int clientNumber, String group, String resourceId,
            String startTime, String endTime) {
            this.clientNumber = clientNumber;
            this.group = group;
            this.resourceId = resourceId;
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }

    private static class Result {
        final Req req;
        final String outcome;   // SUCCESS, REJECTED, OTHER_RESPONSE, CONNECTION_ERROR, TIMEOUT, ERROR
        final String detail;
        final long millis;

        Result(Req req, String outcome, String detail, long millis) {
            this.req = req;
            this.outcome = outcome;
            this.detail = detail;
            this.millis = millis;
        }
    }

    private static void runClient(Req r) {

        boolean readySignaled = false;
        long begin = System.nanoTime();

        try (Socket socket = new Socket()) {

            socket.connect(new InetSocketAddress(HOST, PORT), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);

            ObjectOutputStream out =
                    new ObjectOutputStream(socket.getOutputStream());
            out.flush();

            ObjectInputStream in =
                    new ObjectInputStream(socket.getInputStream());

            ready.countDown();
            readySignaled = true;

            // انتظار حتى يبدأ كل العملاء معاً
            start.await();

            Message request = new Message(
                    "BOOK_REQUEST",
                    Map.of(
                            "sessionId", SESSION_ID,
                            "resourceId", r.resourceId,
                            "userId", "1",
                            "startTime", r.startTime,
                            "endTime", r.endTime
                    )
            );

            out.writeObject(request);
            out.flush();
            sent.incrementAndGet();

            Message response = (Message) in.readObject();
            completed.incrementAndGet();

            String reason = response.getData() == null
                    ? "" : response.getData().getOrDefault("reason", "");

            if ("BOOK_SUCCESS".equals(response.getType())) {
                success.incrementAndGet();
                results.add(new Result(r, "SUCCESS",
                        "bookingId=" + response.getData().get("bookingId"),
                        ms(begin)));
            } else if ("BOOK_FAILED".equals(response.getType())
                    && reason.startsWith("Server error")) {
                // The server could not process the request (for example no database
                // driver or no database connection). This is NOT a booking rejection.
                serverErrors.incrementAndGet();
                results.add(new Result(r, "SERVER_ERROR", reason, ms(begin)));
            } else if ("BOOK_FAILED".equals(response.getType())) {
                rejected.incrementAndGet();
                results.add(new Result(r, "REJECTED", reason, ms(begin)));
            } else {
                otherResponses.incrementAndGet();
                results.add(new Result(r, "OTHER_RESPONSE",
                        response.getType() + " " + reason, ms(begin)));
            }

        } catch (SocketTimeoutException e) {

            timeouts.incrementAndGet();
            results.add(new Result(r, "TIMEOUT", e.getMessage(), ms(begin)));

        } catch (IOException e) {

            connectionErrors.incrementAndGet();
            results.add(new Result(r, "CONNECTION_ERROR",
                    e.getClass().getSimpleName() + ": " + e.getMessage(),
                    ms(begin)));

        } catch (Exception e) {

            otherErrors.incrementAndGet();
            results.add(new Result(r, "ERROR",
                    e.getClass().getSimpleName() + ": " + e.getMessage(),
                    ms(begin)));

        } finally {

            if (!readySignaled) {
                ready.countDown();
            }

            done.countDown();
        }
    }

    private static long ms(long beginNanos) {
        return (System.nanoTime() - beginNanos) / 1_000_000;
    }

    private static String slot(String day, int hour) {
        return String.format("%sT%02d:00:00", day, hour);
    }

    private static List<Req> buildRequests(String dayA, String dayB) {

        List<Req> list = new ArrayList<>();

        // Group A: same resource, same slot
        for (int i = 1; i <= SAME_RESOURCE_CLIENTS; i++) {
            list.add(new Req(i, "A-same-resource", "WS-001",
                    slot(dayA, 10), slot(dayA, 11)));
        }

        // Group B: WS-001 and HK-001, each client has its own slot
        for (int j = 0; j < DIFFERENT_RESOURCE_CLIENTS; j++) {
            String resource = (j % 2 == 0) ? "WS-001" : "HK-001";
            int hour = 8 + (j / 2);
            list.add(new Req(SAME_RESOURCE_CLIENTS + j + 1,
                    "B-different-resources", resource,
                    slot(dayB, hour), slot(dayB, hour + 1)));
        }

        return list;
    }

    public static void main(String[] args) throws InterruptedException {

        String dayA = args.length > 0 ? args[0] : DEFAULT_DAY_GROUP_A;
        String dayB = args.length > 1 ? args[1] : DEFAULT_DAY_GROUP_B;

        // Stop early if a date is mistyped
        LocalDate.parse(dayA);
        LocalDate.parse(dayB);

        if (dayA.equals(dayB)) {
            System.out.println("Group A and Group B must use different days.");
            return;
        }

        List<Req> requests = buildRequests(dayA, dayB);

        System.out.println("Load test: " + TOTAL_CLIENTS + " clients");
        System.out.println("Group A day: " + dayA + " | Group B day: " + dayB);

        List<Thread> threads = new ArrayList<>();

        for (Req r : requests) {
            Thread t = new Thread(() -> runClient(r), "client-" + r.clientNumber);
            t.setDaemon(true);
            threads.add(t);
            t.start();
        }

        if (!ready.await(OVERALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            System.out.println("WARNING: not all clients finished connecting in time. "
                    + "Remaining: " + ready.getCount());
        }

        System.out.println("All clients are ready. Releasing them now.");

        long begin = System.nanoTime();
        start.countDown();

        boolean finished = done.await(OVERALL_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        long totalMs = ms(begin);

        if (!finished) {
            System.out.println();
            System.out.println("TIMEOUT: " + done.getCount()
                    + " client(s) did not finish within "
                    + OVERALL_TIMEOUT_SECONDS + " seconds.");
            System.out.println("A timeout alone does NOT prove a deadlock. "
                    + "Check the server threads (jstack / jcmd Thread.print) and log.");

            for (Thread t : threads) {
                if (t.isAlive()) {
                    System.out.println("  " + t.getName() + " state: " + t.getState());
                }
            }

            ThreadMXBean bean = ManagementFactory.getThreadMXBean();
            long[] deadlocked = bean.findDeadlockedThreads();
            System.out.println("Deadlocked threads inside THIS test program: "
                    + (deadlocked == null ? 0 : deadlocked.length));
        }

        List<Result> sorted = new ArrayList<>(results);
        sorted.sort(Comparator.comparingInt(x -> x.req.clientNumber));

        System.out.println();
        System.out.println("---- Per-client results ----");
        for (Result x : sorted) {
            System.out.println("Client " + x.req.clientNumber
                    + " [" + x.req.group + "] "
                    + x.req.resourceId + " "
                    + x.req.startTime + " -> " + x.outcome
                    + " (" + x.millis + " ms)"
                    + (x.detail == null || x.detail.isEmpty() ? "" : " | " + x.detail));
        }

        int aSuccess = 0, aRejected = 0, bSuccess = 0, bRejected = 0;
        for (Result x : sorted) {
            boolean a = x.req.group.startsWith("A");
            if (x.outcome.equals("SUCCESS")) {
                if (a) aSuccess++; else bSuccess++;
            } else if (x.outcome.equals("REJECTED")) {
                if (a) aRejected++; else bRejected++;
            }
        }

        System.out.println();
        System.out.println("---- Summary ----");
        System.out.println("Requests sent:           " + sent.get() + " of " + TOTAL_CLIENTS);
        System.out.println("Requests completed:      " + completed.get());
        System.out.println("BOOK_SUCCESS:            " + success.get());
        System.out.println("BOOK_FAILED (rejected):  " + rejected.get());
        System.out.println("Server errors:           " + serverErrors.get()
                + "  (reply starts with 'Server error', not a real rejection)");
        System.out.println("Other responses:         " + otherResponses.get());
        System.out.println("Connection errors:       " + connectionErrors.get());
        System.out.println("Timeouts:                " + timeouts.get());
        System.out.println("Other errors:            " + otherErrors.get());
        System.out.println("Total time:              " + totalMs + " ms");
        System.out.println("All clients finished:    " + finished);

        System.out.println();
        System.out.println("---- Checks against the expected behaviour ----");
        System.out.println("Group A (same resource, same slot):");
        System.out.println("  Expected: success=1, rejected=" + (SAME_RESOURCE_CLIENTS - 1));
        System.out.println("  Actual:   success=" + aSuccess + ", rejected=" + aRejected
                + "  -> matches: "
                + (aSuccess == 1 && aRejected == SAME_RESOURCE_CLIENTS - 1));
        System.out.println("Group B (different resources / slots):");
        System.out.println("  Expected: success=" + DIFFERENT_RESOURCE_CLIENTS + ", rejected=0");
        System.out.println("  Actual:   success=" + bSuccess + ", rejected=" + bRejected
                + "  -> matches: "
                + (bSuccess == DIFFERENT_RESOURCE_CLIENTS && bRejected == 0));
        if (serverErrors.get() > 0) {
            System.out.println();
            System.out.println("WARNING: " + serverErrors.get()
                    + " request(s) got a 'Server error' reply. This run does NOT test "
                    + "double booking. Fix the server problem first (see the reason "
                    + "above) and run again on empty days.");
        }

        System.out.println();
        System.out.println("Now check the database for overlapping bookings (see the guide).");
    }
}
