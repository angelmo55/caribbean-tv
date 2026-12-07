package com.angel.caribbeantv;
import com.sun.net.httpserver.*;import java.net.*;import java.io.*;import java.nio.file.*;import java.util.*;import java.util.concurrent.atomic.AtomicInteger;
public final class NetworkRecoveryTests {
 static int checks;static void ok(boolean yes,String message){if(!yes)throw new AssertionError(message);checks++;System.out.println("OK · "+message);}
 public static void main(String[] args)throws Exception{
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);AtomicInteger retry=new AtomicInteger(),denied=new AtomicInteger(),always=new AtomicInteger();
  server.createContext("/retry",exchange->{int n=retry.incrementAndGet();byte[] b=(n==1?"temporary":"catalogue-ok").getBytes("UTF-8");exchange.sendResponseHeaders(n==1?503:200,b.length);try(OutputStream out=exchange.getResponseBody()){out.write(b);}});
  server.createContext("/denied",exchange->{denied.incrementAndGet();exchange.sendResponseHeaders(403,-1);exchange.close();});
  server.createContext("/always",exchange->{always.incrementAndGet();exchange.sendResponseHeaders(503,-1);exchange.close();});server.start();String base="http://127.0.0.1:"+server.getAddress().getPort();
  try{ok(Net.text(base+"/retry",100).equals("catalogue-ok")&&retry.get()==2,"Temporary 503 retries once and returns actual catalogue");boolean fails=false;try{Net.text(base+"/denied",100);}catch(IOException e){fails=true;}ok(fails&&denied.get()==1,"403 rejection is not bypassed or retried");fails=false;try{Net.text(base+"/always",100);}catch(IOException e){fails=true;}ok(fails&&always.get()==2,"Permanent outage has bounded attempts rather than infinite loading");}finally{server.stop(0);}
  ok(ConnectionPolicy.retry(new ConnectException()),"Connection refusal gets one new connection attempt");ok(ConnectionPolicy.retry(new SocketTimeoutException()),"Connect timeout can retry");ok(!ConnectionPolicy.retry(new javax.net.ssl.SSLHandshakeException("certificate")),"TLS certificate validation remains strict");ok(!ConnectionPolicy.retry(new IOException("Resposta muito grande")),"Size guard is not treated as network recovery");
  AtomicInteger requests=new AtomicInteger();CatalogDisk store=new CatalogDisk(Files.createTempDirectory("caribbean-metadata").toFile(),(url,limit)->{if(requests.incrementAndGet()>1)throw new ConnectException("offline");return new ByteArrayInputStream("complete-provider-metadata".getBytes("UTF-8"));},-1,1000);
  String first=CatalogText.read(store,"https://provider.test/config",100);String cached=CatalogText.read(store,"https://provider.test/config",100);ok(first.equals(cached)&&cached.equals("complete-provider-metadata"),"Small metadata keeps the last complete download when network fails");
  CatalogDisk empty=new CatalogDisk(Files.createTempDirectory("caribbean-no-cache").toFile(),(url,limit)->{throw new ConnectException("offline");});boolean failed=false;try{CatalogText.read(empty,"https://provider.test/config",100);}catch(ConnectException expected){failed=true;}ok(failed,"First install without network reports real error, never invents a catalogue");
  System.out.println("PASS: "+checks+" connection recovery / persistent metadata / strict TLS checks.");
 }
}
