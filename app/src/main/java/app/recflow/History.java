package app.recflow;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

final class History {
    // Pre-0.2.5 keys are plain timestamps. Keep them as user notes.
    static final String LIMIT="historyLimit";
    static int limit(Context c){ return Home.prefs(c).getInt(LIMIT,50); }
    static long time(String id){return Long.parseLong(id.startsWith("d")?id.substring(1):id);}
    static List<String> automatic(SharedPreferences db){
        List<String> keys=new ArrayList<>();
        for(String id:db.getAll().keySet()) if(id.startsWith("d")) keys.add(id);
        keys.sort(Comparator.comparingLong(History::time));
        return keys;
    }
    static void trim(SharedPreferences.Editor edit,List<String> keys,int keep){
        for(int i=0;i<keys.size()-keep;i++) edit.remove(keys.get(i));
    }
    static synchronized void dictate(Context c,String value){
        SharedPreferences db=Home.notes(c);
        List<String> keys=automatic(db);
        long now=System.currentTimeMillis();
        if(!keys.isEmpty())now=Math.max(now,time(keys.get(keys.size()-1))+1);
        SharedPreferences.Editor edit=db.edit();
        trim(edit,keys,limit(c)-1);
        edit.putString("d"+now,value).apply();
    }
    static synchronized void manual(Context c,String id,String value){
        SharedPreferences db=Home.notes(c);
        long stamp=id.isEmpty()?System.currentTimeMillis():time(id);
        while(!id.equals(""+stamp)&&db.contains(""+stamp))stamp++;
        SharedPreferences.Editor edit=db.edit();
        if(id.startsWith("d"))edit.remove(id);
        edit.putString(""+stamp,value).apply();
    }
    static synchronized void setLimit(Context c,int count){
        if(count<1)throw new IllegalArgumentException();
        Home.prefs(c).edit().putInt(LIMIT,count).apply();
        SharedPreferences db=Home.notes(c);
        SharedPreferences.Editor edit=db.edit();
        trim(edit,automatic(db),count);
        edit.apply();
    }
}
