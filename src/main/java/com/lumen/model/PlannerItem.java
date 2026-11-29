package com.lumen.model;
import java.time.LocalDateTime;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonProperty;
/** Common identity and sync metadata shared by all timeline items. */
public abstract class PlannerItem implements Syncable, Exportable {
    private String id = UUID.randomUUID().toString();
    private String title = "";
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = LocalDateTime.now();
    private long syncVersion = 1;
    protected PlannerItem() {}
    protected PlannerItem(String title) { this.title = title; }
    @JsonProperty(value = "type", access = JsonProperty.Access.READ_ONLY)
    public String getType() { return exportType(); }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; touch(); }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    @Override public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    @Override public long getSyncVersion() { return syncVersion; }
    public void setSyncVersion(long syncVersion) { this.syncVersion = syncVersion; }
    public void touch() { updatedAt = LocalDateTime.now(); syncVersion++; }
}
