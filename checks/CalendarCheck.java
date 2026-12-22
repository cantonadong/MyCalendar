package com.cantonadong.mycalendar;
import java.time.LocalDate;
public class CalendarCheck {
    public static void main(String[] args) {
        Holidays holidays = new Holidays();
        assert holidays.names.get(LocalDate.of(2026, 1, 1)).split("\n").length == 3;
        assert holidays.work.contains(LocalDate.of(2026, 10, 10));
        assert holidays.names.get(LocalDate.of(2026, 7, 3)).contains("补休");
        assert Main.interval(LocalDate.of(2026,1,31), LocalDate.of(2026,2,28)).equals("1 个月 0 天\n共 28 天");
        assert Main.interval(LocalDate.of(2026,12,11), LocalDate.of(2026,12,18)).equals("7 天");
        assert Main.interval(LocalDate.of(2026,12,18), LocalDate.of(2026,12,11)).equals("−7 天");
        assert Main.interval(LocalDate.of(2026,12,11), LocalDate.of(2026,12,11)).equals("0 天");
        LocalDate today=LocalDate.of(2026,12,11);
        assert String.join("|",Main.eventStatus(0,LocalDate.of(1990,12,20),today)).equals("距 36 岁生日 还有|9 天");
        assert String.join("|",Main.eventStatus(0,LocalDate.of(1990,12,11),today)).equals("今天是|36 岁生日");
        assert String.join("|",Main.eventStatus(0,LocalDate.of(1990,1,1),today)).equals("距 37 岁生日 还有|21 天");
        assert String.join("|",Main.eventStatus(1,LocalDate.of(2000,2,29),today)).equals("距 27 周年 还有|79 天");
        assert String.join("|",Main.eventStatus(2,LocalDate.of(2027,1,1),today)).equals("还有|21 天");
        assert String.join("|",Main.eventStatus(2,LocalDate.of(2026,12,1),today)).equals("已经|10 天");
        assert String.join("|",Main.eventStatus(3,LocalDate.of(2026,12,1),today)).equals("已经|10 天");
        assert String.join("|",Main.eventStatus(3,today,today)).equals("就是|今天");
        for(LocalDate d=Lunar.newYear(1899);d.isBefore(Lunar.newYear(2100).plusDays(354));d=d.plusDays(1)){
            int[] l=Lunar.of(d);
            assert d.equals(Lunar.toSolar(l[0],l[1],l[3]==1,l[2])):d;
        }
        assert java.util.Arrays.equals(Lunar.of(LocalDate.of(2027,2,6)),new int[]{2027,0,1,0});
        assert java.util.Arrays.equals(Lunar.of(LocalDate.of(2027,2,5)),new int[]{2026,11,29,0});
        assert java.util.Arrays.equals(Lunar.of(LocalDate.of(2023,3,22)),new int[]{2023,1,1,1});
        assert java.util.Arrays.equals(Lunar.of(LocalDate.of(2020,5,23)),new int[]{2020,3,1,1});
        assert java.util.Arrays.equals(Lunar.of(LocalDate.of(1900,1,1)),new int[]{1899,11,1,0});
        assert Lunar.toSolar(2024,1,true,1)==null&&Lunar.toSolar(2023,1,true,1).equals(LocalDate.of(2023,3,22));
        assert "冬至".equals(Lunar.term(LocalDate.of(2026,12,22)))&&Lunar.term(LocalDate.of(2026,12,23))==null;
        assert "清明".equals(Lunar.term(LocalDate.of(2026,4,5)))&&"立春".equals(Lunar.term(LocalDate.of(2025,2,3)));
        assert Lunar.term(LocalDate.of(1899,12,22))==null&&Lunar.term(LocalDate.of(2101,1,5))==null;
        assert "除夕".equals(Lunar.festival(LocalDate.of(2027,2,5)))&&"春节".equals(Lunar.festival(LocalDate.of(2027,2,6)));
        assert "七夕".equals(Lunar.festival(LocalDate.of(2026,8,19)))&&"重阳".equals(Lunar.festival(LocalDate.of(2026,10,18)));
        assert "端午".equals(Lunar.festival(LocalDate.of(2025,5,31)))&&Lunar.festival(LocalDate.of(2025,8,8))==null; // 闰六月
        System.out.println("CalendarCheck passed");
    }
}
