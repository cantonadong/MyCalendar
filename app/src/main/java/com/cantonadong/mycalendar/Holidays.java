package com.cantonadong.mycalendar;
import java.time.*;
import java.util.*;

final class Holidays {
    final NavigableMap<LocalDate,String> names=new TreeMap<>();
    final BitSet archives=new BitSet();
    final Set<LocalDate> work=new HashSet<>();
    void add(LocalDate d,String s){names.merge(d,s,(a,b)->a+"\n"+b);}
    void range(int m,int start,int end,String name){for(int i=start;i<=end;i++)add(LocalDate.of(2026,m,i),"中国 · "+name);}
    void fixed(int year,int m,int d,String name,boolean us,boolean paired){
        LocalDate actual=LocalDate.of(year,m,d);
        add(actual,name);
        int weekday=actual.getDayOfWeek().getValue();
        if(weekday>=6)add(actual.plusDays(us?(weekday==6?-1:1):(paired?2:8-weekday)),name+"（补休）");
    }
    Holidays(){this(true);}
    Holidays(boolean defaults){
        if(!defaults)return;
        range(1,1,3,"元旦");range(2,15,23,"春节");range(4,4,6,"清明");range(5,1,5,"劳动节");range(6,19,21,"端午");range(9,25,27,"中秋");range(10,1,7,"国庆");
        for(String day:"01-04 02-14 02-28 05-09 09-20 10-10".split(" "))work.add(LocalDate.parse("2026-"+day));
        for(int y=2025;y<=2027;y++){
            fixed(y,1,1,"美国 · 元旦",true,false);fixed(y,6,19,"美国 · 六月节",true,false);fixed(y,7,4,"美国 · 独立日",true,false);fixed(y,11,11,"美国 · 退伍军人节",true,false);fixed(y,12,25,"美国 · 圣诞节",true,false);
            int[][] rules={{1,3,1},{2,3,1},{5,-1,1},{9,1,1},{10,2,1},{11,4,4},{6,1,1},{10,4,1}};
            String[] labels={"美国 · 马丁·路德·金纪念日","美国 · 华盛顿诞辰","美国 · 阵亡将士纪念日","美国 · 劳动节","美国 · 哥伦布日","美国 · 感恩节","新西兰 · 国王诞辰","新西兰 · 劳动节"};
            for(int i=0;i<rules.length;i++){int[] r=rules[i];add(LocalDate.of(y,r[0],1).with(java.time.temporal.TemporalAdjusters.dayOfWeekInMonth(r[1],DayOfWeek.of(r[2]))),labels[i]);}
            fixed(y,1,1,"新西兰 · 元旦",false,true);fixed(y,1,2,"新西兰 · 新年次日",false,true);fixed(y,2,6,"新西兰 · 怀唐伊日",false,false);fixed(y,4,25,"新西兰 · 澳新军团日",false,false);fixed(y,12,25,"新西兰 · 圣诞节",false,true);fixed(y,12,26,"新西兰 · 节礼日",false,true);
            LocalDate friday=LocalDate.parse(new String[]{"2025-04-18","2026-04-03","2027-03-26"}[y-2025]);add(friday,"新西兰 · 耶稣受难日");add(friday.plusDays(3),"新西兰 · 复活节星期一");add(LocalDate.parse(new String[]{"2025-06-20","2026-07-10","2027-06-25"}[y-2025]),"新西兰 · 毛利新年");
        }
    }
}
