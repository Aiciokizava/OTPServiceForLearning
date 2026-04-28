package com.promoit.otp.util;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {
    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(10));
    }

    public static boolean verify(String plain, String hash) {
        try { return BCrypt.checkpw(plain, hash); }
        catch (Exception e) { return false; }
    }
}
