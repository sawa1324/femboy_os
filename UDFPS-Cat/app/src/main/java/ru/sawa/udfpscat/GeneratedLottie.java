package ru.sawa.udfpscat;

import android.content.Context;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

final class GeneratedLottie {
    private GeneratedLottie() {}

    static String json(Context systemUiContext) throws Exception {
        Context module = systemUiContext.createPackageContext("ru.sawa.udfpscat", 0);
        byte[] png;
        try (InputStream in = module.getAssets().open("fingerprint_custom.png");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
            png = out.toByteArray();
        }
        String image = Base64.encodeToString(png, Base64.NO_WRAP);
        return "{\"v\":\"5.7.8\",\"fr\":60,\"ip\":0,\"op\":60,\"w\":46,\"h\":65,\"nm\":\"UDFPS Cat\",\"ddd\":0,"
            + "\"assets\":[{\"id\":\"cat\",\"w\":48,\"h\":48,\"u\":\"\",\"p\":\"data:image/png;base64," + image + "\",\"e\":1}],"
            + "\"layers\":[{\"ddd\":0,\"ind\":1,\"ty\":2,\"nm\":\"Cat\",\"refId\":\"cat\",\"sr\":1,"
            + "\"ks\":{\"o\":{\"a\":0,\"k\":100},\"r\":{\"a\":0,\"k\":0},"
            + "\"p\":{\"a\":0,\"k\":[23,32.5,0]},\"a\":{\"a\":0,\"k\":[24,24,0]},"
            + "\"s\":{\"a\":0,\"k\":[95.8333,95.8333,100]}},\"ao\":0,\"ip\":0,\"op\":60,\"st\":0,\"bm\":0}],\"markers\":[]}";
    }
}
