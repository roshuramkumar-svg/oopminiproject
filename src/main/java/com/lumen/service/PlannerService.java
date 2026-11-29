package com.lumen.service;
import com.lumen.dao.JdbcPlannerItemDao;
import com.lumen.exception.ValidationException;
import com.lumen.model.PlannerItem;
import com.lumen.model.Task;
import java.util.List;
public class PlannerService {
    private final JdbcPlannerItemDao dao;
    public PlannerService(JdbcPlannerItemDao dao) { this.dao = dao; }
    public Task createTask(Task task) throws ValidationException {
        return createTask(task, null);
    }
    public Task createTask(Task task, String ownerId) throws ValidationException {
        if (task == null || task.getTitle() == null || task.getTitle().isBlank()) throw new ValidationException("Add a title for this task.");
        if (task.getTitle().length() > 200) throw new ValidationException("Task titles must be 200 characters or fewer.");
        return (Task) dao.save(task, ownerId);
    }
    public List<Task> tasks() { return tasks(null); }
    public List<Task> tasks(String ownerId) { return dao.findTasks(ownerId); }
    public List<PlannerItem> timeline() { return timeline(null); }
    public List<PlannerItem> timeline(String ownerId) { return dao.findAll(ownerId); }
    public Task complete(String id) throws ValidationException {
        return complete(id, null);
    }
    public Task complete(String id, String ownerId) throws ValidationException {
        Task task = dao.findById(id, ownerId).filter(Task.class::isInstance).map(Task.class::cast).orElseThrow(() -> new ValidationException("Task was not found."));
        task.setCompleted(true); return (Task) dao.save(task, ownerId);
    }
    public void delete(String id) { delete(id, null); }
    public void delete(String id, String ownerId) { dao.delete(id, ownerId); }
}
