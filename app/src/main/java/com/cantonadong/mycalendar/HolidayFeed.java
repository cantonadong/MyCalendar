package com.cantonadong.mycalendar;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.net.*;
import java.time.LocalDate;
import java.util.*;

final class HolidayFeed {
    static final String[] COUNTRIES={"CN","NZ","US"};
    static final String[] english={"New Year's Day","Day after New Year's Day","Waitangi Day","Good Friday","Easter Monday","Anzac Day","King's Birthday","Matariki","Labour Day","Christmas Day","Boxing Day","Martin Luther King, Jr. Day","Presidents Day","Memorial Day","Juneteenth National Independence Day","Independence Day","Columbus Day","Veterans Day","Thanksgiving Day"};
    static final String[] chinese={"元旦","新年次日","怀唐伊日","耶稣受难日","复活节星期一","澳新军团日","国王诞辰","毛利新年","劳动节","圣诞节","节礼日","马丁·路德·金纪念日","华盛顿诞辰","阵亡将士纪念日","六月节","独立日","哥伦布日","退伍军人节","感恩节"};

    static String read(InputStream source) throws IOException {
        try(InputStream in=source; ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192]; int n;
            while((n=in.read(buf))!=-1){
                if(out.size()+n>512000)throw new IOException("Oversized response");
                out.write(buf,0,n);
            }
            return out.toString("UTF-8");
        }
    }
    static String fetch(String country,int year)throws IOException{
        String url=country.equals("CN")?"https://raw.githubusercontent.com/NateScarlet/holiday-cn/master/"+year+".json":"https://nagerholidays.com/api/v4/Holidays/"+country+"/"+year;
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(10000);c.setReadTimeout(12000);
        try{return read(c.getInputStream());}finally{c.disconnect();}
    }
    static Holidays load(Context ctx){
        String cached=ctx.getSharedPreferences("holidays",0).getString("2026-27",null);
        if(cached!=null)try{return parse(new JSONObject(cached));}catch(Exception ignored){}
        try{
            JSONObject bundle=new JSONObject();
            for(int y=2026;y<=2027;y++)for(String cc:COUNTRIES){
                String key=cc+"-"+y;
                bundle.put(key,BundledHolidays.get(key));
            }
            return parse(bundle);
        }catch(Exception e){throw new IllegalStateException("Invalid bundled holiday data",e);}
    }
    static Holidays refresh(Context ctx)throws Exception{
        JSONObject bundle=new JSONObject();
        for(int y=2026;y<=2027;y++)for(String cc:COUNTRIES)bundle.put(cc+"-"+y,fetch(cc,y));
        Holidays holidays=parse(bundle);
        if(!ctx.getSharedPreferences("holidays",0).edit().putString("2026-27",bundle.toString()).putLong("updated",System.currentTimeMillis()).commit())throw new IOException("Cache write failed");
        return holidays;
    }
    static void ensureArchive(Holidays h,int year){
        int decade=year/10;
        if(decade<192||decade>210||h.archives.get(decade))return;
        try{
            JSONArray records=new JSONArray(BundledHolidays.get("archive-"+decade));
            for(int i=0;i<records.length();i++){
                JSONArray record=records.getJSONArray(i);
                LocalDate date=LocalDate.parse(record.getString(0));
                if(record.getString(2).isEmpty())h.work.add(date);
                else h.add(date,record.getString(1)+" · "+record.getString(2));
            }
            h.archives.set(decade);
        }catch(Exception e){throw new IllegalStateException("Invalid archive "+decade,e);}
    }
    static Holidays parse(JSONObject bundle)throws Exception{
        Holidays h=new Holidays(false);
        for(int y=2026;y<=2027;y++)for(String cc:COUNTRIES){
            String data=bundle.getString(cc+"-"+y);
            boolean cn=cc.equals("CN"),us=cc.equals("US");
            JSONArray rows;
            if(cn){
                JSONObject notice=new JSONObject(data);
                if(notice.getInt("year")!=y||notice.getJSONArray("papers").length()==0)throw new IOException("Missing notice");
                rows=notice.getJSONArray("days");
            }else rows=new JSONArray(data);
            Set<String> seen=new HashSet<>();
            for(int i=0;i<rows.length();i++){
                JSONObject row=rows.getJSONObject(i);
                LocalDate date=LocalDate.parse(row.getString("date"));
                if(date.getYear()!=y)throw new IOException("Invalid year");
                String name=row.getString("name");
                if(cn){
                    if(!seen.add(date.toString()))throw new IOException("Duplicate date");
                    if(row.getBoolean("isOffDay"))h.add(date,"中国 · "+name);
                    else h.work.add(date);
                    continue;
                }
                if(!cc.equals(row.getString("countryCode")))throw new IOException("Invalid country");
                if(!row.getBoolean("nationalHoliday"))continue;
                JSONArray types=row.getJSONArray("holidayTypes");
                boolean eligible=false;
                for(int j=0;j<types.length();j++)if(types.getString(j).equals("Public")||(us&&name.equals("Columbus Day")&&types.getString(j).equals("Bank")))eligible=true;
                if(!eligible)continue;
                int index=Arrays.asList(english).indexOf(name);
                if(!seen.add(name))throw new IOException("Duplicate holiday");
                boolean paired=!us&&(date.getMonthValue()==1&&date.getDayOfMonth()<=2||date.getMonthValue()==12);
                h.fixed(y,date.getMonthValue(),date.getDayOfMonth(),(us?"美国 · ":"新西兰 · ")+(index<0?name:chinese[index]),us,paired);
            }
            if(seen.size()<(cn?30:11))throw new IOException("Incomplete holiday year");
        }
        // The 2028 federal New Year's holiday is observed within the 2027 coverage window.
        h.add(LocalDate.of(2027,12,31),"美国 · 元旦（补休）");
        return h;
    }
}
