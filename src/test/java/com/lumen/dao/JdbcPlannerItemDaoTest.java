package com.lumen.dao;
import com.lumen.model.Task;import org.junit.jupiter.api.Test;import org.junit.jupiter.api.io.TempDir;import java.nio.file.Path;import static org.junit.jupiter.api.Assertions.*;
class JdbcPlannerItemDaoTest {
 @TempDir Path temp;
 @Test void persistsAndDeletesTaskWithItsTags(){JdbcPlannerItemDao dao=new JdbcPlannerItemDao(new Database(temp.resolve("test.db")));Task task=new Task("A test task");task.getTags().add("test");dao.save(task);assertEquals("A test task",((Task)dao.findById(task.getId()).orElseThrow()).getTitle());assertEquals(1,dao.findTasks().size());dao.delete(task.getId());assertTrue(dao.findTasks().isEmpty());}
}
