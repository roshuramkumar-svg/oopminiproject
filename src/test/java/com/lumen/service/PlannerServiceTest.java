package com.lumen.service;
import com.lumen.dao.*;import com.lumen.exception.ValidationException;import com.lumen.model.Task;import org.junit.jupiter.api.Test;import org.junit.jupiter.api.io.TempDir;import java.nio.file.Path;import static org.junit.jupiter.api.Assertions.*;
class PlannerServiceTest {
 @TempDir Path temp;
 @Test void validatesTaskAndCompletesSavedTask()throws Exception{PlannerService service=new PlannerService(new JdbcPlannerItemDao(new Database(temp.resolve("tasks.db"))));assertThrows(ValidationException.class,()->service.createTask(new Task(" ")));Task task=service.createTask(new Task("Take a walk"));Task completed=service.complete(task.getId());assertTrue(completed.isCompleted());assertNotNull(completed.getCompletedAt());}
}
