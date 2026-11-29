package com.lumen.util;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
public final class AppLog {
    public static final Logger LOG = Logger.getLogger("com.lumen");
    static {
        try { Files.createDirectories(Path.of("logs")); FileHandler handler = new FileHandler("logs/lumen.log", true); handler.setFormatter(new SimpleFormatter()); LOG.addHandler(handler); }
        catch (IOException e) { System.err.println("Could not create Lumen log file: " + e.getMessage()); }
    }
    private AppLog() {}
}
