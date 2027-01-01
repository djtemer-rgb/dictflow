package app.recflow;

import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;
import java.nio.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Vault {
    static final String GROQ="https://api.groq.com/openai/v1/audio/transcriptions",MODEL="whisper-large-v3-turbo";
    static final String ALIAS="DictFlow.providers.v1";
    final SharedPreferences db;
    Vault(Context c){db=c.getSharedPreferences("providers",0);}
    String active(){return db.getString("active","");}
    void select(String id){db.edit().putString("active",id).apply();}
    Set<String> ids(){
        Set<String> ids=new TreeSet<>(db.getAll().keySet());ids.remove("active");ids.add("groq");return ids;
    }
    void remove(String id){
        var e=db.edit().remove(id);
        if(id.equals(active()))e.remove("active");
        e.apply();
    }
    private synchronized SecretKey key() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return g.generateKey();
    }
    JSONObject get(String id)throws Exception{
        if(!db.contains(id))return new JSONObject().put("name","Groq").put("url",GROQ).put("model",MODEL);
        String[] parts=db.getString(id,"").split(":");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(parts[0],2)));
        c.updateAAD(id.getBytes(UTF_8));
        return new JSONObject(new String(c.doFinal(Base64.decode(parts[1],2)),UTF_8));
    }
    void save(String id,JSONObject data)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());c.updateAAD(id.getBytes(UTF_8));
        byte[] enc=c.doFinal(data.toString().getBytes(UTF_8));
        db.edit().putString(id,Base64.encodeToString(c.getIV(),2)+":"+Base64.encodeToString(enc,2)).apply();
    }
    static URL url(String raw)throws Exception{
        URL u=new URI(raw).toURL();
        if(!u.getProtocol().equals("https")||u.getHost().isEmpty()||u.getUserInfo()!=null||u.getRef()!=null||u.getQuery()!=null)throw new IOException();
        return u;
    }
    static String transcribe(JSONObject profile,float[] samples,int n,String lang)throws Exception{
        String boundary="DictFlow"+UUID.randomUUID();
        StringBuilder head=new StringBuilder();
        for(String k:new String[]{"model","language","response_format","prompt"}){
            String val=k.equals("language")?lang:k.equals("response_format")?"json":profile.optString(k);
            if(!val.isEmpty())head.append("--"+boundary+"\r\nContent-Disposition: form-data; name=\""+k+"\"\r\n\r\n"+val+"\r\n");
        }
        head.append("--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\"speech.wav\"\r\nContent-Type: audio/wav\r\n\r\n");
        byte[] begin=head.toString().getBytes(UTF_8),end=("\r\n--"+boundary+"--\r\n").getBytes(UTF_8);
        ByteBuffer wav=ByteBuffer.allocate(44+n*2).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(UTF_8)).putInt(36+2*n).put("WAVEfmt ".getBytes(UTF_8)).putInt(16)
            .putShort((short)1).putShort((short)1).putInt(16000).putInt(32000).putShort((short)2).putShort((short)16)
            .put("data".getBytes(UTF_8)).putInt(2*n);
        for(int i=0;i<n;i++)wav.putShort((short)(samples[i]*32767));
        HttpURLConnection conn=(HttpURLConnection)url(profile.getString("url")).openConnection();
        try{
            conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(12000);conn.setReadTimeout(35000);
            conn.setRequestMethod("POST");conn.setDoOutput(true);conn.setFixedLengthStreamingMode(begin.length+wav.capacity()+end.length);
            conn.setRequestProperty("Authorization","Bearer "+profile.getString("key"));
            conn.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
            try(OutputStream out=conn.getOutputStream()){out.write(begin);out.write(wav.array());out.write(end);}
            int code=conn.getResponseCode();
            if(code!=200)throw new IOException("HTTP "+code);
            try(InputStream in=conn.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096];int r;
                while((r=in.read(buf))>=0){if(bytes.size()+r>512000)throw new IOException();bytes.write(buf,0,r);}
                String text=new JSONObject(bytes.toString("UTF-8")).getString("text").trim();
                if(text.isEmpty())throw new IOException();return text;
            }
        }finally{conn.disconnect();}
    }
}
