package com.cantonadong.mycalendar;
import java.time.LocalDate;

/** Chinese lunar calendar for lunar years 1899–2100 from a built-in table (ICU misplaces new moons near midnight, e.g. 2027 春节). */
final class Lunar {
    static final int FIRST=1899;
    // Per lunar year: bits 0–12 = month i has 30 days (months in order, leap month included),
    // bits 13–16 = leap month (0 none), bits 17+ = days from Jan 1 to 正月初一.
    // Generated from sxtwl and cross-checked day by day against lunardate (HKO table), 1900–2099: 0 differences.
    static final int[] DATA={
        0x500ad5,0x3d16d2,0x620752,0x4c0ea5,0x38b64a,0x5c064b,0x440a9b,0x309556,0x56056a,0x400b59,
        0x2a5752,0x500752,0x3adb25,0x600b25,0x480a4b,0x32b4ab,0x5802ad,0x42056b,0x2c4b69,0x520da9,
        0x3efd92,0x640e92,0x4c0d25,0x36ba4d,0x5c0a56,0x4602b6,0x2e95b5,0x5606d4,0x400ea9,0x2c5e92,
        0x500e92,0x3acd26,0x5e052b,0x480a57,0x32b2b6,0x580b5a,0x4406d4,0x2e6ec9,0x520749,0x3cf693,
        0x620a93,0x4c052b,0x34ca5b,0x5a0aad,0x46056a,0x309b55,0x560ba4,0x400b49,0x2a5a93,0x500a95,
        0x38f52d,0x5e0536,0x480aad,0x34b5aa,0x5805b2,0x420da5,0x2e7d4a,0x540d4a,0x3d0a95,0x600a97,
        0x4c0556,0x36cab5,0x5a0ad5,0x4606d2,0x308ea5,0x560ea5,0x40064a,0x286c97,0x4e0a9b,0x3af55a,
        0x5e056a,0x480b69,0x34b752,0x5a0b52,0x420b25,0x2c964b,0x520a4b,0x3d14ab,0x6002ad,0x4a056d,
        0x36cb69,0x5c0da9,0x460d92,0x309d25,0x560d25,0x415a4d,0x640a56,0x4e02b6,0x38c5b5,0x5e06d5,
        0x480ea9,0x34be92,0x5a0e92,0x440d26,0x2c6a56,0x500a57,0x3d14d6,0x62035a,0x4a06d5,0x36b6c9,
        0x5c0749,0x460693,0x2e952b,0x54052b,0x3e0a5b,0x2a555a,0x4e056a,0x38fb55,0x600ba4,0x4a0b49,
        0x32ba93,0x580a95,0x42052d,0x2c8aad,0x500ab5,0x3d35aa,0x6205d2,0x4c0da5,0x36dd4a,0x5c0d4a,
        0x460c95,0x30952e,0x540556,0x3e0ab5,0x2a55b2,0x5006d2,0x38cea5,0x5e0725,0x48064b,0x32ac97,
        0x560cab,0x42055a,0x2c6ad6,0x520b69,0x3d7752,0x620b52,0x4c0b25,0x36da4b,0x5a0a4b,0x4404ab,
        0x2ea55b,0x5405ad,0x3e0b6a,0x2a5b52,0x500d92,0x3afd25,0x5e0d25,0x480a55,0x32b4ad,0x5804b6,
        0x4005b5,0x2c6daa,0x520ec9,0x3f1e92,0x620e92,0x4c0d26,0x36ca56,0x5a0a57,0x440556,0x2e86d5,
        0x540755,0x400749,0x286e93,0x4e0693,0x38f52b,0x5e052b,0x460a5b,0x32b55a,0x58056a,0x420b65,
        0x2c974a,0x520b4a,0x3d1a95,0x620a95,0x4a052d,0x34caad,0x5a0ab5,0x4605aa,0x2e8ba5,0x540da5,
        0x400d4a,0x2a7c95,0x4e0c96,0x38f94e,0x5e0556,0x480ab5,0x32b5b2,0x5806d2,0x420ea5,0x2e8e4a,
        0x50068b,0x3b0c97,0x6004ab,0x4a055b,0x34cad6,0x5a0b6a,0x460752,0x309725,0x540b45,0x3e0a8b,
        0x28549b,0x4e04ab};
    static LocalDate newYear(int y){return LocalDate.of(y,1,1).plusDays(DATA[y-FIRST]>>17);}
    static int leapMonth(int y){return DATA[y-FIRST]>>13&15;}
    static int count(int y){return leapMonth(y)==0?12:13;}
    static int length(int y,int i){return (DATA[y-FIRST]>>i&1)==1?30:29;}
    /** {year, month 0–11, day 1–30, leap 0/1}, or null outside the table. */
    static int[] of(LocalDate d){
        int y=d.getYear();
        if(y<FIRST)return null;
        if(y-FIRST>=DATA.length||d.isBefore(newYear(y)))y--;
        if(y<FIRST||y-FIRST>=DATA.length)return null;
        long rest=d.toEpochDay()-newYear(y).toEpochDay();
        int leap=leapMonth(y);
        for(int i=0;i<count(y);i++){
            int len=length(y,i);
            if(rest<len){
                boolean isLeap=leap!=0&&i==leap;
                int month=leap!=0&&i>=leap?i-1:i;
                return new int[]{y,month,(int)rest+1,isLeap?1:0};
            }
            rest-=len;
        }
        return null;
    }
    /** 公历 date of 农历 y / month (0–11) / day, or null if that day does not exist. */
    static LocalDate toSolar(int y,int month,boolean leap,int day){
        if(y<FIRST||y-FIRST>=DATA.length||day<1)return null;
        int lm=leapMonth(y);
        if(leap&&lm!=month+1)return null;
        int i=lm!=0&&(month+1>lm||leap)?month+1:month;
        if(day>length(y,i))return null;
        long offset=0;for(int k=0;k<i;k++)offset+=length(y,k);
        return newYear(y).plusDays(offset+day-1);
    }
    static final String[] TERMS="小寒 大寒 立春 雨水 惊蛰 春分 清明 谷雨 立夏 小满 芒种 夏至 小暑 大暑 立秋 处暑 白露 秋分 寒露 霜降 立冬 小雪 大雪 冬至".split(" ");
    // Two 节气 per 公历 month, in the order above: earliest day of month each one falls on in 1900–2100.
    static final int[] TERM_BASE={4,19,3,18,4,19,4,19,4,20,4,20,6,22,6,22,6,22,7,22,6,21,6,21};
    // Per 公历 year 1900–2100: 2 bits per 节气 (小寒 lowest) = days after TERM_BASE.
    // Generated from lunar_python and cross-checked against ephem: 1 of 4824 differs (1951 冬至, 3 s from midnight).
    static final long[] TERM_DATA={
        0x5aa665a65a56L,0x6aaaa6aa9a5aL,0xaaaaaabaaa6aL,0xaaabbabbafaaL,0x5aa665a65aabL,0x6aaaa6aa9a5aL,0xaaaaaaaaaa6aL,0xaaabbabbafaaL,0x5aa665a65aabL,0x6aaaa6aa9a5aL,
        0xaaaaaaaaaa6aL,0xaaabbabbafaaL,0x56a665a65aabL,0x6aa6a6aa9a56L,0xaaaaaaaa9a5aL,0xaaabaabaaeaaL,0x569665a65aaaL,0x6aa6a6a69a56L,0x6aaaaaaa9a5aL,0xaaabaabaaeaaL,
        0x569665a65aaaL,0x5aa6a6a65a56L,0x6aaaaaaa9a5aL,0xaaabaabaaa6aL,0x569665a65aaaL,0x5aa6a6a65a56L,0x6aaaa6aa9a5aL,0xaaabaabaaa6aL,0x555665a65aaaL,0x5aa665a65a56L,
        0x6aaaa6aa9a5aL,0xaaaaaabaaa6aL,0x555665665aaaL,0x5aa665a65a56L,0x6aaaa6aa9a5aL,0xaaaaaaaaaa6aL,0x555665665aaaL,0x5aa665a65a56L,0x6aaaa6aa9a5aL,0xaaaaaaaaaa6aL,
        0x555665665aaaL,0x5aa665a65a56L,0x6aaaa6aa9a5aL,0xaaaaaaaaaa6aL,0x555665655aaaL,0x569665a65a56L,0x6aa6a6aa9a56L,0xaaaaaaaa9a5aL,0x5556556559aaL,0x569665a65a55L,
        0x6aa6a6a65a56L,0xaaaaaaaa9a5aL,0x5556556559aaL,0x569665a65a55L,0x5aa6a6a65a56L,0x6aaaa6aa9a5aL,0x5556556555aaL,0x569665a65a55L,0x5aa665a65a56L,0x6aaaa6aa9a5aL,
        0x55555565556aL,0x555665665a55L,0x5aa665a65a56L,0x6aaaa6aa9a5aL,0x55555565556aL,0x555665665a55L,0x5aa665a65a56L,0x6aaaa6aa9a5aL,0x55555555556aL,0x555665665a55L,
        0x5aa665a65a56L,0x6aaaa6aa9a5aL,0x55555555556aL,0x555665655a55L,0x5aa665a65a56L,0x6aa6a6aa9a5aL,0x55555555456aL,0x555655655a55L,0x5a9665a65a56L,0x6aa6a6a69a56L,
        0x55555555456aL,0x555655655a55L,0x569665a65a56L,0x6aa6a6a65a56L,0x55555155455aL,0x555655655955L,0x569665a65a55L,0x5aa6a5a65a56L,0x15555155455aL,0x555555655555L,
        0x569665665a55L,0x5aa665a65a56L,0x15555155455aL,0x555555655515L,0x555665665a55L,0x5aa665a65a56L,0x15555155455aL,0x555555555515L,0x555665665a55L,0x5aa665a65a56L,
        0x15555155455aL,0x555555555515L,0x555665665a55L,0x5aa665a65a56L,0x15555155455aL,0x555555555515L,0x555655655a55L,0x5aa665a65a56L,0x15515155455aL,0x555555554515L,
        0x555655655a55L,0x5a9665a65a56L,0x15515151455aL,0x555551554515L,0x555655655a55L,0x569665a65a56L,0x155151510556L,0x555551554505L,0x555655655955L,0x569665665a55L,
        0x155110510556L,0x155551554505L,0x555555655555L,0x569665665a55L,0x55110510556L,0x155551554505L,0x555555555515L,0x555665665a55L,0x55110510556L,0x155551554505L,
        0x555555555515L,0x555665665a55L,0x55110510556L,0x155551554505L,0x555555555515L,0x555655655a55L,0x55110510556L,0x155551554505L,0x555555555515L,0x555655655a55L,
        0x55110510556L,0x155151514505L,0x555555554515L,0x555655655a55L,0x54110510556L,0x155151510505L,0x555551554515L,0x555655655a55L,0x14110110556L,0x155110510501L,
        0x555551554505L,0x555555655555L,0x14110110555L,0x155110510501L,0x555551554505L,0x555555555555L,0x14110110555L,0x55110510501L,0x155551554505L,0x555555555555L,
        0x110110555L,0x55110510501L,0x155551554505L,0x555555555515L,0x110110555L,0x55110510501L,0x155551554505L,0x555555555515L,0x100100555L,0x55110510501L,
        0x155151514505L,0x555555555515L,0x100100555L,0x54110510501L,0x155151514505L,0x555551554515L,0x100100555L,0x54110510501L,0x155150510505L,0x555551554515L,
        0x100100555L,0x14110110501L,0x155110510505L,0x555551554505L,0x100055L,0x14110110500L,0x155110510501L,0x555551554505L,0x55L,0x14110110500L,
        0x55110510501L,0x155551554505L,0x55L,0x110110500L,0x55110510501L,0x155551554505L,0x15L,0x100110500L,0x55110510501L,0x155551554505L,
        0x555555555515L};
    /** 节气 on this 公历 date, or null. */
    static String term(LocalDate d){
        int y=d.getYear()-1900;
        if(y<0||y>=TERM_DATA.length)return null;
        for(int i=d.getMonthValue()*2-2,end=i+2;i<end;i++)
            if(d.getDayOfMonth()==TERM_BASE[i]+(int)(TERM_DATA[y]>>2*i&3))return TERMS[i];
        return null;
    }
    /** Traditional 农历 festival on this date, or null; leap months have none. */
    static String festival(LocalDate d){
        int[] l=of(d);if(l==null)return null;
        // 除夕 is the day before 正月初一, whether 腊月 has 29 or 30 days
        if(l[1]==11&&l[2]>=29){int[] next=of(d.plusDays(1));if(next==null||next[0]!=l[0])return "除夕";}
        if(l[3]==1)return null;
        switch((l[1]+1)*100+l[2]){
            case 101:return "春节";
            case 115:return "元宵";
            case 202:return "龙抬头";
            case 505:return "端午";
            case 707:return "七夕";
            case 715:return "中元";
            case 815:return "中秋";
            case 909:return "重阳";
            case 1208:return "腊八";
            default:return null;
        }
    }
}
