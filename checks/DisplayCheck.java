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
        android.widget.LinearLayout wheels=(android.widget.LinearLayout)org.robolectric.Shadows.shadowOf(picker).getView();
        android.widget.NumberPicker months=(android.widget.NumberPicker)wheels.getChildAt(1);
        assertEquals("1 月",months.getDisplayedValues()[0]);
        months.setValue(2);
        picker.getButton(-1).performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(LocalDate.of(2027,2,28),main.selected);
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
    }}