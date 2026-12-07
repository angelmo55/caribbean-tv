package com.angel.caribbeantv;
import android.content.Context;
final class Words {
 static String get(Context c,String pt,String es,String en){String lang=c.getSharedPreferences("luma",0).getString("lang","pt");return "es".equals(lang)?es:"en".equals(lang)?en:pt;}
}
