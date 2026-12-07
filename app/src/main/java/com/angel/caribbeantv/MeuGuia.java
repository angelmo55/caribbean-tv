package com.angel.caribbeantv;

import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import java.util.*;
import java.util.regex.*;

/** Reads the public per-channel schedule. No scripts, ads, WebView or login. */
final class MeuGuia {
 private static final TimeZone ZONE=TimeZone.getTimeZone("America/Sao_Paulo");
 private static final Pattern DAY=Pattern.compile("(?:^|\\D)([0-3]?\\d)/([01]?\\d)(?:/(20\\d{2}))?(?:\\D|$)");
 private static final Pattern CLOCK=Pattern.compile("^([0-2]?\\d):([0-5]\\d)$");
 static List<SaimoGuide.Programme> parse(String html,String code,long now){
  List<SaimoGuide.Programme> out=new ArrayList<>();if(html==null||html.length()>3000000||!code.matches("[A-Za-z0-9_-]+"))return out;
  Document doc=Jsoup.parse(html);Element banner=doc.selectFirst("#canal_header .logo_canal");
  if(banner==null||!banner.hasClass("canal_"+code.toLowerCase(Locale.ROOT)))return out;
  List<SaimoGuide.Programme> all=new ArrayList<>();Set<Long> seen=new HashSet<>();Calendar day=null;
  for(Element li:doc.select("li")){
   if(li.hasClass("subheader")){day=parseDay(li.text(),now);continue;}
   if(day==null)continue;Element time=li.selectFirst(".lileft.time"),title=li.selectFirst("h2");if(time==null||title==null)continue;
   Matcher clock=CLOCK.matcher(time.text().trim());String label=title.text().trim();if(!clock.matches()||label.isEmpty()||label.length()>600)continue;
   int hour=Integer.parseInt(clock.group(1)),minute=Integer.parseInt(clock.group(2));if(hour>23)continue;
   Calendar date=(Calendar)day.clone();date.set(Calendar.HOUR_OF_DAY,hour);date.set(Calendar.MINUTE,minute);long start=date.getTimeInMillis();
   if(seen.add(start))all.add(new SaimoGuide.Programme(label,start,0));
  }
  Collections.sort(all,(a,b)->Long.compare(a.start,b.start));
  // End time is inferred only from the next real programme; the terminal row is not invented.
  for(int i=0;i+1<all.size();i++){SaimoGuide.Programme a=all.get(i),b=all.get(i+1);if(b.start>now&&a.start<now+86400000L&&b.start>a.start&&b.start-a.start<=24*3600000L)out.add(new SaimoGuide.Programme(a.title,a.start,b.start));if(out.size()>=180)break;}
  return out;
 }
 private static Calendar parseDay(String label,long now){Matcher m=DAY.matcher(label);if(!m.find())return null;int d=Integer.parseInt(m.group(1)),month=Integer.parseInt(m.group(2))-1;Calendar current=Calendar.getInstance(ZONE);current.setTimeInMillis(now);int year=m.group(3)==null?current.get(Calendar.YEAR):Integer.parseInt(m.group(3));Calendar best=null;long nearest=Long.MAX_VALUE;
  for(int y=year-(m.group(3)==null?1:0);y<=year+(m.group(3)==null?1:0);y++){try{Calendar c=Calendar.getInstance(ZONE);c.clear();c.setLenient(false);c.set(y,month,d,0,0,0);long distance=Math.abs(c.getTimeInMillis()-now);if(distance<nearest){nearest=distance;best=c;}}catch(IllegalArgumentException ignored){}}
  return nearest<=16*86400000L?best:null;
 }
}
