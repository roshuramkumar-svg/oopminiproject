package com.lumen.io;
import com.lumen.dao.JdbcPlannerItemDao;
import com.lumen.exception.BackupException;
import com.lumen.model.PlannerItem;
import com.lumen.util.Json;
import com.lumen.util.ItemJson;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
public class ExportService {
    private final JdbcPlannerItemDao dao;
    private final String ownerId;
    public ExportService(JdbcPlannerItemDao dao) { this(dao, null); }
    public ExportService(JdbcPlannerItemDao dao, String ownerId) { this.dao = dao; this.ownerId = ownerId; }
    private List<PlannerItem> findAll() { return ownerId == null ? dao.findAll() : dao.findAll(ownerId); }
    public void exportJson(Path path) throws IOException { try (BufferedWriter out = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) { Json.MAPPER.writerWithDefaultPrettyPrinter().writeValue(out, findAll()); } }
    public void exportCsv(Path path) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            out.write("id,type,title,createdAt,updatedAt,syncVersion\n");
            for (PlannerItem item : findAll()) out.write(csv(item.getId()) + "," + csv(item.exportType()) + "," + csv(item.getTitle()) + "," + csv(item.getCreatedAt().toString()) + "," + csv(item.getUpdatedAt().toString()) + "," + item.getSyncVersion() + "\n");
        }
    }
    public void importCsv(Path path) throws IOException {
        try (BufferedReader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String header = in.readLine(); if (header == null || !header.startsWith("id,type,title")) throw new IOException("CSV header must start with id,type,title");
            String line; List<PlannerItem> imported = new ArrayList<>();
            while ((line = in.readLine()) != null) {
                List<String> cells = parseCsv(line); if (cells.size() < 3) throw new IOException("Invalid CSV row: " + line);
                PlannerItem item = new com.lumen.model.Task(cells.get(2));
                if (!cells.get(0).isBlank()) item.setId(cells.get(0));
                if (cells.size() > 3 && !cells.get(3).isBlank()) item.setCreatedAt(java.time.LocalDateTime.parse(cells.get(3)));
                imported.add(item);
            }
            dao.restoreItems(imported, ownerId);
        }
    }
    public Path backup(Path zipPath) throws BackupException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(zipPath));
             var buffer = new java.io.ByteArrayOutputStream()) {
            Json.MAPPER.writerWithDefaultPrettyPrinter().writeValue(buffer, findAll());
            zip.putNextEntry(new ZipEntry("planner.json")); zip.write(buffer.toByteArray()); zip.closeEntry();
            return zipPath;
        } catch (IOException e) { throw new BackupException("Could not create backup", e); }
    }
    public void restore(Path zipPath) throws BackupException {
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(zipPath))) {
            ZipEntry entry; byte[] content = null;
            while ((entry = zip.getNextEntry()) != null) { if (entry.getName().equals("planner.json")) content = zip.readAllBytes(); zip.closeEntry(); }
            if (content == null) throw new IOException("Backup does not contain planner.json");
            List<PlannerItem> items = ItemJson.readList(new String(content, StandardCharsets.UTF_8));
            dao.restoreItems(items, ownerId);
        } catch (IOException | RuntimeException e) { throw new BackupException("Could not restore backup", e); }
    }
    private String csv(String value) { return "\"" + value.replace("\"", "\"\"") + "\""; }
    private List<String> parseCsv(String line) throws IOException {
        List<String> cells = new ArrayList<>(); StringBuilder cell = new StringBuilder(); boolean quoted = false;
        for (int i = 0; i < line.length(); i++) { char c = line.charAt(i); if (c == '"') { if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { cell.append('"'); i++; } else quoted = !quoted; } else if (c == ',' && !quoted) { cells.add(cell.toString()); cell.setLength(0); } else cell.append(c); }
        if (quoted) throw new IOException("Unclosed quoted CSV field"); cells.add(cell.toString()); return cells;
    }
}
