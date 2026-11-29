package com.lumen.ui;
import com.lumen.api.ApiServer;
import com.lumen.auth.AuthService;
import com.lumen.dao.AccountDao;
import com.lumen.dao.Database;
import com.lumen.dao.JdbcPlannerItemDao;
import com.lumen.dao.ProgressDao;
import com.lumen.io.ExportService;
import com.lumen.service.BackupScheduler;
import com.lumen.service.PlannerService;
import com.lumen.service.GamificationService;
import com.lumen.service.ReminderScheduler;
import com.lumen.service.SeedData;
import com.lumen.util.AppConfig;
import com.lumen.util.AppLog;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import java.nio.file.Files;
import java.nio.file.Path;
public class LumenApp extends Application {
 private ApiServer server;
 private ReminderScheduler reminders;
 private BackupScheduler backups;
 @Override public void start(Stage stage) {
  try {
   Path configPath=Path.of("config.properties");AppConfig config=new AppConfig(configPath);if(!Files.exists(configPath))config.save();int port=Integer.parseInt(config.get("port"));
   Database db=new Database(Path.of("lumen.db"));JdbcPlannerItemDao dao=new JdbcPlannerItemDao(db);SeedData.seedIfEmpty(dao);PlannerService service=new PlannerService(dao);server=new ApiServer(port,service,dao,new AuthService(new AccountDao(db)),new GamificationService(dao,new ProgressDao(db)));
   FXMLLoader loader=new FXMLLoader(getClass().getResource("/ui/main.fxml"));loader.setControllerFactory(type->new LumenController(port));Parent root=loader.load();Scene scene=new Scene(root,1100,760);scene.getStylesheets().add(getClass().getResource("/ui/lumen.css").toExternalForm());stage.setTitle("Lumen - lifestyle planner");stage.setMinWidth(760);stage.setMinHeight(560);stage.setScene(scene);stage.show();
   reminders=new ReminderScheduler(service,title->Platform.runLater(()->new Alert(Alert.AlertType.INFORMATION,"A gentle reminder: "+title).show()));backups=new BackupScheduler(new ExportService(dao),Path.of("backups"));AppLog.LOG.info("Lumen desktop started on port "+port);
  }catch(Exception e){if(server!=null)server.close();AppLog.LOG.severe("Lumen could not start: "+e.getMessage());Alert alert=new Alert(Alert.AlertType.ERROR,"Lumen could not start: "+e.getMessage());alert.setHeaderText("Unable to open planner");alert.showAndWait();}
 }
 @Override public void stop(){if(reminders!=null)reminders.close();if(backups!=null)backups.close();if(server!=null)server.close();}
 public static void main(String[] args){launch(args);}
}
