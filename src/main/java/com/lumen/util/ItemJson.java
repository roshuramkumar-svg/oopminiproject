package com.lumen.util;
import com.fasterxml.jackson.databind.JsonNode;
import com.lumen.model.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
public final class ItemJson {
 private ItemJson(){}
 public static List<PlannerItem> readList(String json)throws IOException{JsonNode root=Json.MAPPER.readTree(json);if(!root.isArray())throw new IOException("Expected a JSON array of planner items");List<PlannerItem> result=new ArrayList<>();for(JsonNode node:root)result.add(readItem(node));return result;}
 public static PlannerItem readItem(JsonNode node)throws IOException{String type=node.path("type").asText("");Class<? extends PlannerItem> clazz=switch(type){case "task"->Task.class;case "event"->Event.class;case "recurring-event"->RecurringEvent.class;case "habit"->Habit.class;case "goal"->Goal.class;case "note"->Note.class;case "expense"->Expense.class;case "budget"->Budget.class;case "health"->HealthEntry.class;case "meal"->Meal.class;default->throw new IOException("Unknown planner item type: "+type);};return Json.MAPPER.treeToValue(node,clazz);}
}
