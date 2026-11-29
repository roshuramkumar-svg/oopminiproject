package com.lumen.util;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
public final class AppConfig {
    private final Path path;
    private final Properties values = new Properties();
    public AppConfig(Path path) throws IOException {
        this.path = path;
        if (Files.exists(path)) try (InputStream in = Files.newInputStream(path)) { values.load(in); }
        values.putIfAbsent("theme", "sage"); values.putIfAbsent("appearance", "light"); values.putIfAbsent("port", "7070");
    }
    public String get(String key) { return values.getProperty(key); }
    public void set(String key, String value) { values.setProperty(key, value); }
    public void save() throws IOException {
        Path parent = path.toAbsolutePath().getParent(); if (parent != null) Files.createDirectories(parent);
        try (OutputStream out = Files.newOutputStream(path)) { values.store(out, "Lumen preferences"); }
    }
}
