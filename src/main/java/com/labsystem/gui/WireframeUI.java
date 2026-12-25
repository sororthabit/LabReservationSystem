package com.labsystem.gui;

import javax.swing.*;
import java.awt.*;

public class WireframeUI extends JFrame {

    public WireframeUI() {
        setTitle("Lab Reservation System - Wireframe");
        setSize(500, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel resourcesPanel = new JPanel();
        resourcesPanel.setBorder(BorderFactory.createTitledBorder("Available Resources"));
        resourcesPanel.add(new JList<>(new String[]{"WS-001", "WS-002", "HK-001"}));
        add(resourcesPanel, BorderLayout.NORTH);

        JPanel bookingPanel = new JPanel(new GridLayout(3, 2, 5, 5));
        bookingPanel.setBorder(BorderFactory.createTitledBorder("Book a Slot"));
        bookingPanel.add(new JLabel("Start Time:"));
        bookingPanel.add(new JTextField());
        bookingPanel.add(new JLabel("End Time:"));
        bookingPanel.add(new JTextField());
        bookingPanel.add(new JLabel(""));
        bookingPanel.add(new JButton("Confirm Booking")); 
        add(bookingPanel, BorderLayout.CENTER);

        JLabel statusLabel = new JLabel("Status: Ready (not connected yet)");
        add(statusLabel, BorderLayout.SOUTH);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new WireframeUI().setVisible(true));
    }
}

