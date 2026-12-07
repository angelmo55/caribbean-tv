package com.angel.caribbeantv;
public final class LiveOsdTests {
 static int checks;static void ok(boolean test,String name){if(!test)throw new AssertionError(name);checks++;System.out.println("OK · "+name);}
 public static void main(String[] args){
  LiveOsd osd=new LiveOsd();osd.open(1000);
  ok(osd.channels&&osd.info,"OK opens channel drawer and programme together");
  osd.expire(5999);ok(osd.channels&&osd.info,"Drawer stays visible before five idle seconds");
  osd.expire(6000);ok(!osd.channels&&!osd.info,"Drawer and programme disappear at five seconds");
  osd.showInfo(10000);ok(osd.info&&!osd.channels,"Channel information alone does not open the channel drawer");
  osd.expire(15000);ok(!osd.info,"Programme badge times out independently of playback state");
  osd.open(20000);osd.interact(24500);osd.expire(25000);
  ok(osd.channels,"Navigating near timeout does not steal focus mid-selection");
  osd.expire(29500);ok(!osd.channels&&!osd.info,"Idle timeout restarts from last remote interaction");
  osd.open(30000);osd.showInfo(31000);ok(osd.channels,"EPG refresh never closes the drawer during channel selection");
  osd.close();ok(!osd.channels&&!osd.info&&osd.deadline==0,"Back or lifecycle stop clears transient UI and deadline");
  osd.interact(40000);ok(osd.deadline==0,"Late input cannot reopen a dismissed overlay");
  osd.open(50000);osd.expire(55000);osd.showInfo(56000);ok(!osd.channels&&osd.info,"A new channel can show fresh EPG without reopening old drawer");
  System.out.println("PASS: "+checks+" fullscreen live channel drawer / EPG timeout checks.");
 }
}
