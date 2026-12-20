package ru.swipecontrol;
import android.content.*;
import android.view.Display;
import android.os.SystemClock;
import java.util.*;
import java.text.SimpleDateFormat;

final class Config {
    final SharedPreferences p;
    Config(Context c) { p=c.getSharedPreferences("settings",Context.MODE_PRIVATE); }
    int id(int role) { return p.getInt("display"+role,-1); }
    String name(int role) { return p.getString("displayName"+role,""); }
    boolean matches(int role,Display d) { return d!=null && id(role)==d.getDisplayId() && name(role).equals(d.getName()); }
    void assign(int role,Display d) {
        p.edit().putInt("display"+role,d==null?-1:d.getDisplayId())
          .putString("displayName"+role,d==null?"":d.getName())
          .putInt("requested",Route.CENTER).apply();
    }
    Set<String> allowed() { return new HashSet<>(p.getStringSet("allowed", new HashSet<>())); }
    boolean panelEnabled() { return p.getBoolean("panelEnabled",false); }
    boolean boot() { return p.getBoolean("startAtBoot",true); }
    String selected() { return p.getString("selected",""); }
    int requested() { return p.getInt("requested",Route.CENTER)==Route.RIGHT?Route.RIGHT:Route.CENTER; }
    void requested(int r) { p.edit().putInt("requested",r).apply(); }
    void select(String pkg) { p.edit().putString("selected",pkg).putInt("requested",Route.CENTER).apply(); }
    void status(String msg) { p.edit().putString("status",msg).apply(); }
    void log(String msg) {
        synchronized(Config.class){
            String stamp=new SimpleDateFormat("MM-dd HH:mm:ss",Locale.ROOT).format(new Date());
            String s=p.getString("journal","")+stamp+" [uptime "+SystemClock.elapsedRealtime()/1000+"s] "+msg+"\n";
            if(s.length()>18000){int start=s.indexOf('\n',s.length()-16000);s=s.substring(start<0?s.length()-16000:start+1);}
            p.edit().putString("journal",s).apply();
        }
    }
    void report(String msg){status(msg);log(msg);}
}
