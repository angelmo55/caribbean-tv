package com.angel.caribbeantv;
import java.io.*;import java.net.*;import javax.net.ssl.SSLException;
final class ConnectionPolicy {
 static boolean retry(Exception error){
  // Certificate failures and permanent HTTP rejections must never be bypassed.
  if(error instanceof SSLException)return false;
  return error instanceof ConnectException||error instanceof SocketTimeoutException||error instanceof UnknownHostException||error instanceof NoRouteToHostException||error instanceof EOFException||error instanceof SocketException;
 }
 static boolean retryStatus(int status){return status==408||status==429||status==502||status==503||status==504;}
}
