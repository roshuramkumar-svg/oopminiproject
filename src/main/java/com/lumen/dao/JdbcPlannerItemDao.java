package com.lumen.dao;
import com.fasterxml.jackson.databind.JsonNode;
import com.lumen.exception.DatabaseException;
import com.lumen.model.*;
import com.lumen.util.Json;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
public class JdbcPlannerItemDao implements Dao<PlannerItem> {
    private final Database database;
    public JdbcPlannerItemDao(Database database) { this.database = database; }
    @Override public PlannerItem save(PlannerItem item) { return save(item, null); }
    public PlannerItem save(PlannerItem item, String ownerId) {
        if (item.getTitle() == null || item.getTitle().isBlank()) throw new IllegalArgumentException("Title is required");
        item.touch();
        try (Connection c = database.connection()) {
            c.setAutoCommit(false);
            try (PreparedStatement p = c.prepareStatement("INSERT INTO planner_items(id,owner_id,item_type,title,created_at,updated_at,sync_version,payload) VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET item_type=excluded.item_type,title=excluded.title,updated_at=excluded.updated_at,sync_version=excluded.sync_version,payload=excluded.payload WHERE planner_items.owner_id IS excluded.owner_id")) {
                p.setString(1, item.getId()); p.setString(2, ownerId); p.setString(3, item.exportType()); p.setString(4, item.getTitle()); p.setString(5, item.getCreatedAt().toString()); p.setString(6, item.getUpdatedAt().toString()); p.setLong(7, item.getSyncVersion()); p.setString(8, Json.MAPPER.writeValueAsString(item));
                if (p.executeUpdate() == 0) throw new IllegalArgumentException("This planner item belongs to another account.");
            }
            if (item instanceof Task task) {
                try (PreparedStatement clear = c.prepareStatement("DELETE FROM task_tags WHERE task_id=? AND EXISTS (SELECT 1 FROM planner_items WHERE id=? AND owner_id IS ?)")) { clear.setString(1, task.getId()); clear.setString(2, task.getId()); clear.setString(3, ownerId); clear.executeUpdate(); }
                try (PreparedStatement insert = c.prepareStatement("INSERT INTO task_tags(task_id,tag) VALUES(?,?)")) { for (String tag : task.getTags()) { insert.setString(1, task.getId()); insert.setString(2, tag); insert.addBatch(); } insert.executeBatch(); }
            }
            c.commit(); return item;
        } catch (Exception e) { throw new DatabaseException("Unable to save planner item", e); }
    }
    @Override public Optional<PlannerItem> findById(String id) {
        try (Connection c = database.connection(); PreparedStatement p = c.prepareStatement("SELECT item_type,payload FROM planner_items WHERE id=?")) { p.setString(1, id); try (ResultSet r = p.executeQuery()) { return r.next() ? Optional.of(read(r.getString(1), r.getString(2))) : Optional.empty(); } }
        catch (Exception e) { throw new DatabaseException("Unable to read planner item", e); }
    }
    public Optional<PlannerItem> findById(String id, String ownerId) {
        try (Connection c = database.connection(); PreparedStatement p = c.prepareStatement("SELECT item_type,payload FROM planner_items WHERE id=? AND owner_id IS ?")) { p.setString(1, id); p.setString(2, ownerId); try (ResultSet r = p.executeQuery()) { return r.next() ? Optional.of(read(r.getString(1), r.getString(2))) : Optional.empty(); } }
        catch (Exception e) { throw new DatabaseException("Unable to read planner item", e); }
    }
    @Override public List<PlannerItem> findAll() {
        List<PlannerItem> items = new ArrayList<>();
        try (Connection c = database.connection(); PreparedStatement p = c.prepareStatement("SELECT item_type,payload FROM planner_items ORDER BY updated_at DESC"); ResultSet r = p.executeQuery()) {
            while (r.next()) items.add(read(r.getString(1), r.getString(2)));
            return items;
        } catch (Exception e) { throw new DatabaseException("Unable to list planner items", e); }
    }
    public List<PlannerItem> findAll(String ownerId) {
        List<PlannerItem> items = new ArrayList<>();
        try (Connection c = database.connection(); PreparedStatement p = c.prepareStatement("SELECT item_type,payload FROM planner_items WHERE owner_id IS ? ORDER BY updated_at DESC")) { p.setString(1, ownerId); try (ResultSet r = p.executeQuery()) { while (r.next()) items.add(read(r.getString(1), r.getString(2))); return items; } }
        catch (Exception e) { throw new DatabaseException("Unable to list planner items", e); }
    }
    @Override public void delete(String id) {
        try (Connection c = database.connection(); PreparedStatement p = c.prepareStatement("DELETE FROM planner_items WHERE id=?")) { p.setString(1, id); p.executeUpdate(); }
        catch (SQLException e) { throw new DatabaseException("Unable to delete planner item", e); }
    }
    public void delete(String id, String ownerId) {
        try (Connection c = database.connection(); PreparedStatement p = c.prepareStatement("DELETE FROM planner_items WHERE id=? AND owner_id IS ?")) { p.setString(1, id); p.setString(2, ownerId); p.executeUpdate(); }
        catch (SQLException e) { throw new DatabaseException("Unable to delete planner item", e); }
    }
    public List<Task> findTasks() { return findAll().stream().filter(Task.class::isInstance).map(Task.class::cast).toList(); }
    public List<Task> findTasks(String ownerId) { return findAll(ownerId).stream().filter(Task.class::isInstance).map(Task.class::cast).toList(); }
    public boolean hasAnyItems() {
        try (Connection c = database.connection(); PreparedStatement p = c.prepareStatement("SELECT 1 FROM planner_items LIMIT 1"); ResultSet r = p.executeQuery()) {
            return r.next();
        } catch (SQLException e) { throw new DatabaseException("Unable to inspect planner items", e); }
    }
    public void restoreItems(List<PlannerItem> items) {
        restoreItems(items, null);
    }
    public void restoreItems(List<PlannerItem> items, String ownerId) {
        try (Connection c = database.connection()) {
            c.setAutoCommit(false);
            try (PreparedStatement p = c.prepareStatement("INSERT INTO planner_items(id,owner_id,item_type,title,created_at,updated_at,sync_version,payload) VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET item_type=excluded.item_type,title=excluded.title,updated_at=excluded.updated_at,sync_version=excluded.sync_version,payload=excluded.payload WHERE planner_items.owner_id IS excluded.owner_id")) {
                for (PlannerItem item : items) { p.setString(1,item.getId());p.setString(2,ownerId);p.setString(3,item.exportType());p.setString(4,item.getTitle());p.setString(5,item.getCreatedAt().toString());p.setString(6,item.getUpdatedAt().toString());p.setLong(7,item.getSyncVersion());p.setString(8,Json.MAPPER.writeValueAsString(item));p.addBatch(); }
                p.executeBatch(); c.commit();
            } catch (Exception e) { c.rollback(); throw e; }
        } catch (Exception e) { throw new DatabaseException("Unable to restore planner items", e); }
    }
    private PlannerItem read(String type, String payload) throws Exception {
        Class<? extends PlannerItem> clazz = switch (type) {
            case "task" -> Task.class; case "event" -> Event.class; case "recurring-event" -> RecurringEvent.class;
            case "habit" -> Habit.class; case "goal" -> Goal.class; case "note" -> Note.class;
            case "expense" -> Expense.class; case "budget" -> Budget.class; case "health" -> HealthEntry.class; case "meal" -> Meal.class;
            default -> throw new IllegalArgumentException("Unknown planner item type: " + type);
        };
        JsonNode node = Json.MAPPER.readTree(payload);
        return Json.MAPPER.treeToValue(node, clazz);
    }
}
