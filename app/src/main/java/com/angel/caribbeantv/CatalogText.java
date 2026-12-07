package com.angel.caribbeantv;
import java.io.*;
final class CatalogText {
 static String read(SaimoCatalog.ReaderFetcher cache,String url,int limit)throws Exception{
  try(Reader in=cache.open(url,limit)){StringBuilder value=new StringBuilder();char[] buffer=new char[8192];for(int n;(n=in.read(buffer))!=-1;){if(value.length()+n>limit)throw new IOException("Resposta muito grande");value.append(buffer,0,n);}return value.toString();}
 }
}
