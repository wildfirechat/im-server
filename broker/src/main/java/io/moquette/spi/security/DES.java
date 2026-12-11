package io.moquette.spi.security;

import io.netty.util.internal.StringUtil;

import javax.crypto.*;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class DES {
	private static String Encrypt_Password = "abcdefgh";
    private static byte[] iv = { 1, 2, 3, 4, 5, 6, 7, 8 };

    public static void setEncryptPassword(String encrypt_Password) {
        if(!StringUtil.isNullOrEmpty(encrypt_Password)) {
            if(encrypt_Password.length() < 8) {
                encrypt_Password = encrypt_Password+Encrypt_Password;
            }
            if(encrypt_Password.length() > 8) {
                encrypt_Password = encrypt_Password.substring(0, 8);
            }
            Encrypt_Password = encrypt_Password;
        }
    }

    public static String decryptDES(String decryptString) throws Exception {
        return decryptDES(decryptString, Encrypt_Password);
    }

    public static String decryptDES(String decryptString, String encryptPassword) throws Exception {
        if(encryptPassword.length() > 8)
            encryptPassword = encryptPassword.substring(0, 8);
        byte[] byteMi = Base64.getDecoder().decode(decryptString);
        IvParameterSpec zeroIv = new IvParameterSpec(iv);
        SecretKeySpec key = new SecretKeySpec(encryptPassword.getBytes(), "DES");
        Cipher cipher = Cipher.getInstance("DES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key, zeroIv);
        byte decryptedData[] = cipher.doFinal(byteMi);

        return new String(decryptedData, StandardCharsets.UTF_8);
    }

    public static String encryptDES(String encryptString) throws Exception {
        return encryptDES(encryptString, Encrypt_Password);
    }

    public static String encryptDES(String encryptString, String encryptPassword) throws Exception {
        if(encryptPassword.length() > 8)
            encryptPassword = encryptPassword.substring(0, 8);
        IvParameterSpec zeroIv = new IvParameterSpec(iv);
        SecretKeySpec key = new SecretKeySpec(encryptPassword.getBytes(), "DES");
        Cipher cipher = Cipher.getInstance("DES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, key, zeroIv);
        byte[] encryptedData = cipher.doFinal(encryptString.getBytes());
        return new String(Base64.getEncoder().encode(encryptedData), StandardCharsets.UTF_8);
    }
}
