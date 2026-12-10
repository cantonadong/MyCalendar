package com.cantonadong.mycalendar;
import android.app.*;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.icu.util.ChineseCalendar;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;

public class Main extends Activity {
    LocalDate selected=LocalDate.now(),start,end;
    Holidays holidays=new Holidays();
    boolean updating;
    void refreshHolidays(){
        if(updating)return;
        updating=true;
        Toast.makeText(this,"正在更新 2026–2027 年假期",Toast.LENGTH_SHORT).show();
        new Thread(()->{
            try{
                Holidays updated=HolidayFeed.refresh(this);
                runOnUiThread(()->{updating=false;holidays=updated;if(!isDestroyed()){if(tool==0)show();Toast.makeText(this,"三国假期已更新",Toast.LENGTH_SHORT).show();}});
            }catch(Exception e){runOnUiThread(()->{updating=false;if(!isDestroyed())Toast.makeText(this,"更新失败，继续使用已保存的假期",Toast.LENGTH_LONG).show();});}
        }).start();
    }
    final ChineseCalendar lunar=new ChineseCalendar(android.icu.util.TimeZone.getTimeZone("Asia/Shanghai"));
    final String[] months="正 二 三 四 五 六 七 八 九 十 冬 腊".split(" ");
    final String digits="十一二三四五六七八九";
    final int ink=0xff17201f,green=0xff186457,red=0xffb03a32,paper=0xfff5f7f3;
    LinearLayout page; int tool; boolean backwards; String count="7"; float downX,downY; View grid;
    int dp(int x){return Math.round(getResources().getDisplayMetrics().density*x);}
    public void onCreate(Bundle s){super.onCreate(s);holidays=HolidayFeed.load(this);if(s!=null){selected=LocalDate.parse(s.getString("date"));tool=s.getInt("tool");start=LocalDate.parse(s.getString("start"));end=LocalDate.parse(s.getString("end"));count=s.getString("count");backwards=s.getBoolean("back");}getWindow().setStatusBarColor(paper);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);show();}
    protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("date",selected.toString());b.putInt("tool",tool);b.putString("start",(start==null?selected:start).toString());b.putString("end",(end==null?selected:end).toString());b.putString("count",count);b.putBoolean("back",backwards);}
    int field(int f){return lunar.get(f);}
    String lunarText(LocalDate d,boolean full){
        lunar.setTimeInMillis(d.atTime(12,0).toInstant(ZoneOffset.ofHours(8)).toEpochMilli());
        int day=field(5);String month=(field(ChineseCalendar.IS_LEAP_MONTH)==1?"闰":"")+months[field(2)]+"月";
        String name=day==10?"初十":day==20?"二十":day==30?"三十":(day<10?"初":day<20?"十":"廿")+digits.charAt(day%10);
        return full?(field(ChineseCalendar.EXTENDED_YEAR)-2637)+"年"+month+name:day==1?month:name;
    }
    TextView label(LinearLayout p,String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(17);p.addView(t);return t;}
    void shape(View v,int color,int radius,boolean outline){GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(radius));if(outline)bg.setStroke(dp(1),green);v.setBackground(bg);}
    LinearLayout box(LinearLayout parent,boolean horizontal){LinearLayout l=new LinearLayout(this);l.setOrientation(horizontal?0:1);parent.addView(l);return l;}
    void weight(View v){v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));}
    void action(LinearLayout p,String name,Runnable run){Button b=new Button(this,null,android.R.attr.borderlessButtonStyle);b.setText(name);b.setTextSize(16);b.setMinWidth(0);b.setMinimumWidth(0);b.setTextColor(green);b.setMinHeight(dp(48));android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setCornerRadius(dp(12));bg.setColor(0xffedf3ee);b.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x30186457),bg,null));p.addView(b);LinearLayout.LayoutParams lp=p.getOrientation()==0?new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(2),dp(3),dp(2),dp(3));b.setLayoutParams(lp);b.setOnClickListener(v->run.run());}
    void pick(LocalDate initial,Consumer<LocalDate> apply){
        LinearLayout wheels=new LinearLayout(this);wheels.setGravity(Gravity.CENTER);
        NumberPicker year=number(wheels,Math.min(1900,initial.getYear()),Math.max(2100,initial.getYear()),initial.getYear());
        NumberPicker month=number(wheels,1,12,initial.getMonthValue());
        NumberPicker day=number(wheels,1,initial.lengthOfMonth(),initial.getDayOfMonth());
        year.setContentDescription("年");month.setContentDescription("月");day.setContentDescription("日");
        NumberPicker.OnValueChangeListener changed=(picker,oldValue,newValue)->{
            int maximum=YearMonth.of(year.getValue(),month.getValue()).lengthOfMonth();
            int previous=day.getValue();day.setMaxValue(maximum);day.setValue(Math.min(previous,maximum));
            picker.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        };
        year.setOnValueChangedListener(changed);month.setOnValueChangedListener(changed);
        new AlertDialog.Builder(this).setTitle("选择公历日期 · 年 / 月 / 日").setView(wheels)
            .setNegativeButton("取消",null).setPositiveButton("确定",(dialog,which)->{
                apply.accept(LocalDate.of(year.getValue(),month.getValue(),day.getValue()));show();
            }).show();
    }    String[] titles={"月历","公农历转换","日期间隔","日期加减"};
    final String[] countries={"中国","新西兰","美国"};
    final int[] accents={red,0xff238351,0xff276cba};
    boolean enabled(String country){
        return getSharedPreferences("display",0).getBoolean(country,true);
    }
    String visible(LocalDate date){
        String all=holidays.names.get(date);
        if(all==null)return null;
        java.util.StringJoiner result=new java.util.StringJoiner("\n");
        for(String line:all.split("\n"))if(enabled(line.substring(0,line.indexOf(" · "))))result.add(line);
        return result.length()==0?null:result.toString();
    }
    boolean workDay(LocalDate date){return enabled("中国")&&holidays.work.contains(date);}
    boolean restDay(LocalDate date){
        return visible(date)!=null||(date.getDayOfWeek().getValue()>=6&&!workDay(date));
    }
    String[] nextHoliday(LocalDate from,String country){
        LocalDate next=null;
        String prefix=country+" · ";
        for(java.util.Map.Entry<LocalDate,String> item:holidays.names.entrySet()){
            LocalDate date=item.getKey();
            if(!date.isBefore(from)&&(next==null||date.isBefore(next))&&item.getValue().contains(prefix))next=date;
        }
        if(next==null)return new String[]{"暂无后续假期资料",""};
        java.util.StringJoiner names=new java.util.StringJoiner("、");
        for(String line:holidays.names.get(next).split("\n"))if(line.startsWith(prefix))names.add(line.substring(prefix.length()));
        return new String[]{names.toString(),ChronoUnit.DAYS.between(from,next)+" 天"};
    }
    void chooseMonth(){
        LinearLayout wheels=new LinearLayout(this);wheels.setGravity(Gravity.CENTER);
        NumberPicker year=number(wheels,Math.min(1900,selected.getYear()),Math.max(2100,selected.getYear()),selected.getYear());
        NumberPicker month=number(wheels,1,12,selected.getMonthValue());
        for(NumberPicker wheel:new NumberPicker[]{year,month}){
            String[] values=new String[wheel.getMaxValue()-wheel.getMinValue()+1];
            for(int i=0;i<values.length;i++)values[i]=(wheel.getMinValue()+i)+(wheel==year?" 年":" 月");
            wheel.setDisplayedValues(values);
        }
        year.setContentDescription("年份");month.setContentDescription("月份");
        for(NumberPicker wheel:new NumberPicker[]{year,month}){
            wheel.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
            wheel.setOnValueChangedListener((picker,oldValue,newValue)->picker.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK));
        }
        new AlertDialog.Builder(this).setTitle("选择年月").setView(wheels).setNeutralButton("指定日期",(dialog,which)->pick(selected,d->selected=d))
            .setNegativeButton("取消",null).setPositiveButton("确定",(dialog,which)->{
                YearMonth target=YearMonth.of(year.getValue(),month.getValue());
                selected=target.atDay(Math.min(selected.getDayOfMonth(),target.lengthOfMonth()));show();
            }).show();
    }
    int icon(String name){return getResources().getIdentifier("ic_"+name,"drawable",getPackageName());}
    LinearLayout card(LinearLayout parent){
        LinearLayout panel=box(parent,false);shape(panel,0xffffffff,18,false);
        panel.setPadding(dp(16),dp(12),dp(16),dp(12));return panel;
    }
    void section(LinearLayout parent,String text){
        TextView title=label(parent,text,16,ink);title.setGravity(Gravity.START);title.setTypeface(null,Typeface.BOLD);
        title.setPadding(0,dp(4),0,dp(8));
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
        action(page,"在线更新三国假期",this::refreshHolidays);
        Button sync=(Button)page.getChildAt(page.getChildCount()-1);
        sync.setCompoundDrawablesRelativeWithIntrinsicBounds(icon("refresh_cw"),0,0,0);
    }
    final int[] marker={0xffcf7168,0xff82d85b,0xff73adff};
    final String[] tabIcons={"calendar_days","arrow_left_right","ruler","calculator","settings"};
    final String[] tabs={"月历","转换","间隔","加减","设置"};
    void openTab(int target){
        if(target==tool)return;
        if(target>0&&target<4){start=LocalDate.now();end=start.plusDays(7);count="7";backwards=false;}
        tool=target;show();
    }
    void navIcon(LinearLayout menu,int index){
        boolean active=index==tool;
        LinearLayout button=box(menu,false);button.setGravity(Gravity.CENTER);weight(button);button.setMinimumHeight(dp(54));
        if(active)shape(button,0xffdbece1,14,false);
        ImageView glyph=new ImageView(this);glyph.setImageResource(icon(tabIcons[index]));glyph.setColorFilter(active?green:0xff596b62);button.addView(glyph,new LinearLayout.LayoutParams(dp(22),dp(22)));
        label(button,tabs[index],12,active?green:ink);button.setSelected(active);
        button.setContentDescription(index>0&&index<4?titles[index]:tabs[index]);button.setOnClickListener(v->openTab(index));
    }
    void monthHeader(){
        RelativeLayout bar=new RelativeLayout(this);page.addView(bar,new LinearLayout.LayoutParams(-1,dp(60)));
        TextView title=new TextView(this);title.setId(View.generateViewId());title.setText(selected.getYear()+" 年 "+selected.getMonthValue()+" 月");
        title.setTextSize(23);title.setTextColor(ink);title.setTypeface(null,Typeface.BOLD);title.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams centered=new RelativeLayout.LayoutParams(-2,-1);centered.addRule(RelativeLayout.CENTER_IN_PARENT);bar.addView(title,centered);
        title.setOnClickListener(v->chooseMonth());
        ImageButton down=new ImageButton(this,null,android.R.attr.borderlessButtonStyle);down.setImageResource(icon("chevron_down"));down.setContentDescription("选择年月");
        RelativeLayout.LayoutParams beside=new RelativeLayout.LayoutParams(dp(44),dp(48));beside.addRule(RelativeLayout.END_OF,title.getId());beside.addRule(RelativeLayout.CENTER_VERTICAL);
        bar.addView(down,beside);down.setOnClickListener(v->chooseMonth());
        ImageButton today=new ImageButton(this,null,android.R.attr.borderlessButtonStyle);today.setImageResource(icon("calendar_check"));today.setContentDescription("回到今天");today.setTooltipText("回到今天");
        RelativeLayout.LayoutParams right=new RelativeLayout.LayoutParams(dp(48),dp(48));right.addRule(RelativeLayout.ALIGN_PARENT_END);right.addRule(RelativeLayout.CENTER_VERTICAL);right.setMarginEnd(dp(6));bar.addView(today,right);
        today.setOnClickListener(v->{selected=LocalDate.now();show();});
    }
    void show(){
        grid=null;ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(paper);page=new LinearLayout(this);page.setOrientation(1);page.setPadding(tool==0?0:dp(18),dp(12),tool==0?0:dp(18),dp(20));scroll.addView(page);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        LinearLayout menu=box(root,true);menu.setBackgroundColor(paper);menu.setPadding(dp(4),dp(4),dp(4),dp(4));
        
        for(int i=0;i<tabs.length;i++)navIcon(menu,i);
        if(tool==4){settings();return;}
        if(tool!=0){heading(titles[tool]);tools();return;}
        monthHeader();
        LinearLayout calendar=box(page,false);shape(calendar,0xffffffff,16,false);LinearLayout row=box(calendar,true);
        row.setBackgroundColor(0xffdeebe4);for(char c:"日一二三四五六".toCharArray()){TextView t=label(row,""+c,14,(c=='日'||c=='六')?red:green);weight(t);t.setMinHeight(dp(38));}
        LinearLayout days=box(calendar,false);grid=days;LocalDate first=selected.withDayOfMonth(1);int offset=first.getDayOfWeek().getValue()%7;
        for(int i=0;i<42;i++){
            if(i%7==0)row=box(days,true);
            LocalDate d=first.plusDays(i-offset);LinearLayout cell=box(row,false);weight(cell);cell.setGravity(17);cell.setMinimumHeight(dp(49));String h=visible(d);
            if(d.equals(selected)||d.equals(LocalDate.now()))shape(cell,d.equals(selected)?0xffd4ebe2:0xffffffff,12,d.equals(LocalDate.now()));
            int color=restDay(d)?red:ink;FrameLayout dayHead=new FrameLayout(this);cell.addView(dayHead,new LinearLayout.LayoutParams(-1,-2));
            TextView number=new TextView(this);number.setTextSize(18);number.setTextColor(color);number.setGravity(17);number.setText(""+d.getDayOfMonth());dayHead.addView(number);
            if(h!=null){
                LinearLayout badges=new LinearLayout(this);badges.setOrientation(1);dayHead.addView(badges,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT));
                for(int j=1;j<3;j++)if(h.contains(countries[j]+" · ")){
                    View dot=new View(this);shape(dot,marker[j],5,false);LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(8),dp(8));size.setMargins(0,dp(2),dp(2),0);badges.addView(dot,size);
                }
            }TextView sub=label(cell,h!=null?h.split(" · ")[1].split("\n")[0]:workDay(d)?"班":lunarText(d,false),11,color==red?red:green);sub.setSingleLine();sub.setEllipsize(android.text.TextUtils.TruncateAt.END);if(d.getMonth()!=selected.getMonth())cell.setAlpha(.47f);
            cell.setContentDescription(d+" "+lunarText(d,true)+" "+(h==null?"":h));cell.setOnClickListener(v->{selected=d;show();});
        }

        heading(selected+"  星期"+"日一二三四五六".charAt(selected.getDayOfWeek().getValue()%7));label(page,"农历 "+lunarText(selected,true),17,green);
        String details=visible(selected);if(details!=null)for(String line:details.split("\n"))label(page,line,16,line.startsWith(countries[1])?accents[1]:line.startsWith(countries[2])?accents[2]:red);
        if(workDay(selected))label(page,"中国 · 调休上班",16,ink);
        int year=selected.getYear();
        if(year<1926||year>2100)label(page,"该年假期资料未收录",13,green);
        else{
            if(enabled("中国")&&(year<2007||year>2027))label(page,"该年中国放假调休安排未收录",13,green);
            if(year>2027&&(enabled("美国")||enabled("新西兰")))label(page,"未来假期按现行规则推算"+(enabled("新西兰")&&year>2052?"，不含毛利新年":""),13,green);
        }        if(!enabled("中国")&&!enabled("新西兰")&&!enabled("美国"))return;
        LocalDate todayDate=LocalDate.now();
        LinearLayout upcoming=card(page);
        LinearLayout.LayoutParams inset=new LinearLayout.LayoutParams(-1,-2);inset.setMargins(dp(14),dp(12),dp(14),0);upcoming.setLayoutParams(inset);
        section(upcoming,"最近假期");        for(int i=0;i<countries.length;i++){
            if(!enabled(countries[i]))continue;
            String[] info=nextHoliday(todayDate,countries[i]);
            LinearLayout line=box(upcoming,true);line.setGravity(Gravity.CENTER_VERTICAL);line.setMinimumHeight(dp(40));
            TextView country=label(line,countries[i],15,accents[i]);country.setGravity(Gravity.START);country.setLayoutParams(new LinearLayout.LayoutParams(dp(64),-2));
            TextView name=label(line,info[0],15,ink);weight(name);name.setGravity(Gravity.START);
            TextView daysLeft=label(line,info[1],15,green);daysLeft.setGravity(Gravity.END);daysLeft.setMinWidth(dp(56));daysLeft.setTypeface(null,Typeface.BOLD);
        }    }
    void heading(String s){TextView t=label(page,s,22,ink);t.setTypeface(null,Typeface.BOLD);t.setPadding(0,dp(14),0,dp(8));}
    void move(int n){move(n,false);}
    void move(int n,boolean vertical){
        int scrollY=((ScrollView)page.getParent()).getScrollY();
        selected=selected.plusMonths(n);show();
        if(scrollY!=0){ScrollView scroll=(ScrollView)page.getParent();scroll.post(()->scroll.scrollTo(0,scrollY));}
        if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
        if(vertical)grid.setTranslationY(n*dp(48));else grid.setTranslationX(n*dp(48));
        grid.setAlpha(.45f);grid.animate().translationX(0).translationY(0).alpha(1).setDuration(210).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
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
        shape(panel,0xffe7f1ea,18,false);section(panel,title);return panel;
    }    void tools(){
        LinearLayout panel=card(page);panel.setFocusableInTouchMode(true);section(panel,tool==2?"起止日期":tool==3?"推算条件":"日期输入");
        action(panel,(tool==2?"开始  ":"公历  ")+start,()->pick(start,d->start=d));
        if(tool==1){action(panel,"按农历选择",()->lunarPicker());LinearLayout output=resultPanel("转换结果");label(output,start.toString(),23,ink);label(output,"农历 "+lunarText(start,true),17,green);return;}
        if(tool==2){action(panel,"结束  "+end,()->pick(end,d->end=d));label(resultPanel("日期间隔"),interval(start,end),21,green);return;}
        EditText input=new EditText(this);input.setSingleLine();input.setInputType(2);input.setHint("输入天数");input.setContentDescription("天数");input.setSelectAllOnFocus(true);input.setGravity(Gravity.CENTER);input.setTextSize(18);input.setMinHeight(dp(48));input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);input.setText(count);panel.addView(input);
        RadioGroup direction=new RadioGroup(this);direction.setOrientation(0);direction.setGravity(Gravity.CENTER);panel.addView(direction);
        RadioButton forward=new RadioButton(this),back=new RadioButton(this);forward.setId(View.generateViewId());back.setId(View.generateViewId());forward.setText("向后加");back.setText("向前减");direction.addView(forward);direction.addView(back);for(RadioButton option:new RadioButton[]{forward,back}){option.setTextSize(16);option.setMinHeight(dp(48));}direction.check(backwards?back.getId():forward.getId());
        TextView result=label(resultPanel("推算结果"),"",21,green);result.setPadding(0,dp(12),0,dp(8));result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);Runnable update=()->{count=input.getText().toString();backwards=back.isChecked();try{long n=Long.parseLong(count);LocalDate d=start.plusDays(backwards?-n:n);if(d.getYear()<1900||d.getYear()>2100)throw new ArithmeticException();result.setText(d+"\n农历 "+lunarText(d,true));}catch(RuntimeException ex){result.setText("请输入有效天数，结果范围为 1900–2100 年");}};
        direction.setOnCheckedChangeListener((v,b)->update.run());input.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){update.run();}public void afterTextChanged(android.text.Editable s){}});update.run();
    }
    static String interval(LocalDate a,LocalDate b){boolean reverse=b.isBefore(a);LocalDate lo=reverse?b:a,hi=reverse?a:b;long m=ChronoUnit.MONTHS.between(YearMonth.from(lo),YearMonth.from(hi));if(lo.plusMonths(m).isAfter(hi))m--;String sign=reverse?"−":"";return sign+m+" 个月 "+ChronoUnit.DAYS.between(lo.plusMonths(m),hi)+" 天\n共 "+sign+ChronoUnit.DAYS.between(lo,hi)+" 天";}
    void lunarPicker(){lunarText(start,true);LinearLayout form=new LinearLayout(this);form.setOrientation(1);LinearLayout wheels=box(form,true);wheels.setGravity(Gravity.CENTER);NumberPicker y=number(wheels,1900,2100,field(ChineseCalendar.EXTENDED_YEAR)-2637),m=number(wheels,1,12,field(2)+1),d=number(wheels,1,30,field(5));CheckBox leap=new CheckBox(this);leap.setText("闰月");leap.setChecked(field(ChineseCalendar.IS_LEAP_MONTH)==1);form.addView(leap);ScrollView sc=new ScrollView(this);sc.addView(form);AlertDialog dlg=new AlertDialog.Builder(this).setTitle("农历年、月、日").setView(sc).setNegativeButton("取消",null).setPositiveButton("转换",null).show();dlg.getButton(-1).setOnClickListener(v->{form.clearFocus();lunar.clear();lunar.set(ChineseCalendar.EXTENDED_YEAR,y.getValue()+2637);lunar.set(2,m.getValue()-1);lunar.set(ChineseCalendar.IS_LEAP_MONTH,leap.isChecked()?1:0);lunar.set(5,d.getValue());LocalDate date=Instant.ofEpochMilli(lunar.getTimeInMillis()).atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();lunarText(date,true);if(field(2)+1!=m.getValue()||field(5)!=d.getValue()||field(ChineseCalendar.IS_LEAP_MONTH)!=(leap.isChecked()?1:0)){Toast.makeText(this,"该农历月份或日期不存在",0).show();return;}start=date;dlg.dismiss();show();});}
    NumberPicker number(LinearLayout p,int min,int max,int value){NumberPicker n=new NumberPicker(this);n.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);n.setOnValueChangedListener((picker,oldValue,newValue)->picker.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK));n.setMinValue(min);n.setMaxValue(max);n.setValue(value);p.addView(n);return n;}
    public void onBackPressed(){if(tool!=0){tool=0;show();}else super.onBackPressed();}
}
