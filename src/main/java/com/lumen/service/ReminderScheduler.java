package com.lumen.service;
import com.lumen.model.PlannerItem;
import com.lumen.model.Reminder;
import com.lumen.util.AppLog;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
public final class ReminderScheduler implements AutoCloseable {
 private final PlannerService service;
 private final Consumer<String> notification;
 private final Set<String> notified=ConcurrentHashMap.newKeySet();
 private final ScheduledExecutorService executor=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"lumen-reminders");t.setDaemon(true);return t;});
 public ReminderScheduler(PlannerService service,Consumer<String> notification){this.service=service;this.notification=notification;executor.scheduleAtFixedRate(this::check,0,1,TimeUnit.MINUTES);}
 private void check(){try{LocalDateTime now=LocalDateTime.now();for(PlannerItem item:service.timeline())if(item instanceof Reminder reminder&&reminder.reminderAt().filter(at->!at.isAfter(now)&&at.isAfter(now.minusMinutes(1))).isPresent()&&notified.add(item.getId()))notification.accept(item.getTitle());}catch(RuntimeException e){AppLog.LOG.log(Level.WARNING,"Reminder check failed",e);}}
 @Override public void close(){executor.shutdownNow();}
}
