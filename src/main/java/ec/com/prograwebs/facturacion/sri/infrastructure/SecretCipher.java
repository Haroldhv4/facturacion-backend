package ec.com.prograwebs.facturacion.sri.infrastructure;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.SecureRandom;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Component public class SecretCipher {
 private final String configuredKey;
 public SecretCipher(@Value("${app.sri.encryption-key:}")String configuredKey){this.configuredKey=configuredKey;}
 public byte[] encrypt(UUID company,byte[] clear){return crypt(company,clear,true);}
 public byte[] decrypt(UUID company,byte[] encrypted){return crypt(company,encrypted,false);}
 private byte[] crypt(UUID company,byte[] input,boolean encrypt){
  if(configuredKey.isBlank())throw new IllegalStateException("SRI encryption key is not configured");
  try{byte[] key=Base64.getDecoder().decode(configuredKey);if(key.length!=32)throw new IllegalStateException("SRI encryption key must contain 32 bytes");
   byte[] nonce=new byte[12];byte[] content=input;
   if(encrypt)new SecureRandom().nextBytes(nonce);else{if(input.length<28)throw new IllegalArgumentException("Invalid encrypted bundle");System.arraycopy(input,0,nonce,0,12);content=Arrays.copyOfRange(input,12,input.length);}
   var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(encrypt?Cipher.ENCRYPT_MODE:Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,nonce));Arrays.fill(key,(byte)0);cipher.updateAAD(company.toString().getBytes(StandardCharsets.UTF_8));byte[] result=cipher.doFinal(content);
   return encrypt?ByteBuffer.allocate(12+result.length).put(nonce).put(result).array():result;
  }catch(IllegalStateException e){throw e;}catch(Exception e){throw new IllegalArgumentException("Cannot process encrypted certificate");}
 }
}
