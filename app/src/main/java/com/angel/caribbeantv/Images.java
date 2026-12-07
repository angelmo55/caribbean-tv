package com.angel.caribbeantv;
import android.graphics.*;import android.widget.ImageView;import android.util.LruCache;import java.util.concurrent.*;import java.io.*;import java.util.*;
final class Images {
 private static final ExecutorService pool=Executors.newFixedThreadPool(2);
 private static final LruCache<String,Bitmap> cache=new LruCache<String,Bitmap>(20*1024*1024){@Override protected int sizeOf(String k,Bitmap b){return b.getByteCount();}};
 private static final LruCache<String,String> thumbnails=new LruCache<>(128);
 static void item(ImageView image,org.json.JSONObject item){String url=ChannelArtwork.image(item);if(PlaybackRoutes.isWeb(url)){load(image,url);return;}String id=item.optString("_tmdbId");if(!id.matches("[0-9]+")){load(image,url);return;}String key=Tmdb.kind(item)+":"+id,cached=thumbnails.get(key);if(cached!=null){load(image,cached);return;}String pending="metadata:"+key;if(pending.equals(image.getTag()))return;image.setTag(pending);image.setImageResource(R.drawable.logo);pool.execute(()->{if(!pending.equals(image.getTag()))return;String poster="";try{poster=App.instance.repo.tmdb.enrich(item).optString("poster");}catch(Exception ignored){}thumbnails.put(key,poster);final String resolved=poster;App.instance.main.post(()->{if(pending.equals(image.getTag())){try{if(PlaybackRoutes.isWeb(resolved))item.put("poster",resolved);}catch(Exception ignored){}load(image,resolved);}});});}
 static void load(ImageView view,String url){load(view,url,false);}
 static void backdrop(ImageView view,String url){load(view,url,true);}
 private static void load(ImageView image,String url,boolean hero){if(url.equals(image.getTag()))return;image.setTag(url);if(!hero)image.setImageResource(R.drawable.logo);image.setBackgroundColor(android.graphics.Color.TRANSPARENT);if(!PlaybackRoutes.isWeb(url))return;Bitmap old=cache.get(url);if(old!=null){present(image,old,hero);return;}
  pool.execute(()->{try{if(!url.equals(image.getTag()))return;Bitmap existing=cache.get(url);if(existing!=null){App.instance.main.post(()->{if(url.equals(image.getTag()))present(image,existing,hero);});return;}byte[] data=bytes(url);BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(data,0,data.length,o);o.inSampleSize=1;while(o.outWidth/o.inSampleSize>(hero?1280:500)||o.outHeight/o.inSampleSize>(hero?1280:800))o.inSampleSize*=2;o.inJustDecodeBounds=false;Bitmap bitmap=BitmapFactory.decodeByteArray(data,0,data.length,o);if(bitmap==null)return;cache.put(url,bitmap);App.instance.main.post(()->{if(url.equals(image.getTag()))present(image,bitmap,hero);});}catch(Exception ignored){}});
 }
 private static void present(ImageView image,Bitmap bitmap,boolean hero){image.setImageBitmap(bitmap);if(hero&&App.instance.prefs.getBoolean("animations",true)){image.animate().cancel();image.setAlpha(.65f);image.setScaleX(1);image.setScaleY(1);image.animate().alpha(1).setDuration(300).withEndAction(()->{if("Destaque".contentEquals(image.getContentDescription()==null?"":image.getContentDescription())&&image.isShown()&&image.hasWindowFocus())image.animate().scaleX(1.035f).scaleY(1.035f).setDuration(6500).start();}).start();}}
 private static byte[] bytes(String url)throws Exception{
  // Published channel logos are bundled so TV image hosts need not be reachable.
  String asset=ChannelArtwork.asset(url);
  if(!asset.isEmpty())try(InputStream in=App.instance.getAssets().open(asset);ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] block=new byte[8192];for(int n;(n=in.read(block))!=-1;)out.write(block,0,n);return out.toByteArray();
  }catch(FileNotFoundException ignored){}catch(IOException ignored){}
  File directory=new File(App.instance.getCacheDir(),"artwork");directory.mkdirs();byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(url.getBytes("UTF-8"));StringBuilder key=new StringBuilder();for(byte b:digest)key.append(String.format(Locale.ROOT,"%02x",b));File file=new File(directory,key.toString());if(file.isFile()&&file.length()<5000000&&System.currentTimeMillis()-file.lastModified()<7*86400000L){try(InputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);return out.toByteArray();}}
  byte[] data=Net.bytes(url,5000000);try{try(FileOutputStream out=new FileOutputStream(file)){out.write(data);}File[] all=directory.listFiles();if(all!=null){long total=0;for(File f:all)total+=f.length();if(total>40*1024*1024){Arrays.sort(all,Comparator.comparingLong(File::lastModified));for(File f:all){if(total<=32*1024*1024)break;total-=f.length();f.delete();}}}}catch(IOException ignored){}return data;
 }
 static void clear(){cache.evictAll();thumbnails.evictAll();}
}
