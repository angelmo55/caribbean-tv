package com.angel.caribbeantv;
import java.nio.file.*;import java.util.*;import java.text.*;import org.json.*;
public final class UpdateTests {
 static int checks;static void ok(boolean result,String name){if(!result)throw new AssertionError(name);checks++;System.out.println("OK · "+name);}
 static long instant(String s)throws Exception{return new SimpleDateFormat("yyyy-MM-dd HH:mm Z",Locale.ROOT).parse(s).getTime();}
 static String html(String code,String rows){return "<div id='canal_header'><div class='logo_canal canal_"+code.toLowerCase(Locale.ROOT)+"'></div><h1>Canal</h1></div><ul>"+rows+"</ul>";}
 static String day(String date){return "<li class='subheader devicepadding'>dia, "+date+"</li>";}
 static String item(String time,String title){return "<li><a><div class='lileft time'>"+time+"</div><div><h2>"+title+"</h2></div></a></li>";}
 public static void main(String[] ignored)throws Exception{
  String config=new String(Files.readAllBytes(Paths.get("tests/fixtures/guide-config.txt")),"UTF-8");
  ok(SaimoGuide.meuGuiaUrl(config,"AMC").endsWith("/MGM"),"AMC maps to its actual MeuGuia code");
  ok(SaimoGuide.meuGuiaUrl(config,"AMC FHD").endsWith("/MGM"),"Channel quality suffix maps to same guide");
  ok(SaimoGuide.meuGuiaUrl(config,"AMC Brasil HD").endsWith("/MGM"),"Reverse XMLTV alias does not lose page mapping");
  ok(SaimoGuide.meuGuiaUrl(config,"History Channel 4K").endsWith("/HIS"),"History alternate name maps correctly");
  ok(SaimoGuide.meuGuiaUrl(config,"Canal inexistente").isEmpty(),"Unmapped channel never uses another channel schedule");
  String history=new String(Files.readAllBytes(Paths.get("tests/fixtures/meuguia-HIS.html")),"UTF-8"),amc=new String(Files.readAllBytes(Paths.get("tests/fixtures/meuguia-MGM.html")),"UTF-8");
  long fixtureTime=instant("2026-11-20 23:30 -0300");
  List<SaimoGuide.Programme> h=MeuGuia.parse(history,"HIS",fixtureTime),a=MeuGuia.parse(amc,"MGM",fixtureTime);
  ok(h.size()>10,"Real History HTML returns native guide rows");ok(a.size()>5,"Real AMC HTML returns native guide rows");
  ok(h.get(0).start<=fixtureTime&&h.get(0).end>fixtureTime,"History current programme includes test clock");
  ok(a.get(0).start<=fixtureTime&&a.get(0).end>fixtureTime,"AMC current programme includes test clock");
  ok(MeuGuia.parse(history,"MGM",fixtureTime).isEmpty(),"Wrong-channel HTML is rejected");
  String sample=html("HIS",day("20/11")+item("23:20","Filme &amp; ação")+day("21/11")+item("00:30","Programa seguinte")+item("02:00","Último programa"));
  List<SaimoGuide.Programme> p=MeuGuia.parse(sample,"HIS",fixtureTime);
  ok(p.size()==2,"Final row has no invented end time");ok(p.get(0).title.equals("Filme & ação"),"HTML entities decoded without displaying tags");
  ok(p.get(0).end==instant("2026-11-21 00:30 -0300"),"Date changes at midnight with São Paulo timezone");
  ok(p.get(0).end-p.get(0).start==70*60000L,"Cross-midnight programme duration stays positive");
  String newYear=html("HIS",day("31/12")+item("23:40","Virada")+day("01/01")+item("00:20","Ano novo")+item("01:00","Depois"));
  p=MeuGuia.parse(newYear,"HIS",instant("2027-01-01 00:00 -0300"));ok(p.size()==2&&p.get(0).start==instant("2026-12-31 23:40 -0300"),"Missing year inferred correctly at New Year");
  ok(MeuGuia.parse(sample,"HIS",instant("2026-12-21 23:30 -0300")).isEmpty(),"Old page never presented as current guide");
  String bad=html("HIS",day("31/02")+item("12:00","Inválido")+item("13:00","Inválido"));ok(MeuGuia.parse(bad,"HIS",fixtureTime).isEmpty(),"Invalid calendar day rejected");
  bad=html("HIS",day("20/11")+item("27:30","Inválido")+item("23:20","Válido")+day("21/11")+item("00:30","Seguinte"));ok(MeuGuia.parse(bad,"HIS",fixtureTime).size()==1,"Invalid hour ignored");
  bad=html("HIS",day("20/11")+"<!--"+item("22:00","Comentário falso")+"-->"+item("23:20","Real")+day("21/11")+item("00:30","Próximo"));ok(MeuGuia.parse(bad,"HIS",fixtureTime).get(0).title.equals("Real"),"Commented server template rows never become programmes");
  bad=html("HIS",day("20/11")+item("23:20","Real")+item("23:20","Duplicado")+day("21/11")+item("00:30","Próximo"));ok(MeuGuia.parse(bad,"HIS",fixtureTime).size()==1,"Duplicate start times do not create duplicate guide rows");
  final int[] pageCalls={0};SaimoCatalog catalog=new SaimoCatalog((url,limit)->{if(url.endsWith("guia.txt"))return config;if(url.endsWith("/MGM")){pageCalls[0]++;return amc;}throw new java.io.IOException("Unexpected feed");});
  // Use a broad timeless deterministic two-day fixture for the live clock of this test run.
  Calendar now=Calendar.getInstance(TimeZone.getTimeZone("America/Sao_Paulo"));SimpleDateFormat fmt=new SimpleDateFormat("dd/MM",Locale.ROOT);fmt.setTimeZone(now.getTimeZone());String today=fmt.format(now.getTime());now.add(Calendar.DAY_OF_MONTH,1);String tomorrow=fmt.format(now.getTime());String live=html("MGM",day(today)+item("00:00","Agora")+day(tomorrow)+item("00:00","Amanhã")+item("12:00","Depois"));
  SaimoCatalog guide=new SaimoCatalog((url,limit)->{if(url.endsWith("guia.txt"))return config;if(url.endsWith("/MGM")){pageCalls[0]++;return live;}throw new java.io.IOException("Unexpected fallback");});
  SaimoCatalog.Guide g=guide.guide("AMC");ok(!g.programmes.isEmpty()&&g.source.equals("MeuGuia"),"Catalogue integrates website parser before slow XML feeds");guide.guide("AMC");ok(pageCalls[0]==1,"Guide cache avoids duplicate per-channel download");
  SaimoCatalog fallback=new SaimoCatalog((url,limit)->{if(url.endsWith("guia.txt"))return "meuguia\tAMC\tMGM\nfeed\t-\thttps://test.invalid/guide.xml";if(url.endsWith("/MGM"))return "<h1>indisponível</h1>";SimpleDateFormat xmlDate=new SimpleDateFormat("yyyyMMddHHmmss Z",Locale.ROOT);return "<tv><channel id='AMC'/><programme channel='AMC' start='"+xmlDate.format(new Date(System.currentTimeMillis()-60000))+"' stop='"+xmlDate.format(new Date(System.currentTimeMillis()+3600000))+"'><title>Reserva XMLTV</title></programme></tv>";});
  ok(fallback.guide("AMC").source.equals("XMLTV"),"XMLTV fallback survives website markup change");
  SaimoCatalog all=new SaimoCatalog((url,limit)->{StringBuilder b=new StringBuilder();for(int i=0;i<35;i++)b.append("f\tFilme "+i+"\tF\t2026\t/poster.jpg\n");b.append("f\tFilme 0\tF\t2026\t/poster.jpg\n");return b.toString();});ok(all.highlights().size()==35,"All unique highlights retained beyond old twelve-title limit");
  HighlightRotation r=new HighlightRotation();r.reset(3,0);ok(!r.ready(7999,true,true,false,false,true),"Carousel waits its full interval");ok(r.ready(8000,true,true,false,false,true),"Carousel advances after eight idle seconds");ok(r.step(1,8000)==1&&r.step(1,16000)==2&&r.step(1,24000)==0,"Carousel cycles all highlights and wraps");ok(r.step(-1,25000)==2,"Manual previous wraps backward");
  r.reset(3,0);ok(!r.ready(8000,true,true,false,true,true),"Focused watch button blocks automatic title change");ok(!r.ready(16000,false,true,false,false,true),"Paused Activity blocks rotation");ok(!r.ready(24000,true,false,false,false,true),"User can disable carousel");ok(!r.ready(32000,true,true,true,false,true),"Pending metadata does not accumulate rotations");ok(!r.ready(40000,true,true,false,false,false),"Offscreen hero performs no rotations");
  r.reset(3,0);r.interacted(7000);ok(!r.ready(16000,true,true,false,false,true)&&r.ready(19000,true,true,false,false,true),"Navigation holds carousel for twelve seconds");
  r.reset(1,0);ok(!r.ready(50000,true,true,false,false,true),"Single highlight does not spin");r.reset(0,0);ok(r.step(1,0)==-1,"Empty carousel is safe");
  System.out.println("PASS: "+checks+" EPG integration / dates / channel mapping / carousel checks.");
 }
}
