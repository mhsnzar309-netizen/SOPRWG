package net.soprwg;

import android.content.Context;
import android.security.keystore.*;
import android.util.AtomicFile;
import java.io.*;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Vault {
    final AtomicFile file;
    final SecretKey key;
    Vault(Context c) throws Exception {
        file=new AtomicFile(new File(c.getNoBackupFilesDir(),"profiles.bin"));
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        String alias="profiles-v2";
        if(!ks.containsAlias(alias)){
            KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build());
            gen.generateKey();
        }
        key=(SecretKey)ks.getKey(alias,null);
    }
    JSONObject read() throws Exception {
        if(!file.getBaseFile().exists())return new JSONObject();
        byte[] raw=file.readFully();
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,raw,0,12));
        return new JSONObject(new String(c.doFinal(raw,12,raw.length-12),UTF_8));
    }
    void save(JSONObject data) throws Exception {
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,key);
        byte[] bytes=c.doFinal(data.toString().getBytes(UTF_8));
        FileOutputStream out=file.startWrite();
        try {out.write(c.getIV());out.write(bytes);file.finishWrite(out);}
        catch(Exception e){file.failWrite(out);throw e;}
    }
}
