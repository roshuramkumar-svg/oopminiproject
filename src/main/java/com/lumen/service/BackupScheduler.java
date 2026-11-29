package com.lumen.service;
import com.lumen.io.ExportService;
import com.lumen.util.AppLog;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
public final class BackupScheduler implements AutoCloseable {
 private final ExportService exports;
 private final Path directory;
 private final ScheduledExecutorService executor=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"lumen-backups");t.setDaemon(true);return t;});
 public BackupScheduler(ExportService exports,Path directory){this.exports=exports;this.directory=directory;executor.scheduleAtFixedRate(this::backup,24,24,TimeUnit.HOURS);}
 private void backup(){try{Files.createDirectories(directory);String name="lumen-"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))+".zip";exports.backup(directory.resolve(name));AppLog.LOG.info("Automatic planner backup created: "+name);}catch(Exception e){AppLog.LOG.log(Level.SEVERE,"Automatic planner backup failed",e);}}
 @Override public void close(){executor.shutdownNow();}
}
