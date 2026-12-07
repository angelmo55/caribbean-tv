package com.angel.caribbeantv;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;
/** Bounded on-disk cache; large provider text never becomes one in-memory String. */
final class CatalogDisk implements SaimoCatalog.ReaderFetcher {
 interface Opener {InputStream open(String url,int limit)throws Exception;}
 private final File directory;private final Opener opener;private final long ttl,budget;
 CatalogDisk(File directory,Opener opener){this(directory,opener,900000L,256L*1024*1024);}
 CatalogDisk(File directory,Opener opener,long ttl,long budget){this.directory=directory;this.opener=opener;this.ttl=ttl;this.budget=budget;directory.mkdirs();}
 @Override public synchronized Reader open(String url,int limit)throws Exception{
  byte[] bytes=java.security.MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8));StringBuilder name=new StringBuilder();for(byte b:bytes)name.append(String.format(Locale.ROOT,"%02x",b));File target=new File(directory,name+".txt"),part=new File(directory,name+".part");long now=System.currentTimeMillis();
  if(target.isFile()&&target.length()<=limit&&now-target.lastModified()<ttl)return reader(target);
  try{
   long free=directory.getUsableSpace();if(free>0&&free<2*1024*1024)throw new IOException("Espaço insuficiente para o catálogo temporário");
   try(InputStream in=opener.open(url,limit);OutputStream out=new BufferedOutputStream(new FileOutputStream(part),32768)){byte[] buffer=new byte[32768];long total=0;for(int n;(n=in.read(buffer))!=-1;){total+=n;if(total>limit||total>budget)throw new IOException("Catálogo excedeu o limite seguro de armazenamento");out.write(buffer,0,n);}}
   if(part.length()==0)throw new IOException("Catálogo vazio");if(!part.renameTo(target))throw new IOException("Não foi possível salvar o catálogo temporário");target.setLastModified(now);trim(target);return reader(target);
  }catch(Exception error){part.delete();if(target.isFile()&&target.length()<=limit&&now-target.lastModified()<7*86400000L)return reader(target);throw error;}
 }
 private Reader reader(File file)throws IOException{return new BufferedReader(new InputStreamReader(new FileInputStream(file),StandardCharsets.UTF_8),32768);}
 private void trim(File keep){File[] files=directory.listFiles((dir,name)->name.endsWith(".txt"));if(files==null)return;long bytes=0;for(File f:files)bytes+=f.length();Arrays.sort(files,Comparator.comparingLong(File::lastModified));for(File f:files){if(bytes<=budget)break;if(f.equals(keep))continue;long size=f.length();if(f.delete())bytes-=size;}}
 @Override public synchronized void clear(){File[] files=directory.listFiles();if(files!=null)for(File f:files)if(f.getName().endsWith(".txt")||f.getName().endsWith(".part"))f.delete();}
}
