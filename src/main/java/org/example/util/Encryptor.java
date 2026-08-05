package org.example.util;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.spec.SecretKeySpec;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;

@Slf4j
public class Encryptor {

    private static Cipher cipher;
    static {
        try {
            cipher = Cipher.getInstance("AES");
        } catch (NoSuchAlgorithmException | NoSuchPaddingException e) {
            log.error("unable to create cipher, {}", e.getMessage());
        }
    }

    public static String encrypt(String text, String keyStr) {
        if(keyStr == null || keyStr.length() != 16) {
            log.error("invalid encrypt key provided, falling back to masking");
            return fallbackToMasking(text);
        }

        try {
            Key aesKey = new SecretKeySpec(keyStr.getBytes(), "AES");
            cipher.init(Cipher.ENCRYPT_MODE, aesKey);
            return Arrays.toString(cipher.doFinal(text.getBytes()));
        } catch (Exception e) {
            log.error("fallback to masking due to failure in encryption: {}", e.getMessage());
            return fallbackToMasking(text);
        }
    }

    private static String fallbackToMasking(String text) {
        return text.replaceAll("\\S", "*");
    }

}
