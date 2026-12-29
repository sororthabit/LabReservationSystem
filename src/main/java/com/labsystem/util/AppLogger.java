package com.labsystem.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.logging.ConsoleHandler;
import java.util.logging.Level;

public class AppLogger {

    private static final Logger LOGGER = Logger.getLogger("LabSystemLogger");

    static {
        try {
            // Create logs directory if it does not exist
            Path logDirectory = Paths.get("logs");
            Files.createDirectories(logDirectory);

            // Save logs to a file
            FileHandler fileHandler =
                    new FileHandler("logs/server.log", true);

            fileHandler.setFormatter(new SimpleFormatter());
            fileHandler.setLevel(Level.ALL);

            // Display logs in the console
            ConsoleHandler consoleHandler = new ConsoleHandler();
            consoleHandler.setLevel(Level.ALL);

            LOGGER.setUseParentHandlers(false);
            LOGGER.addHandler(fileHandler);
            LOGGER.addHandler(consoleHandler);
            LOGGER.setLevel(Level.ALL);

        } catch (IOException e) {
            System.err.println("Failed to initialize logger: " + e.getMessage());
        }
    }

    private AppLogger() {
        // Prevent object creation
    }

    public static void info(String message) {
        LOGGER.info(message);
    }

    public static void warning(String message) {
        LOGGER.warning(message);
    }

    public static void error(String message) {
        LOGGER.severe(message);
    }

    public static void error(String message, Exception e) {
        LOGGER.log(Level.SEVERE, message, e);
    }
}