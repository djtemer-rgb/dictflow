package app.recflow;

import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.net.*;
import java.security.*;
import java.util.zip.GZIPInputStream;
import org.json.*;

class Pack {
    static volatile String status="";
    static volatile boolean busy;
    static File dir(Context c){return new File(c.getFilesDir(),"tiny");}
    static boolean ready(Context c){return dir(c).isDirectory();}
    static volatile boolean downloading;
    static volatile String lidStatus="";
    static boolean bilingual(Context c){return new File(dir(c),"tinylid.bin").length()==4443098;}
    static synchronized void fetchDetector(Context c,Uri uri){
        if(!ready(c)||bilingual(c)||downloading)return;
        downloading=true;lidStatus=Ui.t("Загрузка TinyLID…","Downloading TinyLID…");
        new Thread(()->{
            File tmp=new File(dir(c),"tinylid.part");
            try{
                URLConnection link=new URL("https://raw.githubusercontent.com/dkaraush/tinyasr/c2e03f26442ab2e4b9e14c3919a85eede2f86d84/models/tinylid.bin.gz").openConnection();
                link.setConnectTimeout(12000);link.setReadTimeout(20000);
                MessageDigest hash=MessageDigest.getInstance("SHA-256");int total=0;
                try(BufferedInputStream raw=new BufferedInputStream(uri==null?link.getInputStream():c.getContentResolver().openInputStream(uri))){
                    raw.mark(2);boolean zip=raw.read()==31 && raw.read()==139;raw.reset();
                    try(InputStream in=zip?new GZIPInputStream(raw,65536):raw;FileOutputStream out=new FileOutputStream(tmp)){
                        byte[] bytes=new byte[65536];int n;
                        while((n=in.read(bytes))!=-1){
                            total+=n;if(total>4443098)throw new IOException();
                            hash.update(bytes,0,n);out.write(bytes,0,n);
                        }
                    }
                }
                if(total!=4443098 || !String.format("%064x",new java.math.BigInteger(1,hash.digest())).equals("fd4535843d26625a3267b5ca269e145007c62188da718672930bb409653e64bc")
                   || !tmp.renameTo(new File(dir(c),"tinylid.bin")))throw new IOException();
                lidStatus="";
            }catch(Exception e){tmp.delete();lidStatus=Ui.t("Не удалось загрузить TinyLID. Пока используется русский.","Could not download TinyLID. Using Russian for now.");}
            finally{downloading=false;new android.os.Handler(android.os.Looper.getMainLooper()).post(Home::refresh);}
        },"DictFlow-LID").start();
    }
    static String read(Context c,String path){
        try(InputStream in=c.getAssets().open(path);Scanner s=new Scanner(in,"UTF-8")){
            return s.useDelimiter("\\A").next();
        }catch(Exception e){throw new IllegalStateException(e);}
    }
    static synchronized void install(Context c,List<Uri> local){
        if(busy||ready(c))return;
        busy=true;
        status=Ui.t("Подготовка…","Preparing…");
        new Thread(()->{
            File stage=new File(c.getFilesDir(),"incoming");
            try{
                stage.mkdirs();
                JSONArray all=new JSONObject(read(c,"model.json")).getJSONArray("sources");
                for(int i=0;i<all.length();i++){
                    JSONObject src=all.getJSONObject(i), f=src.getJSONArray("files").getJSONObject(0);
                    String name=f.getString("path");
                    status=name+"  ·  "+(i+1)+" / 3";
                    Uri uri=null;
                    if(local!=null && !local.isEmpty()){
                        for(Uri u:local){
                            try(android.database.Cursor row=c.getContentResolver().query(u,new String[]{"_display_name"},null,null,null)){
                                if(row!=null && row.moveToFirst() && row.getString(0).replaceFirst("\\.gz$","").equals(name))uri=u;
                            }
                        }
                        if(uri==null)throw new IOException(Ui.t("Выберите все три файла. Отсутствует ","Select all three files. Missing file: ")+name);
                    }
                    boolean hf=local!=null && local.isEmpty() && i==0;
                    String url=hf?"https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/en-ru-uk.tzf.gz":src.getString("url");
                    URLConnection conn=new URL(url).openConnection();
                    conn.setConnectTimeout(15000);conn.setReadTimeout(30000);
                    MessageDigest hash=MessageDigest.getInstance("SHA-256");
                    int size=f.getInt("bytes"), total=0;
                    try(BufferedInputStream raw=new BufferedInputStream(uri==null ? conn.getInputStream():c.getContentResolver().openInputStream(uri))){
                        raw.mark(2);boolean zip=raw.read()==31 && raw.read()==139;raw.reset();
                        try(InputStream in=zip?new GZIPInputStream(raw,65536):raw;
                            OutputStream out=new FileOutputStream(new File(stage,name))){
                            byte[] buf=new byte[65536];int n;
                            while((n=in.read(buf))!=-1){
                                total+=n;
                                if(total>size)throw new IOException(Ui.t("Размер ","File size for ")+name+Ui.t(" не совпадает"," does not match"));
                                hash.update(buf,0,n);out.write(buf,0,n);
                                status=name+"   "+(100*total/size)+"%";
                            }
                        }
                    }
                    if(total!=size || !String.format("%064x",new java.math.BigInteger(1,hash.digest())).equals(f.getString("sha256")))
                        throw new IOException(Ui.t("Проверьте версию файла ","Check the file version: ")+name);
                }
                if(!stage.renameTo(dir(c)))throw new IOException(Ui.t("Не удалось установить пакет","Could not install package"));
                status="";
                if(local==null||local.isEmpty())fetchDetector(c,null);
            }catch(Exception e){status=Ui.t("Ошибка установки. ","Installation failed. ")+e.getMessage();}
            finally{busy=false;}
        }).start();
    }
}
