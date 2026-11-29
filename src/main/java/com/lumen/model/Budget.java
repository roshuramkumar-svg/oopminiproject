package com.lumen.model;
import java.math.BigDecimal;
import java.time.YearMonth;
public class Budget extends PlannerItem {
 private String category="All";
 private YearMonth month=YearMonth.now();
 private BigDecimal monthlyLimit=BigDecimal.ZERO;
 public Budget(){}
 public Budget(String title){super(title);}
 public String getCategory(){return category;}
 public void setCategory(String value){category=value;}
 public YearMonth getMonth(){return month;}
 public void setMonth(YearMonth value){month=value;}
 public BigDecimal getMonthlyLimit(){return monthlyLimit;}
 public void setMonthlyLimit(BigDecimal value){monthlyLimit=value;}
 @Override public String exportType(){return "budget";}
}
