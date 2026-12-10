package com.cantonadong.mycalendar;
import java.nio.file.*;
import java.time.LocalDate;
import org.json.JSONObject;
public class HolidayFeedCheck {
    public static void main(String[] args)throws Exception{
        JSONObject bundle=new JSONObject();
        for(int year=2026;year<=2027;year++)for(String country:HolidayFeed.COUNTRIES){
            String key=country+"-"+year;
            bundle.put(key,new String(Files.readAllBytes(Paths.get("app/src/main/assets/holidays/"+key+".json")),"UTF-8"));
        }
        Holidays h=HolidayFeed.parse(bundle);
        for(String d:new String[]{"2027-01-31","2027-02-14","2027-05-08","2027-09-26","2027-10-09"})assert h.work.contains(LocalDate.parse(d));
        assert h.names.get(LocalDate.parse("2027-02-13")).contains("春节");
        assert h.names.get(LocalDate.parse("2027-12-31")).contains("美国");
        assert h.names.get(LocalDate.parse("2026-07-03")).contains("补休");
        assert h.names.get(LocalDate.parse("2027-10-11")).contains("哥伦布");
        assert h.names.get(LocalDate.parse("2027-12-28")).contains("节礼日");
        assert h.names.get(LocalDate.parse("2026-01-01")).split("\n").length==3;
        System.out.println("HolidayFeedCheck passed");
    }
}
