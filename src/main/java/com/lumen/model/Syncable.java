package com.lumen.model;
import java.time.LocalDateTime;
public interface Syncable { long getSyncVersion(); LocalDateTime getUpdatedAt(); }
