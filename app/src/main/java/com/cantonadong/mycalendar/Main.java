package com.cantonadong.mycalendar;
import android.app.*;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

public class Main extends Activity {
    LocalDate selected=LocalDate.now(),start,end;
    Holidays holidays;
    boolean updating;
    void refreshHolidays(){refreshHolidays(true);}
    // manual=false: silent weekly auto update on launch
    void refreshHolidays(boolean manual){
        if(updating)return;
        updating=true;
        if(manual)Toast.makeText(this,"正在更新 2026–2027 年假期",Toast.LENGTH_SHORT).show();
        new Thread(()->{
            try{
                Holidays updated=HolidayFeed.refresh(this);
                runOnUiThread(()->{updating=false;holidays=updated;if(!isDestroyed()){if(tool==0){catchUp();show();}if(manual)Toast.makeText(this,"三国假期已更新",Toast.LENGTH_SHORT).show();}});
            }catch(Exception e){runOnUiThread(()->{updating=false;if(manual&&!isDestroyed())Toast.makeText(this,"更新失败，继续使用已保存的假期",Toast.LENGTH_LONG).show();});}
        }).start();
    }
    final String[] months="正 二 三 四 五 六 七 八 九 十 腊 腊".split(" ");
    final String digits="十一二三四五六七八九";
    final int ink=0xff17201f,red=0xffb03a32;
    final int green=0xff186457,tint=0xffdeebe4,soft=0xffedf3ee,selectedBg=0xffd4ebe2,panelBg=0xffe7f1ea,activeNav=0xffdbece1,muted=0xff596b62,paper=0xfff5f7f3,ripple=0x30186457;
    LinearLayout page; int tool; boolean backwards; String count="7"; float downX,downY; View grid;
    int dp(int x){return Math.round(getResources().getDisplayMetrics().density*x);}
    public void onCreate(Bundle s){super.onCreate(s);holidays=HolidayFeed.load(this);if(s!=null){selected=LocalDate.parse(s.getString("date"));tool=s.getInt("tool");start=LocalDate.parse(s.getString("start"));end=LocalDate.parse(s.getString("end"));count=s.getString("count");backwards=s.getBoolean("back");shownDay=LocalDate.parse(s.getString("shown",LocalDate.now().toString()));catchUp();}getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);show();
        if(System.currentTimeMillis()-getSharedPreferences("holidays",0).getLong("updated",0)>7*86400000L)refreshHolidays(false);}
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("date",selected.toString());b.putInt("tool",tool);b.putString("start",(start==null?selected:start).toString());b.putString("end",(end==null?selected:end).toString());b.putString("count",count);b.putBoolean("back",backwards);if(shownDay!=null)b.putString("shown",shownDay.toString());}
    String solarText(LocalDate d){return d.getYear()+" 年 "+d.getMonthValue()+" 月 "+d.getDayOfMonth()+" 日";}
    String lunarDayName(int day){return day==10?"初十":day==20?"二十":day==30?"三十":(day<10?"初":day<20?"十":"廿")+digits.charAt(day%10);}
    String lunarText(LocalDate d,boolean full){
        int[] l=Lunar.of(d);if(l==null)return "";
        String month=(l[3]==1?"闰":"")+months[l[1]]+"月",name=lunarDayName(l[2]);
        return full?l[0]+"年"+month+name:l[2]==1?month:name;
    }
    /** 传统节日 and 节气 of the day joined by " · " (festival first), or "" on an ordinary day. */
    static String lunarNote(LocalDate d){
        String festival=Lunar.festival(d),term=Lunar.term(d);
        return festival==null?term==null?"":term:term==null?festival:festival+" · "+term;
    }
    /** Second line of a day cell: 传统节日, else 节气, else the 农历 day. */
    String cellLunar(LocalDate d){String note=lunarNote(d);return note.isEmpty()?lunarText(d,false):note.split(" · ")[0];}
    TextView label(LinearLayout p,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(17);p.addView(t);return t;}
    void shape(View v,int color,int radius,boolean outline){GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(radius));if(outline)bg.setStroke(dp(1),green);v.setBackground(bg);}
    LinearLayout box(LinearLayout parent,boolean horizontal){LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);parent.addView(l);return l;}
    void weight(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
    void action(LinearLayout p,String name,Runnable run){Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);b.setText(name);b.setTextSize(16);b.setMinWidth(0);b.setMinimumWidth(0);b.setTextColor(green);b.setMinHeight(dp(48));android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setCornerRadius(dp(12));bg.setColor(soft);b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(ripple),bg,null));p.addView(b);LinearLayout.LayoutParams lp=p.getOrientation()==0?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(2),dp(3),dp(2),dp(3));b.setLayoutParams(lp);b.setOnClickListener(v->run.run());}
    void setValues(NumberPicker wheel,String[] values){
        wheel.setDisplayedValues(null);
        wheel.setDisplayedValues(values);
    }
    void setUnits(NumberPicker wheel,String unit){
        int min=wheel.getMinValue(),max=wheel.getMaxValue();
        String[] values=new String[max-min+1];
        for(int i=0;i<values.length;i++)values[i]=(min+i)+unit;
        setValues(wheel,values);
    }
    LinearLayout pickerContainer(LinearLayout wheels){
        LinearLayout container=new LinearLayout(this);container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(12),dp(8),dp(12),0);container.addView(wheels);return container;
    }
    Button addTodayShortcut(LinearLayout container){
        Button todayBtn=new Button(this,null,android.R.attr.borderlessButtonStyle);
        todayBtn.setText("今日 · "+solarText(LocalDate.now()));
        todayBtn.setTextSize(14);todayBtn.setTextColor(green);todayBtn.setMinHeight(dp(40));todayBtn.setPadding(dp(18),0,dp(18),0);
        GradientDrawable bg=new GradientDrawable();bg.setCornerRadius(dp(20));bg.setColor(soft);
        todayBtn.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(ripple),bg,null));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.gravity=Gravity.CENTER_HORIZONTAL;lp.topMargin=dp(10);
        container.addView(todayBtn,lp);return todayBtn;
    }
    void pick(LocalDate initial,Consumer<LocalDate> apply){pick(initial,apply,true);}
    void pick(LocalDate initial,Consumer<LocalDate> apply,boolean today){
        LinearLayout wheels=new LinearLayout(this);wheels.setGravity(Gravity.CENTER);
        NumberPicker year=number(wheels,Math.min(1900,initial.getYear()),Math.max(2100,initial.getYear()),initial.getYear());
        NumberPicker month=number(wheels,1,12,initial.getMonthValue());
        NumberPicker day=number(wheels,1,initial.lengthOfMonth(),initial.getDayOfMonth());
        setUnits(year," 年");setUnits(month," 月");setUnits(day," 日");
        year.setContentDescription("年");month.setContentDescription("月");day.setContentDescription("日");
        NumberPicker.OnValueChangeListener changed=(picker,oldValue,newValue)->{
            int maximum=YearMonth.of(year.getValue(),month.getValue()).lengthOfMonth();
            int previous=day.getValue();
            day.setDisplayedValues(null);
            day.setMaxValue(maximum);
            day.setValue(Math.min(previous,maximum));
            setUnits(day," 日");
            picker.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        };
        year.setOnValueChangedListener(changed);month.setOnValueChangedListener(changed);
        LinearLayout container=pickerContainer(wheels);Button todayBtn=today?addTodayShortcut(container):null;
        AlertDialog dlg=new AlertDialog.Builder(this).setTitle("选择公历日期").setView(container)
            .setNegativeButton("取消",null).setPositiveButton("确定",(dialog,which)->{
                apply.accept(LocalDate.of(year.getValue(),month.getValue(),day.getValue()));show();
            }).show();
        if(todayBtn!=null)todayBtn.setOnClickListener(v->{apply.accept(LocalDate.now());dlg.dismiss();show();});
    }    String[] titles={"月历","纪念日","日期间隔","日期加减"};
    final String[] countries={"中国","新西兰","美国"};
    final int[] accents={red,0xff238351,0xff276cba};
    boolean enabled(String country){
        return getSharedPreferences("display",0).getBoolean(country,true);
    }
    String visible(LocalDate date){
        HolidayFeed.ensureArchive(holidays,date.getYear());
        String all=holidays.names.get(date);
        if(all==null)return null;
        java.util.StringJoiner result=new java.util.StringJoiner("\n");
        for(String line:all.split("\n"))if(enabled(line.substring(0,line.indexOf(" · "))))result.add(line);
        return result.length()==0?null:result.toString();
    }
    boolean workDay(LocalDate date){HolidayFeed.ensureArchive(holidays,date.getYear());return holidays.work.contains(date)&&enabled("中国");}
    boolean restDay(LocalDate date){
        return restDay(date,visible(date));
    }
    boolean restDay(LocalDate date,String holiday){
        return holiday!=null||(date.getDayOfWeek().getValue()>=6&&!workDay(date));
    }
    String[] nextHoliday(LocalDate from,String country){
        LocalDate next=null;
        String prefix=country+" · ";
        // skip the rest of the holiday the selected date is already in (e.g. 1 月 1 日 → 不再显示 1 月 2 日的元旦)
        LocalDate runEnd=from;
        java.util.Set<String> current=holidayNames(from,prefix);
        while(!current.isEmpty()){
            java.util.Set<String> following=holidayNames(runEnd.plusDays(1),prefix);
            following.retainAll(current);
            if(following.isEmpty())break;
            runEnd=runEnd.plusDays(1);current=following;
        }
        boolean china=country.equals("中国");
        LocalDate after=runEnd.plusDays(1);
        int first=Math.max(after.getYear(),china?2007:1926);
        for(int decade=first/10;decade<=(china?202:210)&&next==null;decade++){
            HolidayFeed.ensureArchive(holidays,decade*10);
            LocalDate lower=LocalDate.of(decade*10,1,1);
            for(java.util.Map.Entry<LocalDate,String> item:holidays.names.tailMap(after.isAfter(lower)?after:lower,true).entrySet()){
                if(item.getKey().getYear()/10!=decade)break;
                if(item.getValue().contains(prefix)){next=item.getKey();break;}
            }
        }
        if(next==null)return new String[]{"暂无后续假期资料",""};
        java.util.StringJoiner names=new java.util.StringJoiner("、");
        for(String line:holidays.names.get(next).split("\n"))if(line.startsWith(prefix))names.add(line.substring(prefix.length()));
        return new String[]{names.toString(),ChronoUnit.DAYS.between(from,next)+" 天"};
    }
    java.util.Set<String> holidayNames(LocalDate date,String prefix){
        java.util.Set<String> result=new java.util.HashSet<>();
        HolidayFeed.ensureArchive(holidays,date.getYear());
        String all=holidays.names.get(date);
        if(all!=null)for(String line:all.split("\n"))if(line.startsWith(prefix))result.add(line.substring(prefix.length()));
        return result;
    }
    void chooseMonth(){
        LinearLayout wheels=new LinearLayout(this);wheels.setGravity(Gravity.CENTER);
        NumberPicker year=number(wheels,Math.min(1900,selected.getYear()),Math.max(2100,selected.getYear()),selected.getYear());
        NumberPicker month=number(wheels,1,12,selected.getMonthValue());
        setUnits(year," 年");
        setUnits(month," 月");
        year.setContentDescription("年份");month.setContentDescription("月份");
        for(NumberPicker wheel:new NumberPicker[]{year,month}){
            wheel.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
            wheel.setOnValueChangedListener((picker,oldValue,newValue)->picker.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK));
        }
        LinearLayout container=pickerContainer(wheels);Button todayBtn=addTodayShortcut(container);
        AlertDialog dlg=new AlertDialog.Builder(this).setTitle("选择年月").setView(container).setNeutralButton("指定日期",(dialog,which)->pick(selected,d->selected=d,false))
            .setNegativeButton("取消",null).setPositiveButton("确定",(dialog,which)->{
                YearMonth target=YearMonth.of(year.getValue(),month.getValue());
                selected=target.atDay(Math.min(selected.getDayOfMonth(),target.lengthOfMonth()));show();
            }).show();
        todayBtn.setOnClickListener(v->{selected=LocalDate.now();dlg.dismiss();show();});
    }
    LinearLayout weekRow(LinearLayout parent){
        LinearLayout row=box(parent,true);row.setBackgroundColor(tint);
        for(char c:"日一二三四五六".toCharArray()){TextView t=label(row,""+c,14,(c=='日'||c=='六')?red:green);weight(t);t.setMinHeight(dp(38));}
        return row;
    }
    final java.util.Map<String,Integer> icons=new java.util.HashMap<>();
    int icon(String name){return icons.computeIfAbsent(name,n->getResources().getIdentifier("ic_"+n,"drawable",getPackageName()));}
    LinearLayout card(LinearLayout parent){
        LinearLayout panel=box(parent,false);shape(panel,0xffffffff,18,false);
        panel.setPadding(dp(16),dp(12),dp(16),dp(12));return panel;
    }
    void section(LinearLayout parent,String text){
        TextView title=label(parent,text,16,ink);title.setGravity(Gravity.START);title.setTypeface(null,Typeface.BOLD);
        title.setPadding(0,dp(4),0,dp(8));
    }
    void compactAction(String name,String glyph,Runnable run){compactAction(page,name,glyph,run);}
    void compactAction(LinearLayout parent,String name,String glyph,Runnable run){
        action(parent,name,run);
        Button b=(Button)parent.getChildAt(parent.getChildCount()-1);
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(icon(glyph),0,0,0);b.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(green));b.setCompoundDrawablePadding(dp(8));b.setPadding(dp(20),0,dp(20),0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.gravity=Gravity.CENTER_HORIZONTAL;lp.topMargin=dp(16);b.setLayoutParams(lp);
    }
    void settings(){
        heading("设置");
        LinearLayout panel=card(page);section(panel,"显示公共假期");
        for(int i=0;i<countries.length;i++){
            String country=countries[i];LinearLayout row=box(panel,true);row.setGravity(Gravity.CENTER_VERTICAL);
            View dot=new View(this);shape(dot,marker[i],5,false);row.addView(dot,new LinearLayout.LayoutParams(dp(10),dp(10)));
            Switch sw=new Switch(this);sw.setText(country);sw.setTextColor(ink);sw.setPadding(dp(12),0,0,0);sw.setTextSize(16);sw.setMinHeight(dp(52));sw.setChecked(enabled(country));row.addView(sw,new LinearLayout.LayoutParams(-1,-2));
            sw.setOnCheckedChangeListener((v,on)->getSharedPreferences("display",0).edit().putBoolean(country,on).apply());
        }
        compactAction("更新假期","refresh_cw",this::refreshHolidays);
    }
    final int[] marker={0xffcf7168,0xff82d85b,0xff73adff};
    final String[] tabIcons={"calendar_days","heart","ruler","calculator","settings"};
    final String[] tabs={"月历","纪念","间隔","加减","设置"};
    void openTab(int target){
        if(target==tool)return;
        if(target>0&&target<4){start=LocalDate.now();end=start.plusDays(7);count="7";backwards=false;}
        tool=target;show();
    }
    void navIcon(LinearLayout menu,int index){
        boolean active=index==tool;
        LinearLayout button=box(menu,false);button.setGravity(Gravity.CENTER);weight(button);button.setMinimumHeight(dp(54));
        if(active)shape(button,activeNav,14,false);
        ImageView glyph=new ImageView(this);glyph.setImageResource(icon(tabIcons[index]));glyph.setColorFilter(active?green:muted);button.addView(glyph,new LinearLayout.LayoutParams(dp(22),dp(22)));
        label(button,tabs[index],12,active?green:ink);button.setSelected(active);
        button.setContentDescription(index>0&&index<4?titles[index]:tabs[index]);button.setOnClickListener(v->openTab(index));
    }
    void monthHeader(){
        // one horizontal row, baseline-aligned: [left label | title | chevron ... 今天]. The two sides share the leftover
        // width equally, so the title stays centered and nothing beside it moves when the month name gets wider or narrower
        LinearLayout bar=new LinearLayout(this);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setBaselineAligned(true);bar.setBackgroundColor(tint);page.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        // left side: how far the selected day is from today (empty when today is selected)
        TextView gap=new TextView(this);jump=gap;gap.setTextSize(15);gap.setTextColor(green);gap.setTypeface(null,Typeface.BOLD);gap.setSingleLine();
        gap.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);gap.setIncludeFontPadding(false);gap.setPadding(dp(18),0,dp(4),0);
        gap.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP); // long gaps shrink instead of clipping
        bar.addView(gap,new LinearLayout.LayoutParams(dp(32),dp(24),1)); // 32dp head start = the chevron's width, so the title stays centered
        TextView title=new TextView(this);title.setText(selected.getYear()+" 年 "+selected.getMonthValue()+" 月");
        title.setTextSize(23);title.setTextColor(ink);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);title.setSingleLine();
        // 12dp above and below the text: the same gap the page uses between its other blocks
        title.setIncludeFontPadding(false);title.setPadding(0,dp(12),0,dp(12));
        bar.addView(title,new LinearLayout.LayoutParams(-2,-2));title.setOnClickListener(v->chooseMonth());
        // the chevron glyph has 6dp of empty space on its left, which is the gap to the title; centered on the title's height
        ImageView down=new ImageView(this);down.setImageResource(icon("chevron_down"));down.setColorFilter(green);down.setContentDescription("选择年月");down.setPadding(0,dp(4),dp(8),dp(4));
        LinearLayout.LayoutParams beside=new LinearLayout.LayoutParams(dp(32),dp(32));beside.gravity=Gravity.CENTER_VERTICAL;bar.addView(down,beside);down.setOnClickListener(v->chooseMonth());
        LinearLayout side=new LinearLayout(this);side.setOrientation(LinearLayout.HORIZONTAL);side.setGravity(Gravity.END);bar.addView(side,new LinearLayout.LayoutParams(0,-2,1));
        // right side: always "今天"; a tap jumps back to today
        TextView today=new TextView(this);today.setText("今天");today.setTextSize(15);today.setTextColor(green);today.setTypeface(null,Typeface.BOLD);today.setSingleLine();
        today.setGravity(Gravity.CENTER);today.setIncludeFontPadding(false);today.setPadding(dp(14),dp(14),dp(14),dp(14));today.setContentDescription("回到今天");today.setTooltipText("回到今天");
        android.util.TypedValue ripple=new android.util.TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackground,ripple,true);today.setBackgroundResource(ripple.resourceId);
        LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(-2,-2);right.setMarginEnd(dp(4));side.addView(today,right);
        side.setBaselineAlignedChildIndex(0); // the row lines this group up by 今天's baseline
        today.setOnClickListener(v->{selected=LocalDate.now();show();});
        updateJump();
    }
    TextView jump;
    static String gapText(LocalDate from,LocalDate to){
        long d=ChronoUnit.DAYS.between(from,to);
        return d==0?"":d>0?d+" 天后":-d+" 天前";
    }
    void updateJump(){
        if(jump==null)return;String t=gapText(LocalDate.now(),selected);jump.setText(t);jump.setContentDescription(t.isEmpty()?null:"距今天 "+t);
    }
    int shownTool=-1;LocalDate shownDay;
    /** On a later day the selection moves along if it was still on the old today. */
    void catchUp(){LocalDate now=LocalDate.now();if(!now.equals(shownDay)&&selected.equals(shownDay))selected=now;}
    void refreshDay(){
        if(LocalDate.now().equals(shownDay))return;
        catchUp();if(tool<2)show();
    }
    /** Midnight or a changed clock while the app stays in front. */
    final android.content.BroadcastReceiver dayChange=new android.content.BroadcastReceiver(){
        public void onReceive(android.content.Context c,android.content.Intent i){refreshDay();}
    };
    protected void onResume(){
        super.onResume();refreshDay();
        android.content.IntentFilter filter=new android.content.IntentFilter(android.content.Intent.ACTION_DATE_CHANGED);
        filter.addAction(android.content.Intent.ACTION_TIME_CHANGED);filter.addAction(android.content.Intent.ACTION_TIMEZONE_CHANGED);registerReceiver(dayChange,filter);
    }
    protected void onPause(){super.onPause();unregisterReceiver(dayChange);}
    void show(){
        // a date tap or month change rebuilds the screen: keep the scroll position (same tab only) so nothing jumps
        int keepY=page!=null&&shownTool==tool?((ScrollView)page.getParent()).getScrollY():0;shownTool=tool;shownDay=LocalDate.now();
        grid=null;ScrollView scroll=new ScrollView(this);
        if(keepY>0)scroll.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
            public boolean onPreDraw(){scroll.getViewTreeObserver().removeOnPreDrawListener(this);scroll.scrollTo(0,keepY);return false;} // skip the frame drawn at the top
        });scroll.setBackgroundColor(paper);page=new LinearLayout(this);page.setOrientation(1);getWindow().setStatusBarColor(tool==0?tint:paper);page.setPadding(tool==0?0:dp(18),tool==0?0:dp(12),tool==0?0:dp(18),dp(20));scroll.addView(page);
        // calendar tab: no pull-past-top bounce, and the header tint sits behind the page, so the full-bleed header never shows a pale gap
        if(tool==0){scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);scroll.setBackgroundColor(tint);scroll.setFillViewport(true);page.setBackgroundColor(paper);}
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);FrameLayout stage=new FrameLayout(this);stage.addView(scroll);root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        LinearLayout menu=box(root,true);menu.setBackgroundColor(paper);menu.setPadding(dp(4),dp(4),dp(4),dp(4));
        
        for(int i=0;i<tabs.length;i++)navIcon(menu,i);
        if(tool==4){settings();return;}
        if(tool==1){
            heading(titles[1]);events();
            // add button lives outside the ScrollView, so it stays pinned above the tab bar
            LinearLayout bar=new LinearLayout(this);bar.setOrientation(LinearLayout.VERTICAL);bar.setBackgroundColor(paper);bar.setPadding(0,0,0,dp(8));
            compactAction(bar,"添加纪念日","plus",()->editEvent(-1));root.addView(bar,1,new LinearLayout.LayoutParams(-1,-2));
            return;
        }
        if(tool!=0){heading(titles[tool]);tools();return;}
        monthHeader();
        LinearLayout calendar=box(page,false);calendar.setBackgroundColor(0xffffffff);LinearLayout row=weekRow(calendar);
        // pinned copy of the weekday row, shown once the real one scrolls under the top edge
        LinearLayout pinned=weekRow(new LinearLayout(this));((ViewGroup)pinned.getParent()).removeView(pinned);pinned.setVisibility(View.GONE);pinned.setElevation(dp(2));stage.addView(pinned,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        scroll.setOnScrollChangeListener((v,x,y,ox,oy)->pinned.setVisibility(y>calendar.getTop()?View.VISIBLE:View.GONE));
        LinearLayout days=box(calendar,false);grid=days;LocalDate first=selected.withDayOfMonth(1);int offset=first.getDayOfWeek().getValue()%7;
        java.util.Map<LocalDate,String> marked=eventsBetween(first.minusDays(offset),first.plusDays(41-offset));
        LocalDate today=LocalDate.now();
        int detailIndex=page.getChildCount();
        for(int i=0;i<42;i++){
            if(i%7==0)row=box(days,true);
            LocalDate d=first.plusDays(i-offset);LinearLayout cell=box(row,false);weight(cell);cell.setGravity(17);cell.setMinimumHeight(dp(49));String h=visible(d);
            boolean isSel=d.equals(selected),isToday=d.equals(today);
            if(isSel||isToday)shape(cell,isSel?selectedBg:0xffffffff,6,isToday); // today outline and selection share one small corner radius
            int color=restDay(d,h)?red:ink;FrameLayout dayHead=new FrameLayout(this);cell.addView(dayHead,new LinearLayout.LayoutParams(-1,-2));
            TextView number=new TextView(this);number.setTextSize(18);number.setTextColor(color);number.setGravity(17);number.setText(""+d.getDayOfMonth());dayHead.addView(number);
            String ev=marked.get(d);
            if(ev!=null){View dot=new View(this);shape(dot,eventColor,5,false);FrameLayout.LayoutParams at=new FrameLayout.LayoutParams(dp(8),dp(8),Gravity.TOP|Gravity.LEFT);at.setMargins(dp(3),dp(2),0,0);dayHead.addView(dot,at);}
            if(h!=null){
                LinearLayout badges=new LinearLayout(this);badges.setOrientation(1);dayHead.addView(badges,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT));
                for(int j=1;j<3;j++)if(h.contains(countries[j]+" · ")){
                    View dot=new View(this);shape(dot,marker[j],5,false);LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(8),dp(8));size.setMargins(0,dp(2),dp(2),0);badges.addView(dot,size);
                }
            }TextView sub=label(cell,h!=null?h.split(" · ")[1].split("\n")[0]:ev!=null?ev.split("\n")[0]:workDay(d)?"班":cellLunar(d),11,color==red?red:h==null&&ev!=null?eventColor:green);sub.setSingleLine();sub.setEllipsize(android.text.TextUtils.TruncateAt.END);if(d.getMonth()!=selected.getMonth()){cell.setAlpha(.47f);cell.forceHasOverlappingRendering(isToday);} // only the 今天 box has something under the text: otherwise fade without an extra buffer
            cell.setContentDescription(solarText(d)+" "+lunarText(d,true)+" "+lunarNote(d)+" "+(h==null?"":h)+(ev==null?"":" 纪念日 "+ev));
            cell.setOnClickListener(v->{
                LocalDate previous=selected;
                selected=d;
                if(d.getMonth()!=previous.getMonth()||!today.equals(LocalDate.now())){show();return;}
                if(d.equals(previous))return;
                int index=offset+previous.getDayOfMonth()-1;
                View old=((ViewGroup)days.getChildAt(index/7)).getChildAt(index%7);
                if(previous.equals(today))shape(old,0xffffffff,6,true);
                else old.setBackground(null);
                shape(cell,selectedBg,6,isToday);updateJump();
                page.removeViews(detailIndex,page.getChildCount()-detailIndex);
                showDetails(marked.get(d));
            });
        }

        showDetails(marked.get(selected));
    }
    void showDetails(String mine){
        LinearLayout detail=card(page);
        LinearLayout.LayoutParams detailInset=new LinearLayout.LayoutParams(-1,-2);detailInset.setMargins(dp(14),dp(12),dp(14),0);detail.setLayoutParams(detailInset);
        detail.setPadding(dp(16),dp(14),dp(16),dp(14));
        // weekday on the right, centered on the midline between the 公历 and 农历 lines
        LinearLayout headerRow=box(detail,true);headerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout dates=box(headerRow,false);weight(dates);
        TextView dateTitle=label(dates,solarText(selected),18,ink);dateTitle.setTypeface(null,Typeface.BOLD);dateTitle.setGravity(Gravity.START);
        String note=lunarNote(selected);
        TextView lunarLabel=label(dates,"农历 "+lunarText(selected,true)+(note.isEmpty()?"":" · "+note),14,green);lunarLabel.setGravity(Gravity.START);lunarLabel.setPadding(0,dp(4),0,0);
        String weekday="星期"+"日一二三四五六".charAt(selected.getDayOfWeek().getValue()%7);
        String details=visible(selected);
        boolean rest=restDay(selected,details);
        TextView weekLabel=label(headerRow,weekday,15,rest?red:green);
        shape(weekLabel,rest?0xfffbeeed:soft,10,false);
        weekLabel.setPadding(dp(12),dp(4),dp(12),dp(4));
        boolean work=workDay(selected);
        int year=selected.getYear();
        java.util.List<String> notices=new java.util.ArrayList<>();
        if(year<1926||year>2100)notices.add("该年假期资料未收录");
        else{
            if(enabled("中国")&&(year<2007||year>2027))notices.add("该年中国放假调休安排未收录");
            if(year>2027&&(enabled("美国")||enabled("新西兰")))notices.add("未来假期按现行规则推算"+(enabled("新西兰")&&year>2052?"，不含毛利新年":""));
        }
        if(details!=null||mine!=null||work||!notices.isEmpty()){
            View divider=new View(this);divider.setBackgroundColor(panelBg);
            LinearLayout.LayoutParams divLp=new LinearLayout.LayoutParams(-1,dp(1));divLp.setMargins(0,dp(10),0,dp(8));detail.addView(divider,divLp);
        }
        if(details!=null)for(String line:details.split("\n")){
            int idx=-1;
            for(int i=0;i<countries.length;i++)if(line.startsWith(countries[i]+" · ")){idx=i;break;}
            if(idx>=0)detailRow(detail,marker[idx],accents[idx],countries[idx],line.substring(countries[idx].length()+3));
            else detailRow(detail,red,red,null,line);
        }
        if(mine!=null)for(String line:mine.split("\n"))detailRow(detail,eventColor,eventColor,"纪念",line);
        if(work)detailRow(detail,0xff8b9b93,muted,"中国","调休上班");
        for(String tipText:notices){
            TextView tip=label(detail,tipText,13,muted);tip.setGravity(Gravity.START);tip.setPadding(0,dp(4),0,0);
        }
        if(!enabled("中国")&&!enabled("新西兰")&&!enabled("美国"))return;
        LinearLayout upcoming=card(page);
        LinearLayout.LayoutParams inset=new LinearLayout.LayoutParams(-1,-2);inset.setMargins(dp(14),dp(12),dp(14),0);upcoming.setLayoutParams(inset);
        section(upcoming,"最近假期");
        for(int i=0;i<countries.length;i++){
            if(!enabled(countries[i]))continue;
            String[] info=nextHoliday(selected,countries[i]);
            LinearLayout line=detailRow(upcoming,marker[i],accents[i],countries[i],info[0]);line.setMinimumHeight(dp(40));
            TextView daysLeft=label(line,info[1],15,green);daysLeft.setGravity(Gravity.END);daysLeft.setMinWidth(dp(56));
        }    }
    /** One row layout for both the date detail and 最近假期, so dot, country and name columns line up. */
    LinearLayout detailRow(LinearLayout parent,int dotColor,int countryColor,String country,String text){
        LinearLayout row=box(parent,true);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(3),0,dp(3));
        View dot=new View(this);shape(dot,dotColor,4,false);
        LinearLayout.LayoutParams dotLp=new LinearLayout.LayoutParams(dp(8),dp(8));dotLp.setMarginEnd(dp(10));row.addView(dot,dotLp);
        TextView tag=label(row,country==null?"":country,15,countryColor);tag.setGravity(Gravity.START);tag.setLayoutParams(new LinearLayout.LayoutParams(dp(58),-2));
        TextView title=label(row,text,15,ink);weight(title);title.setGravity(Gravity.START);
        return row;
    }
    void heading(String s){TextView t=label(page,s,22,ink);t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(14),0,dp(8));}
    void move(int n){move(n,false);}
    void move(int n,boolean vertical){
        selected=selected.plusMonths(n);show();
        if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
        if(vertical)grid.setTranslationY(n*dp(48));else grid.setTranslationX(n*dp(48));
        grid.setAlpha(.45f);grid.animate().translationX(0).translationY(0).alpha(1).setDuration(210).setInterpolator(new android.view.animation.DecelerateInterpolator()).withLayer().start();
    }
    boolean tracking,swiped;
    public boolean dispatchTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            swiped=false;
            android.graphics.Rect bounds=new android.graphics.Rect();
            tracking=grid!=null&&grid.getGlobalVisibleRect(bounds)&&bounds.contains((int)event.getRawX(),(int)event.getRawY());
            downX=event.getRawX();downY=event.getRawY();
            boolean handled=super.dispatchTouchEvent(event);
            if(tracking)grid.getParent().requestDisallowInterceptTouchEvent(true);
            return handled;
        }
        if(swiped)return true;
        if(tracking&&action==MotionEvent.ACTION_MOVE){
            float x=event.getRawX()-downX,y=event.getRawY()-downY;
            if(Math.max(Math.abs(x),Math.abs(y))>dp(42)){
                tracking=false;swiped=true;
                MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);cancel.recycle();
                boolean vertical=Math.abs(y)>Math.abs(x);move((vertical?y:x)<0?1:-1,vertical);return true;
            }
        }
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)tracking=false;
        return super.dispatchTouchEvent(event);
    }
    LinearLayout resultPanel(String title){
        LinearLayout panel=card(page);
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);params.topMargin=dp(16);panel.setLayoutParams(params);
        shape(panel,panelBg,18,false);section(panel,title);return panel;
    }    void modeTab(LinearLayout switcher,String title,boolean active,Runnable onSelect){
        TextView tab=label(switcher,title,15,active?green:muted);
        weight(tab);tab.setMinHeight(dp(42));
        if(active){shape(tab,0xffffffff,10,false);tab.setTypeface(null,Typeface.BOLD);}
        tab.setOnClickListener(v->onSelect.run());
    }
    void tools(){
        LinearLayout panel=card(page);panel.setFocusableInTouchMode(true);
        section(panel,tool==2?"起止日期":"推算条件");
        if(tool==2){
            action(panel,"开始  "+solarText(start),()->pick(start,d->{start=d;end=d.plusDays(7);}));
            action(panel,"结束  "+solarText(end),()->pick(end,d->end=d));
            label(resultPanel("日期间隔"),interval(start,end),21,green);
            return;
        }
        action(panel,"公历  "+solarText(start),()->pick(start,d->start=d));
        EditText input=new EditText(this);input.setSingleLine();input.setInputType(2);input.setHint("输入天数");input.setContentDescription("天数");input.setSelectAllOnFocus(true);input.setGravity(Gravity.CENTER);input.setTextSize(18);input.setMinHeight(dp(48));input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);input.setText(count);panel.addView(input);
        RadioGroup direction=new RadioGroup(this);direction.setOrientation(0);direction.setGravity(Gravity.CENTER);panel.addView(direction);
        RadioButton forward=new RadioButton(this),back=new RadioButton(this);forward.setId(View.generateViewId());back.setId(View.generateViewId());forward.setText("向后加");back.setText("向前减");direction.addView(forward);direction.addView(back);for(RadioButton option:new RadioButton[]{forward,back}){option.setTextSize(16);option.setMinHeight(dp(48));}direction.check(backwards?back.getId():forward.getId());
        TextView result=label(resultPanel("推算结果"),"",21,green);result.setPadding(0,dp(12),0,dp(8));result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);Runnable update=()->{count=input.getText().toString();backwards=back.isChecked();try{long n=Long.parseLong(count);LocalDate d=start.plusDays(backwards?-n:n);if(d.getYear()<1900||d.getYear()>2100)throw new ArithmeticException();result.setText(solarText(d)+"\n农历 "+lunarText(d,true));}catch(RuntimeException ex){result.setText("请输入有效天数，结果范围为 1900–2100 年");}};
        direction.setOnCheckedChangeListener((v,b)->update.run());input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){update.run();}public void afterTextChanged(android.text.Editable s){}});update.run();
    }
    static String interval(LocalDate a,LocalDate b){boolean reverse=b.isBefore(a);LocalDate lo=reverse?b:a,hi=reverse?a:b;long m=ChronoUnit.MONTHS.between(YearMonth.from(lo),YearMonth.from(hi));if(lo.plusMonths(m).isAfter(hi))m--;String sign=reverse?"−":"";long total=ChronoUnit.DAYS.between(lo,hi);if(m==0)return sign+total+" 天";return sign+m+" 个月 "+ChronoUnit.DAYS.between(lo.plusMonths(m),hi)+" 天\n共 "+sign+total+" 天";}
    static final String[] eventTypes={"生日","纪念日","倒计时","距今"};
    // saved as one "type|yyyy-mm-dd|name" line per day; name is last so it may contain '|'
    java.util.List<String[]> loadEvents(){
        java.util.List<String[]> list=new java.util.ArrayList<>();
        String raw=getSharedPreferences("events",0).getString("list","");
        for(String line:raw.split("\n"))if(!line.isEmpty())list.add(line.split("\\|",3));
        return list;
    }
    void saveEvents(java.util.List<String[]> list){
        java.util.StringJoiner out=new java.util.StringJoiner("\n");
        for(String[] e:list)out.add(String.join("|",e));
        getSharedPreferences("events",0).edit().putString("list",out.toString()).apply();
    }
    /** {caption, value}: 生日/纪念日 count to the next yearly return, 倒计时/距今 to the date itself. */
    static String[] eventStatus(int type,LocalDate date,LocalDate today){return eventStatus(type,date,today,date::plusYears);}
    /** later(n) gives the n-th yearly return of date (公历 or 农历). */
    static String[] eventStatus(int type,LocalDate date,LocalDate today,java.util.function.IntFunction<LocalDate> later){
        if(type<2&&date.isBefore(today)){
            // a 农历 return can land in the next 公历 year, so start one year early and walk forward
            int years=Math.max(1,today.getYear()-date.getYear()-1);
            LocalDate next=later.apply(years);
            while(next.isBefore(today))next=later.apply(++years);
            String what=years+(type==0?" 岁生日":" 周年");
            long d=ChronoUnit.DAYS.between(today,next);
            return d==0?new String[]{"今天是",what}:new String[]{"距 "+what+" 还有",d+" 天"};
        }
        long d=ChronoUnit.DAYS.between(today,date);
        return d==0?new String[]{"就是","今天"}:d>0?new String[]{"还有",d+" 天"}:new String[]{"已经",-d+" 天"};
    }
    /** 公历 date of the 农历 y/m/day (m 0-based); null if that day does not exist. */
    LocalDate fromLunar(int y,int m,boolean leap,int day){return Lunar.toSolar(y,m,leap,day);}
    /** Same 农历 month/day n years later; 闰月 falls back to the regular month, 三十 to 廿九. */
    LocalDate lunarYearsLater(LocalDate date,int years){
        int[] l=Lunar.of(date);
        int y=l[0]+years,m=l[1],day=l[2];boolean leap=l[3]==1;
        if(y-Lunar.FIRST>=Lunar.DATA.length)return LocalDate.MAX; // beyond the table: never reached in the 1900–2100 views
        for(int d=day;d>=day-1;d--)for(boolean lp:leap?new boolean[]{true,false}:new boolean[]{false}){LocalDate found=fromLunar(y,m,lp,d);if(found!=null)return found;}
        return fromLunar(y,m,false,29);
    }
    final int eventColor=0xffc2477f;
    /** 纪念日 names by date within [from,to]: yearly types repeat, 倒计时/距今 mark their own date. */
    java.util.Map<LocalDate,String> eventsBetween(LocalDate from,LocalDate to){
        java.util.Map<LocalDate,String> map=new java.util.HashMap<>();
        for(String[] e:loadEvents()){
            int type=e[0].charAt(0)-'0';LocalDate date=LocalDate.parse(e[1]);boolean lunarDate=isLunar(e);
            java.util.List<LocalDate> hits=new java.util.ArrayList<>();hits.add(date);
            if(type<2)for(int n=Math.max(1,from.getYear()-date.getYear()-1);n<=to.getYear()-date.getYear();n++)hits.add(lunarDate?lunarYearsLater(date,n):date.plusYears(n));
            for(LocalDate d:hits)if(!d.isBefore(from)&&!d.isAfter(to))map.merge(d,e[2],(a,b)->a+"\n"+b);
        }
        return map;
    }
    static boolean isLunar(String[] e){return e[0].endsWith("L");}
    String eventDateText(LocalDate date,boolean lunarDate){return lunarDate?"农历 "+lunarText(date,true):solarText(date);}
    void lunarPick(LocalDate initial,Consumer<LocalDate> apply){
        int[] l=Lunar.of(initial);
        LinearLayout wheels=new LinearLayout(this);wheels.setGravity(Gravity.CENTER);
        NumberPicker y=number(wheels,1900,2100,Math.max(1900,l[0]));
        NumberPicker m=number(wheels,1,12,l[1]+1);
        NumberPicker d=number(wheels,1,30,l[2]);
        setUnits(y," 年");
        String[] lunarMonths=new String[12];for(int i=0;i<12;i++)lunarMonths[i]=months[i]+"月";
        setValues(m,lunarMonths);
        String[] lunarDays=new String[30];for(int i=0;i<30;i++)lunarDays[i]=lunarDayName(i+1);
        setValues(d,lunarDays);
        y.setContentDescription("农历年");m.setContentDescription("农历月");d.setContentDescription("农历日");
        LinearLayout container=pickerContainer(wheels);
        LinearLayout leapRow=box(container,true);leapRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams leapLp=new LinearLayout.LayoutParams(-2,-2);leapLp.gravity=Gravity.CENTER_HORIZONTAL;leapLp.topMargin=dp(8);leapRow.setLayoutParams(leapLp);
        shape(leapRow,soft,12,false);leapRow.setPadding(dp(16),dp(4),dp(12),dp(4));
        TextView leapText=label(leapRow,"闰月",15,ink);leapText.setPadding(0,0,dp(8),0);
        Switch leap=new Switch(this);leap.setChecked(l[3]==1);leap.setContentDescription("闰月");leapRow.addView(leap);
        leapRow.setOnClickListener(v->leap.toggle());
        Button todayBtn=addTodayShortcut(container);
        AlertDialog dlg=new AlertDialog.Builder(this).setTitle("选择农历日期").setView(container).setNegativeButton("取消",null).setPositiveButton("确定",null).show();
        todayBtn.setOnClickListener(v->{apply.accept(LocalDate.now());dlg.dismiss();});
        dlg.getButton(-1).setOnClickListener(v->{
            LocalDate date=fromLunar(y.getValue(),m.getValue()-1,leap.isChecked(),d.getValue());
            if(date==null){Toast.makeText(this,"该农历月份或日期不存在",Toast.LENGTH_SHORT).show();return;}
            apply.accept(date);dlg.dismiss();
        });
    }
    /** Segmented control in the house style; sel[0] holds the chosen index. */
    void segmented(LinearLayout parent,String[] labels,int[] sel,Runnable changed){
        LinearLayout switcher=box(parent,true);shape(switcher,soft,14,false);switcher.setPadding(dp(4),dp(4),dp(4),dp(4));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(12),0,dp(4));switcher.setLayoutParams(lp);
        Runnable[] refresh=new Runnable[1];
        refresh[0]=()->{switcher.removeAllViews();for(int t=0;t<labels.length;t++){int k=t;modeTab(switcher,labels[t],sel[0]==t,()->{sel[0]=k;refresh[0].run();changed.run();});}};
        refresh[0].run();
    }
    void events(){
        java.util.List<String[]> list=loadEvents();LocalDate today=LocalDate.now();
        if(list.isEmpty()){TextView hint=label(card(page),"还没有纪念日\n可添加生日、纪念日、倒计时或距今的日子",15,muted);hint.setPadding(0,dp(16),0,dp(16));}
        java.util.List<View> rows=new java.util.ArrayList<>();
        for(int i=0;i<list.size();i++){
            String[] e=list.get(i);int type=e[0].charAt(0)-'0';LocalDate date=LocalDate.parse(e[1]);boolean lunarDate=isLunar(e);
            String[] st=lunarDate?eventStatus(type,date,today,n->lunarYearsLater(date,n)):eventStatus(type,date,today);
            LinearLayout item=card(page);item.setOrientation(LinearLayout.HORIZONTAL);item.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);item.setLayoutParams(lp);
            LinearLayout left=box(item,false);weight(left);
            TextView name=label(left,e[2],17,ink);name.setGravity(Gravity.START);name.setTypeface(null,Typeface.BOLD);
            String since=type==1&&date.isBefore(today)?"\n已 "+ChronoUnit.DAYS.between(date,today)+" 天":"";
            TextView sub=label(left,eventTypes[type]+" · "+eventDateText(date,lunarDate)+since,13,muted);sub.setGravity(Gravity.START);sub.setPadding(0,dp(4),0,0);
            LinearLayout right=box(item,false);right.setGravity(Gravity.END);right.setPadding(dp(12),0,0,0);
            label(right,st[0],12,green).setGravity(Gravity.END);
            TextView value=label(right,st[1],20,st[0].startsWith("今天")||st[1].equals("今天")?red:green);value.setTypeface(null,Typeface.BOLD);value.setGravity(Gravity.END);
            int index=i;item.setContentDescription(e[2]+" "+eventTypes[type]+" "+eventDateText(date,lunarDate)+" "+st[0]+" "+st[1]);item.setOnClickListener(v->editEvent(index));
            rows.add(item);
        }
        for(int i=0;i<rows.size();i++)draggable(rows,i);
    }
    void reorderEvent(int from,int to){java.util.List<String[]> list=loadEvents();list.add(to,list.remove(from));saveEvents(list);show();}
    static final int MOVE_UP=View.generateViewId(),MOVE_DOWN=View.generateViewId();
    /** Long-press then drag; once the card passes 50% of a neighbour, the neighbour slides into the freed slot. */
    void draggable(java.util.List<View> rows,int from){
        View item=rows.get(from);int last=rows.size()-1;
        float[] down={0};boolean[] dragging={false};int[] target={from};
        item.setOnLongClickListener(v->{
            dragging[0]=true;target[0]=from;v.getParent().requestDisallowInterceptTouchEvent(true);
            v.setElevation(dp(8));v.animate().scaleX(1.03f).scaleY(1.03f).setDuration(120).start();
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);return true;
        });
        item.setOnTouchListener((v,ev)->{
            int action=ev.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN){down[0]=ev.getRawY();return false;}
            if(!dragging[0])return false;
            int step=v.getHeight()+dp(10); // neighbours shift by the slot this card frees
            if(action==MotionEvent.ACTION_MOVE){
                float dy=Math.max(rows.get(0).getTop()-v.getTop(),Math.min(rows.get(last).getBottom()-v.getBottom(),ev.getRawY()-down[0]));
                v.setTranslationY(dy);
                // a neighbour gives way once this card's leading edge passes its midpoint
                int t=from;
                for(int k=from+1;k<=last;k++)if(v.getBottom()+dy>(rows.get(k).getTop()+rows.get(k).getBottom())/2f)t=k;
                for(int k=from-1;k>=0;k--)if(v.getTop()+dy<(rows.get(k).getTop()+rows.get(k).getBottom())/2f)t=k;
                if(t!=target[0]){
                    target[0]=t;v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    for(int k=0;k<rows.size();k++)if(k!=from)rows.get(k).animate().translationY(from<k&&k<=t?-step:t<=k&&k<from?step:0).setDuration(160).start();
                }
                return true;
            }
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                // a gesture taken over by the system puts every card back
                boolean cancelled=action==MotionEvent.ACTION_CANCEL;dragging[0]=false;int to=cancelled?from:target[0];
                if(cancelled)for(View row:rows)if(row!=v)row.animate().translationY(0).setDuration(160).start();
                v.animate().translationY(to>from?rows.get(to).getBottom()-v.getBottom():to<from?rows.get(to).getTop()-v.getTop():0).scaleX(1).scaleY(1).setDuration(160).withEndAction(()->{if(to!=from)reorderEvent(from,to);else v.setElevation(0);}).start();
                return true;
            }
            return true;
        });
        // TalkBack users cannot drag, so offer 上移/下移 actions
        item.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);
                if(from>0)info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(MOVE_UP,"上移"));
                if(from<last)info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(MOVE_DOWN,"下移"));
            }
            public boolean performAccessibilityAction(View host,int id,Bundle args){
                if(id==MOVE_UP&&from>0){reorderEvent(from,from-1);return true;}
                if(id==MOVE_DOWN&&from<last){reorderEvent(from,from+1);return true;}
                return super.performAccessibilityAction(host,id,args);
            }
        });
    }
    void editEvent(int index){
        java.util.List<String[]> list=loadEvents();
        String[] e=index<0?new String[]{"0",LocalDate.now().toString(),""}:list.get(index);
        int[] type={e[0].charAt(0)-'0'},calendarKind={isLunar(e)?1:0};LocalDate[] date={LocalDate.parse(e[1])};
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(20),dp(8),dp(20),0);
        EditText name=new EditText(this);name.setSingleLine();name.setHint("名称，如 妈妈生日");name.setText(e[2]);name.setMinHeight(dp(48));form.addView(name);
        segmented(form,eventTypes,type,()->{});
        Button[] dateBtn=new Button[1];
        Runnable dateText=()->dateBtn[0].setText((calendarKind[0]==1?"农历  "+lunarText(date[0],true):"公历  "+solarText(date[0])));
        segmented(form,new String[]{"公历","农历"},calendarKind,dateText);
        action(form,"",null);
        dateBtn[0]=(Button)form.getChildAt(form.getChildCount()-1);dateText.run();
        Consumer<LocalDate> chosen=d->{date[0]=d;dateText.run();};
        dateBtn[0].setOnClickListener(v->{if(calendarKind[0]==1)lunarPick(date[0],chosen);else pick(date[0],chosen);});
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(index<0?"添加纪念日":"编辑纪念日").setView(form).setNegativeButton("取消",null).setPositiveButton("保存",null);
        if(index>=0)b.setNeutralButton("删除",(dialog,which)->{list.remove(index);saveEvents(list);show();});
        AlertDialog dlg=b.show();
        dlg.getButton(-1).setOnClickListener(v->{
            String text=name.getText().toString().trim();
            if(text.isEmpty()){name.setError("请输入名称");return;}
            String[] item={type[0]+(calendarKind[0]==1?"L":""),date[0].toString(),text};
            if(index<0)list.add(item);else list.set(index,item);
            saveEvents(list);dlg.dismiss();show();
        });
    }
    NumberPicker number(LinearLayout p,int min,int max,int value){NumberPicker n=new NumberPicker(this);n.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);n.setOnValueChangedListener((picker,oldValue,newValue)->picker.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK));n.setMinValue(min);n.setMaxValue(max);n.setValue(value);p.addView(n);return n;}
    public void onBackPressed(){if(tool!=0){tool=0;show();}else super.onBackPressed();}
}
