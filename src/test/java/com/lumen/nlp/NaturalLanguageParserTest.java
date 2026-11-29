package com.lumen.nlp;
import com.lumen.exception.ParseException;import com.lumen.model.*;import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class NaturalLanguageParserTest {
 private final NaturalLanguageParser parser=new NaturalLanguageParser();
 @Test void parsesReminderWithDateTimeAndPriority()throws Exception{Task t=(Task)parser.parse("Remind me to call mom tomorrow at 6pm, high priority").item();assertEquals("call mom",t.getTitle());assertEquals(Priority.HIGH,t.getPriority());assertEquals(18,t.getRemindAt().getHour());assertNotNull(t.getDueDate());}
 @Test void parsesExpenseAndSleep()throws Exception{assertEquals("groceries",((Expense)parser.parse("Spent 450 on groceries").item()).getCategory());assertEquals(7,((HealthEntry)parser.parse("Slept 7 hours").item()).getSleepHours());}
 @Test void rejectsUnsupportedCaptureWithHelpfulParseException(){assertThrows(ParseException.class,()->parser.parse("hello there"));}
}
