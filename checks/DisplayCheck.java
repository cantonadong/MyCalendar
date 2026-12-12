package com.cantonadong.mycalendar;

import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
public class DisplayCheck {
    @Test public void sameMonthTapReusesGridAndUpdatesDetails(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        main.selected=LocalDate.of(2026,12,31);
        main.show();
        android.view.ViewGroup grid=(android.view.ViewGroup)main.grid;
        android.view.View oldDetail=main.page.getChildAt(main.page.getChildCount()-2);
        ((android.view.ViewGroup)grid.getChildAt(0)).getChildAt(2).performClick();
        assertSame(grid,main.grid);
        assertEquals(LocalDate.of(2026,12,1),main.selected);
        assertNull(oldDetail.getParent());
        assertEquals("1 天",main.nextHoliday(LocalDate.of(2029,12,31),"美国")[1]);
    }
    @Test public void calendarRestDaysCountdownAndPicker(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        assertTrue(main.restDay(LocalDate.of(2026,12,12)));
        assertFalse(main.restDay(LocalDate.of(2026,10,10)));
        assertTrue(main.visible(LocalDate.of(1926,7,4)).contains("美国"));
        assertTrue(main.visible(LocalDate.of(2019,10,1)).contains("中国"));
        assertTrue(main.visible(LocalDate.of(2100,12,25)).contains("新西兰"));
        LocalDate eve=LocalDate.of(2026,12,31);
        for(String country:main.countries)
            assertEquals("1 天",main.nextHoliday(eve,country)[1]);
        main.getSharedPreferences("display",0).edit().putBoolean("美国",false).commit();
        assertFalse(main.visible(eve.plusDays(1)).contains("美国"));
        main.selected=LocalDate.of(2027,1,31);
        main.chooseMonth();
        android.app.AlertDialog picker=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        android.widget.LinearLayout container=(android.widget.LinearLayout)org.robolectric.Shadows.shadowOf(picker).getView();
        android.widget.LinearLayout wheels=(android.widget.LinearLayout)container.getChildAt(0);
        android.widget.NumberPicker months=(android.widget.NumberPicker)wheels.getChildAt(1);
        assertEquals("1 月",months.getDisplayedValues()[0]);
        months.setValue(2);
        picker.getButton(-1).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(LocalDate.of(2027,2,28),main.selected);
        main.chooseMonth();
        android.app.AlertDialog todayPicker=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        android.widget.LinearLayout todayContainer=(android.widget.LinearLayout)org.robolectric.Shadows.shadowOf(todayPicker).getView();
        ((android.widget.Button)todayContainer.getChildAt(1)).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(LocalDate.now(),main.selected);
        for(int i=1;i<=4;i++){main.openTab(i);assertEquals(i,main.tool);}
    }
    @Test public void gridOwnsDragUntilRelease(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        android.view.View root=main.getWindow().getDecorView();
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(1600,1073741824));
        root.layout(0,0,1080,1600);
        android.graphics.Rect rect=new android.graphics.Rect();assertTrue(main.grid.getGlobalVisibleRect(rect));
        int x=rect.centerX(),y=rect.centerY();LocalDate original=main.selected;
        int[] actions={0,2,2,2,1};int[] offsets={0,main.dp(12),main.dp(52),main.dp(70),main.dp(72)};
        for(int i=0;i<actions.length;i++){
            android.view.MotionEvent event=android.view.MotionEvent.obtain(0,i+1,actions[i],x,y-offsets[i],0);
            main.dispatchTouchEvent(event);event.recycle();
            if(i==1)assertEquals(0,((android.widget.ScrollView)main.page.getParent()).getScrollY());
        }
        assertEquals(original.plusMonths(1),main.selected);
    }
    @Test public void detailCardUpcomingFromSelectedAndDatePickerUnits(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        main.selected=LocalDate.of(2026,12,31);
        main.show();
        int count=main.page.getChildCount();
        android.widget.LinearLayout detail=(android.widget.LinearLayout)main.page.getChildAt(count-2);
        android.widget.LinearLayout upcoming=(android.widget.LinearLayout)main.page.getChildAt(count-1);
        android.widget.LinearLayout headerRow=(android.widget.LinearLayout)detail.getChildAt(0);
        android.widget.TextView weekLabel=(android.widget.TextView)headerRow.getChildAt(1);
        assertEquals(android.widget.LinearLayout.HORIZONTAL,headerRow.getOrientation());
        android.widget.LinearLayout dates=(android.widget.LinearLayout)headerRow.getChildAt(0);
        assertEquals("2026 年 12 月 31 日",((android.widget.TextView)dates.getChildAt(0)).getText().toString());
        assertTrue(((android.widget.TextView)dates.getChildAt(1)).getText().toString().startsWith("农历 "));
        assertEquals(android.view.Gravity.CENTER_VERTICAL,headerRow.getGravity()&android.view.Gravity.VERTICAL_GRAVITY_MASK);
        assertFalse(main.lunarText(LocalDate.of(2026,12,11),true).contains("冬"));
        assertTrue(main.lunarText(LocalDate.of(2026,12,11),true).contains("腊月"));
        assertEquals("星期四",weekLabel.getText().toString());
        assertEquals(android.view.Gravity.CENTER,weekLabel.getGravity());
        assertFalse("0 天".equals(main.nextHoliday(LocalDate.of(2026,1,1),"中国")[1]));
        assertEquals("43 天",main.nextHoliday(LocalDate.of(2026,1,3),"中国")[1]);
        String[] afterNewYear=main.nextHoliday(LocalDate.of(2027,1,1),"中国");
        assertEquals("春节",afterNewYear[0]);
        assertEquals("35 天",afterNewYear[1]);
        assertEquals("春节",main.nextHoliday(LocalDate.of(2027,1,2),"中国")[0]);
        android.widget.TextView upcomingTitle=(android.widget.TextView)upcoming.getChildAt(0);
        assertEquals("最近假期",upcomingTitle.getText().toString());
        assertEquals(0,upcomingTitle.getPaddingLeft());
        for(int i=1;i<upcoming.getChildCount();i++){
            android.widget.LinearLayout row=(android.widget.LinearLayout)upcoming.getChildAt(i);
            assertTrue(row.getPaddingLeft()>0);
            android.widget.TextView days=(android.widget.TextView)row.getChildAt(3);
            assertEquals("1 天",days.getText().toString());
            assertTrue(days.getTypeface()==null||!days.getTypeface().isBold());
        }
        main.chooseMonth();
        android.app.AlertDialog monthDlg=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        monthDlg.getButton(android.content.DialogInterface.BUTTON_NEUTRAL).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        android.app.AlertDialog dateDlg=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        android.widget.LinearLayout dateContainer=(android.widget.LinearLayout)org.robolectric.Shadows.shadowOf(dateDlg).getView();
        android.widget.LinearLayout wheels=(android.widget.LinearLayout)dateContainer.getChildAt(0);
        android.widget.NumberPicker y=(android.widget.NumberPicker)wheels.getChildAt(0);
        android.widget.NumberPicker m=(android.widget.NumberPicker)wheels.getChildAt(1);
        android.widget.NumberPicker d=(android.widget.NumberPicker)wheels.getChildAt(2);
        assertTrue(y.getDisplayedValues()[0].endsWith(" 年"));
        assertEquals("1 月",m.getDisplayedValues()[0]);
        assertEquals("1 日",d.getDisplayedValues()[0]);
        m.setValue(2);
        org.robolectric.Shadows.shadowOf(m).getOnValueChangeListener().onValueChange(m,12,2);
        assertEquals(28,d.getMaxValue());
        assertEquals("28 日",d.getDisplayedValues()[27]);
        m.setValue(3);
        org.robolectric.Shadows.shadowOf(m).getOnValueChangeListener().onValueChange(m,2,3);
        assertEquals(31,d.getMaxValue());
        assertEquals("31 日",d.getDisplayedValues()[30]);
        assertEquals(1,dateContainer.getChildCount());
        assertEquals("选择公历日期",org.robolectric.Shadows.shadowOf(dateDlg).getTitle().toString());
    }
    @Test public void stickyWeekRowAndCompactUpdateButton(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        android.view.View root=main.getWindow().getDecorView();
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(700,1073741824));
        root.layout(0,0,1080,700);
        android.widget.ScrollView scroll=(android.widget.ScrollView)main.page.getParent();
        android.widget.FrameLayout stage=(android.widget.FrameLayout)scroll.getParent();
        android.view.View pinned=stage.getChildAt(1);
        assertEquals(android.view.View.GONE,pinned.getVisibility());
        scroll.scrollTo(0,400);
        assertEquals(android.view.View.VISIBLE,pinned.getVisibility());
        main.openTab(4);
        android.widget.Button sync=(android.widget.Button)main.page.getChildAt(main.page.getChildCount()-1);
        assertEquals("更新假期",sync.getText().toString());
        assertEquals(-2,sync.getLayoutParams().width);
        assertTrue(((android.widget.LinearLayout.LayoutParams)sync.getLayoutParams()).topMargin>0);
    }
    @Test public void anniversariesAndIntervalAutoEnd(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        main.openTab(1);
        assertEquals("纪念",main.tabs[1]);
        android.widget.Button add=addButton(main);
        assertEquals("添加纪念日",add.getText().toString());
        add.performClick();
        android.app.AlertDialog dlg=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        android.widget.LinearLayout form=(android.widget.LinearLayout)org.robolectric.Shadows.shadowOf(dlg).getView();
        dlg.getButton(-1).performClick();
        assertTrue(dlg.isShowing());
        ((android.widget.EditText)form.getChildAt(0)).setText("妈妈生日");
        ((android.widget.LinearLayout)form.getChildAt(1)).getChildAt(2).performClick();
        ((android.widget.LinearLayout)form.getChildAt(2)).getChildAt(1).performClick();
        assertTrue(((android.widget.Button)form.getChildAt(3)).getText().toString().startsWith("农历  "));
        dlg.getButton(-1).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(1,main.loadEvents().size());
        assertEquals("2L",main.loadEvents().get(0)[0]);
        assertEquals("妈妈生日",main.loadEvents().get(0)[2]);
        android.widget.LinearLayout item=(android.widget.LinearLayout)main.page.getChildAt(1);
        assertTrue(item.getContentDescription().toString().contains("倒计时 农历 "));
        LocalDate today=LocalDate.of(2026,12,11),midAutumn1990=LocalDate.of(1990,10,3);
        assertEquals("距 37 岁生日 还有|278 天",String.join("|",Main.eventStatus(0,midAutumn1990,today,n->main.lunarYearsLater(midAutumn1990,n))));
        assertEquals(LocalDate.of(2024,3,10),main.lunarYearsLater(LocalDate.of(2023,3,22),1));
        assertNull(main.fromLunar(2024,1,true,1));
        LocalDate newYear1990=LocalDate.of(1990,1,27);
        assertEquals("距 37 岁生日 还有|57 天",String.join("|",Main.eventStatus(0,newYear1990,today,n->main.lunarYearsLater(newYear1990,n))));
        assertEquals("2026年腊月廿九",main.lunarText(LocalDate.of(2027,2,5),true));
        assertEquals("正月",main.lunarText(LocalDate.of(2027,2,6),false));
        item.performClick();
        android.app.AlertDialog edit=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        edit.getButton(android.content.DialogInterface.BUTTON_NEUTRAL).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(0,main.loadEvents().size());
        main.saveEvents(java.util.Arrays.asList(new String[]{"0L","1990-10-03","中秋生日"},new String[]{"2","2027-09-20","出发"}));
        java.util.Map<LocalDate,String> sept=main.eventsBetween(LocalDate.of(2027,8,29),LocalDate.of(2027,10,9));
        assertEquals("中秋生日",sept.get(LocalDate.of(2027,9,15)));
        assertEquals("出发",sept.get(LocalDate.of(2027,9,20)));
        assertEquals(2,sept.size());
        main.saveEvents(new java.util.ArrayList<>());
        main.openTab(2);
        android.widget.LinearLayout intervalInput=(android.widget.LinearLayout)main.page.getChildAt(1);
        intervalInput.getChildAt(1).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        android.app.AlertDialog startDlg=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        android.widget.LinearLayout startContainer=(android.widget.LinearLayout)org.robolectric.Shadows.shadowOf(startDlg).getView();
        android.widget.LinearLayout startWheels=(android.widget.LinearLayout)startContainer.getChildAt(0);
        ((android.widget.NumberPicker)startWheels.getChildAt(0)).setValue(2026);
        ((android.widget.NumberPicker)startWheels.getChildAt(1)).setValue(1);
        ((android.widget.NumberPicker)startWheels.getChildAt(2)).setValue(10);
        startDlg.getButton(-1).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(LocalDate.of(2026,1,10),main.start);
        assertEquals(LocalDate.of(2026,1,17),main.end);
        android.widget.LinearLayout intervalResult=(android.widget.LinearLayout)main.page.getChildAt(2);
        assertEquals("7 天",((android.widget.TextView)intervalResult.getChildAt(1)).getText().toString());
    }
    static android.widget.Button addButton(Main main){
        android.widget.LinearLayout root=(android.widget.LinearLayout)((android.view.View)main.page.getParent().getParent()).getParent();
        return (android.widget.Button)((android.widget.LinearLayout)root.getChildAt(1)).getChildAt(0);
    }
    static void touch(android.view.View v,int action,float y){
        android.view.MotionEvent ev=android.view.MotionEvent.obtain(0,0,action,10,y,0);v.dispatchTouchEvent(ev);ev.recycle();
    }
    @Test public void eventsDragReorderWithPinnedAddButton(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        main.saveEvents(new java.util.ArrayList<>(java.util.Arrays.asList(new String[]{"2","2027-01-01","A"},new String[]{"2","2027-01-02","B"},new String[]{"2","2027-01-03","C"})));
        main.openTab(1);
        android.view.View root=main.getWindow().getDecorView();
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(1600,1073741824));
        root.layout(0,0,1080,1600);
        android.widget.Button add=addButton(main);
        assertEquals("添加纪念日",add.getText().toString());
        assertFalse(add.getParent().getParent() instanceof android.widget.ScrollView);
        org.robolectric.shadows.ShadowLooper looper=org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper());
        android.view.View a=main.page.getChildAt(1),b=main.page.getChildAt(2),c=main.page.getChildAt(3);
        int step=a.getHeight()+main.dp(10);assertTrue(a.getHeight()>0);
        touch(a,0,100);a.performLongClick();
        touch(a,2,100+step*.4f);looper.idleFor(java.time.Duration.ofMillis(300));
        assertEquals(0f,b.getTranslationY(),0.1f);
        touch(a,2,100+step*.6f);looper.idleFor(java.time.Duration.ofMillis(300));
        assertEquals(-step,b.getTranslationY(),0.1f);
        assertEquals(0f,c.getTranslationY(),0.1f);
        touch(a,2,100+step*1.6f);looper.idleFor(java.time.Duration.ofMillis(300));
        assertEquals(-step,c.getTranslationY(),0.1f);
        touch(a,1,100+step*1.6f);looper.idleFor(java.time.Duration.ofMillis(500));
        assertEquals("B",main.loadEvents().get(0)[2]);
        assertEquals("C",main.loadEvents().get(1)[2]);
        assertEquals("A",main.loadEvents().get(2)[2]);
        assertTrue(main.page.getChildAt(1).performAccessibilityAction(Main.MOVE_DOWN,null));
        assertEquals("C",main.loadEvents().get(0)[2]);
    }
    @Test public void detailAndUpcomingColumnsAlign(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        main.selected=LocalDate.of(2026,12,25);
        main.show();
        int count=main.page.getChildCount();
        android.widget.LinearLayout detail=(android.widget.LinearLayout)main.page.getChildAt(count-2);
        android.widget.LinearLayout upcoming=(android.widget.LinearLayout)main.page.getChildAt(count-1);
        // detail rows and 最近假期 rows share one column layout: dot, country, name start at the same x
        android.view.View decor=main.getWindow().getDecorView();
        decor.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(4000,1073741824));decor.layout(0,0,1080,4000);
        android.widget.LinearLayout holidayRow=(android.widget.LinearLayout)detail.getChildAt(2),nextRow=(android.widget.LinearLayout)upcoming.getChildAt(1);
        for(int k=0;k<3;k++){int[] p=new int[2],q=new int[2];holidayRow.getChildAt(k).getLocationOnScreen(p);nextRow.getChildAt(k).getLocationOnScreen(q);assertEquals(p[0],q[0]);}
    }
    @Test public void fullBleedHeaderWithoutPaleOverscroll(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        assertEquals(0,main.page.getPaddingTop());
        android.view.View header=main.page.getChildAt(0);
        int tint=((android.graphics.drawable.ColorDrawable)header.getBackground()).getColor();
        assertEquals(main.tint,tint);
        assertEquals(tint,main.getWindow().getStatusBarColor());
        android.widget.ScrollView scroll=(android.widget.ScrollView)main.page.getParent();
        assertEquals(android.view.View.OVER_SCROLL_NEVER,scroll.getOverScrollMode());
        assertEquals(tint,((android.graphics.drawable.ColorDrawable)scroll.getBackground()).getColor());
        main.openTab(4);
        assertEquals(main.paper,main.getWindow().getStatusBarColor());
        for(int i=0;i<main.page.getChildCount();i++){android.view.View c=main.page.getChildAt(i);if(c instanceof android.widget.LinearLayout&&((android.widget.LinearLayout)c).getChildCount()>0&&((android.widget.LinearLayout)c).getChildAt(0) instanceof android.widget.TextView)assertNotEquals("配色",((android.widget.TextView)((android.widget.LinearLayout)c).getChildAt(0)).getText().toString());}
    }
    @Test public void anniversarySinceOnOwnLine(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        main.saveEvents(new java.util.ArrayList<>(java.util.Arrays.asList(new String[][]{{"1","2020-01-01","结婚"}})));
        main.openTab(1);
        android.widget.LinearLayout left=(android.widget.LinearLayout)((android.widget.LinearLayout)main.page.getChildAt(1)).getChildAt(0);
        String sub=((android.widget.TextView)left.getChildAt(1)).getText().toString();
        assertTrue(sub,sub.matches("纪念日 · 2020 年 1 月 1 日\\n已 \\d+ 天"));
    }
    @Test public void dateTapKeepsScrollAndHeaderGapIsTwelveDp(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        android.view.View root=main.getWindow().getDecorView();
        Runnable layout=()->{root.measure(android.view.View.MeasureSpec.makeMeasureSpec(1080,1073741824),android.view.View.MeasureSpec.makeMeasureSpec(400,1073741824));root.layout(0,0,1080,400);};
        layout.run();
        android.widget.TextView title=(android.widget.TextView)((android.view.ViewGroup)main.page.getChildAt(0)).getChildAt(0);
        assertEquals(main.dp(12),title.getPaddingBottom());
        assertEquals(main.page.getChildAt(0).getBottom(),title.getBottom());
        android.widget.ScrollView scroll=(android.widget.ScrollView)main.page.getParent();
        scroll.scrollTo(0,200);
        android.view.ViewGroup week2=(android.view.ViewGroup)((android.view.ViewGroup)main.grid).getChildAt(1);
        week2.getChildAt(3).performClick();
        layout.run();
        scroll=(android.widget.ScrollView)main.page.getParent();
        assertEquals(0,scroll.getScrollY());
        assertTrue(scroll.getViewTreeObserver().dispatchOnPreDraw()); // true = this frame is skipped and redrawn at the kept position
        assertEquals(200,scroll.getScrollY());
        main.openTab(2);layout.run();
        assertEquals(0,((android.widget.ScrollView)main.page.getParent()).getScrollY());
    }
    static android.view.View cellOf(Main main,LocalDate d){
        LocalDate first=main.selected.withDayOfMonth(1);int i=(int)java.time.temporal.ChronoUnit.DAYS.between(first.minusDays(first.getDayOfWeek().getValue()%7),d);
        return ((android.view.ViewGroup)((android.view.ViewGroup)main.grid).getChildAt(i/7)).getChildAt(i%7);
    }
    @Test public void todayAndSelectionShareSmallRadius(){
        Main main=Robolectric.buildActivity(Main.class).setup().get();
        LocalDate today=LocalDate.now();
        android.graphics.drawable.GradientDrawable bg=(android.graphics.drawable.GradientDrawable)cellOf(main,today).getBackground();
        assertEquals(main.dp(6),bg.getCornerRadius(),0.1f);
        LocalDate other=today.getDayOfMonth()==1?today.plusDays(1):today.minusDays(1);
        cellOf(main,other).performClick();
        assertEquals(main.dp(6),((android.graphics.drawable.GradientDrawable)cellOf(main,other).getBackground()).getCornerRadius(),0.1f);
        assertEquals(main.dp(6),((android.graphics.drawable.GradientDrawable)cellOf(main,today).getBackground()).getCornerRadius(),0.1f);
    }
}
