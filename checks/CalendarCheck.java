package com.cantonadong.mycalendar;
import java.time.LocalDate;
public class CalendarCheck {
    public static void main(String[] args) {
        Holidays holidays = new Holidays();
        assert holidays.names.get(LocalDate.of(2026, 1, 1)).split("\n").length == 3;
        assert holidays.work.contains(LocalDate.of(2026, 10, 10));
        assert holidays.names.get(LocalDate.of(2026, 7, 3)).contains("补休");
        assert Main.interval(LocalDate.of(2026,1,31), LocalDate.of(2026,2,28)).equals("1 个月 0 天\n共 28 天");
        System.out.println("CalendarCheck passed");
    }
}
