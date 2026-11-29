package com.lumen.dao;
import com.lumen.model.PlannerItem;
import java.util.List;
import java.util.Optional;
public interface Dao<T extends PlannerItem> {
    T save(T item);
    Optional<T> findById(String id);
    List<T> findAll();
    void delete(String id);
}
