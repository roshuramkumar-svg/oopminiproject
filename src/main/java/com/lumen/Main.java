package com.lumen;
import com.lumen.api.ApiServer;
import com.lumen.auth.AuthService;
import com.lumen.dao.AccountDao;
import com.lumen.dao.Database;
import com.lumen.dao.JdbcPlannerItemDao;
import com.lumen.dao.ProgressDao;
import com.lumen.service.PlannerService;
import com.lumen.service.GamificationService;
import com.lumen.service.SeedData;
import com.lumen.util.AppConfig;
import com.lumen.util.AppLog;
import java.nio.file.Files;
import java.nio.file.Path;
public final class Main {
 public static void main(String[] args)throws Exception{
  Path configPath=Path.of("config.properties");AppConfig config=new AppConfig(configPath);if(!Files.exists(configPath))config.save();
  Database database=new Database(Path.of("lumen.db"));JdbcPlannerItemDao dao=new JdbcPlannerItemDao(database);SeedData.seedIfEmpty(dao);
  int port=args.length>1&&args[0].equals("--server")?Integer.parseInt(args[1]):Integer.parseInt(config.get("port"));
  ApiServer server=new ApiServer(port,new PlannerService(dao),dao,new AuthService(new AccountDao(database)),new GamificationService(dao,new ProgressDao(database)));Runtime.getRuntime().addShutdownHook(new Thread(server::close));AppLog.LOG.info("Lumen web planner started on port "+port);System.out.println("Lumen web planner is running at http://localhost:"+port);
 }
}
