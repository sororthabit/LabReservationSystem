package com.labsystem.gui;

import com.labsystem.client.LabClient;
import com.labsystem.protocol.Message;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

public class WireframeUI extends JFrame {

    private final JTextField resourceIdField = new JTextField("WS-001");
    private final JTextField userIdField = new JTextField("1");
    private final JTextField startTimeField = new JTextField("2027-01-10T10:00:00");
    private final JTextField endTimeField = new JTextField("2027-01-10T11:00:00");
    private final JButton bookButton = new JButton("Book");
    private final JTextArea statusArea = new JTextArea("Ready", 4, 40);

    public WireframeUI() {
        setTitle("University Lab Equipment Reservation System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridLayout(5, 2, 10, 10));
        form.setBorder(BorderFactory.createTitledBorder("Booking Information"));
        form.add(new JLabel("Resource ID:"));
        form.add(resourceIdField);
        form.add(new JLabel("User ID:"));
        form.add(userIdField);
        form.add(new JLabel("Start Time:"));
        form.add(startTimeField);
        form.add(new JLabel("End Time:"));
        form.add(endTimeField);
        form.add(new JLabel(""));
        form.add(bookButton);
        add(form, BorderLayout.CENTER);

        statusArea.setEditable(false);
        statusArea.setLineWrap(true);
        statusArea.setWrapStyleWord(true);
        JScrollPane statusPane = new JScrollPane(statusArea);
        statusPane.setBorder(BorderFactory.createTitledBorder("Status"));
        add(statusPane, BorderLayout.SOUTH);

        bookButton.addActionListener(e -> sendBookingRequest());

        pack();
        setLocationRelativeTo(null);
    }

    private void sendBookingRequest() {
        String resourceId = resourceIdField.getText().trim();
        String userId = userIdField.getText().trim();
        String startTime = startTimeField.getText().trim();
        String endTime = endTimeField.getText().trim();

        // 1) الحقول غير فارغة
        if (resourceId.isEmpty() || userId.isEmpty()
                || startTime.isEmpty() || endTime.isEmpty()) {
            statusArea.setText("Error: All fields are required");
            return;
        }

        // 2) رقم المستخدم عدد صحيح موجب
        try {
            if (Integer.parseInt(userId) <= 0) {
                statusArea.setText("Error: User ID must be a positive number");
                return;
            }
        } catch (NumberFormatException e) {
            statusArea.setText("Error: User ID must be a positive number");
            return;
        }

        // 3) صيغة الوقت، والنهاية بعد البداية
        try {
            LocalDateTime start = LocalDateTime.parse(startTime);
            LocalDateTime end = LocalDateTime.parse(endTime);
            if (!end.isAfter(start)) {
                statusArea.setText("Error: End time must be after start time");
                return;
            }
        } catch (DateTimeParseException e) {
            statusArea.setText("Error: Invalid date/time format\n"
                    + "Example: 2027-01-10T10:00:00");
            return;
        }

        Map<String, String> data = new HashMap<>();
        data.put("resourceId", resourceId);
        data.put("userId", userId);
        data.put("startTime", startTime);
        data.put("endTime", endTime);
        data.put("sessionId", "demo-session");
        Message request = new Message("BOOK_REQUEST", data);

        bookButton.setEnabled(false);
        statusArea.setText("Booking in progress...");

        // الاتصال في الخلفية حتى لا تتجمد الواجهة
        new SwingWorker<Message, Void>() {
            @Override
            protected Message doInBackground() throws Exception {
                return LabClient.sendRequest(request);
            }

            @Override
            protected void done() {
                try {
                    showResponse(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    statusArea.setText("Error: Request interrupted");
                } catch (ExecutionException e) {
                    e.printStackTrace(); // التفاصيل في Terminal فقط
                                    statusArea.setText("Unable to connect to the server.");
                } finally {
                    bookButton.setEnabled(true);
                    JOptionPane.showMessageDialog(WireframeUI.this, statusArea.getText());
                }
            }
        }.execute();
    }

        private void showResponse(Message response) {
        if ("BOOK_SUCCESS".equals(response.getType())) {
            statusArea.setText("Booking successful!\nBooking ID: "
                    + response.getData().get("bookingId"));
        } else if ("BOOK_FAILED".equals(response.getType())) {
            statusArea.setText(friendlyMessage(response.getData().get("reason")));
        } else {
            statusArea.setText("Unexpected response from the server.");
        }
    }

    // تحويل سبب الرفض القادم من السيرفر إلى رسالة مفهومة
    private String friendlyMessage(String reason) {
        if (reason == null) {
            return "Booking failed. Please try again.";
        }
        if (reason.contains("Invalid session")) {
            return "Invalid session. Please try again.";
        }
        if (reason.contains("already booked")) {
            return "This resource is already booked for the selected time.";
        }
        if (reason.contains("not available")) {
            return "This resource is currently unavailable.";
        }
        if (reason.contains("does not exist")) {
            return "Resource not found. Please check the Resource ID.";
        }
        System.err.println("Server reason: " + reason); // التفاصيل في Terminal فقط
        return "Booking failed. Please try again.";
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new WireframeUI().setVisible(true));
    }
}
