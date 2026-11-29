package com.lumen.io;
import com.lumen.dao.*;import com.lumen.model.Task;import org.junit.jupiter.api.Test;import org.junit.jupiter.api.io.TempDir;import java.nio.file.Path;import static org.junit.jupiter.api.Assertions.*;
class ExportServiceTest {
 @TempDir Path temp;
 @Test void createsAndRestoresPortableZipBackup()throws Exception{JdbcPlannerItemDao source=new JdbcPlannerItemDao(new Database(temp.resolve("source.db")));source.save(new Task("Keep this thought"));Path zip=new ExportService(source).backup(temp.resolve("backup.zip"));JdbcPlannerItemDao restored=new JdbcPlannerItemDao(new Database(temp.resolve("restored.db")));new ExportService(restored).restore(zip);assertEquals("Keep this thought",restored.findTasks().get(0).getTitle());}
}
