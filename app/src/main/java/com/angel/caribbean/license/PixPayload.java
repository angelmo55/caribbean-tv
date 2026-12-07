package com.angel.caribbean.license;
import java.util.Locale;
/** Static BR Code, exact amount, CRC16-CCITT. Payment must still be checked in the bank. */
public final class PixPayload {
 private static String field(String tag,String value){return tag+String.format(Locale.ROOT,"%02d",value.length())+value;}
 public static String generate(String cpf,String name,String amount){if(!cpf.matches("[0-9]{11}"))throw new IllegalArgumentException("Chave CPF inválida");if(!amount.matches("[0-9]{1,8}\\.[0-9]{2}"))throw new IllegalArgumentException("Valor inválido");String merchant=java.text.Normalizer.normalize(name,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9 ]","");if(merchant.isEmpty())throw new IllegalArgumentException("Recebedor inválido");merchant=merchant.substring(0,Math.min(25,merchant.length()));String payload=field("00","01")+field("26",field("00","br.gov.bcb.pix")+field("01",cpf))+field("52","0000")+field("53","986")+field("54",amount)+field("58","BR")+field("59",merchant)+field("60","NAO INFORMADO")+field("62",field("05","***"))+"6304";return payload+String.format(Locale.ROOT,"%04X",crc(payload));}
 public static int crc(String text){int crc=0xffff;for(byte b:text.getBytes(java.nio.charset.StandardCharsets.UTF_8)){crc^=(b&255)<<8;for(int bit=0;bit<8;bit++)crc=((crc&0x8000)!=0?(crc<<1)^0x1021:crc<<1)&0xffff;}return crc;}
 private PixPayload(){}
}
