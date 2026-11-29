package com.lumen.model;
import java.time.LocalDateTime;
import java.util.Optional;
public interface Reminder { Optional<LocalDateTime> reminderAt(); }
