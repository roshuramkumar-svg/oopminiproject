package com.lumen.model;
public interface Exportable {
    String exportType();
    default String exportLabel() { return exportType() + ": " + ((PlannerItem) this).getTitle(); }
}
