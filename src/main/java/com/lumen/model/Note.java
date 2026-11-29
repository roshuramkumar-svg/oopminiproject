package com.lumen.model;
import java.util.LinkedHashSet;
import java.util.Set;
public class Note extends PlannerItem implements Searchable {
    private String markdown = "";
    private String mood = "";
    private Set<String> tags = new LinkedHashSet<>();
    public Note() {}
    public Note(String title) { super(title); }
    public String getMarkdown() { return markdown; }
    public void setMarkdown(String value) { markdown = value; }
    public String getMood() { return mood; }
    public void setMood(String value) { mood = value; }
    public Set<String> getTags() { return tags; }
    public void setTags(Set<String> value) { tags = value == null ? new LinkedHashSet<>() : value; }
    @Override public boolean matches(String query) { String q = query == null ? "" : query.toLowerCase(); return getTitle().toLowerCase().contains(q) || markdown.toLowerCase().contains(q) || tags.stream().anyMatch(t -> t.toLowerCase().contains(q)); }
    @Override public String exportType() { return "note"; }
}
