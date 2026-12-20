package ru.swipecontrol;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.hardware.display.DisplayManager;
import android.view.Display;
import java.util.Locale;

final class AppLaunch {
    static boolean selectable(Context c,String pkg){
        if(pkg.equals(c.getPackageName())||pkg.equals("android")||pkg.equals("ru.q05.clusterbridge"))return false;
        String n=pkg.toLowerCase(Locale.ROOT);
        if(n.contains("systemui")||n.contains("cluster")||n.contains("meter")||n.contains("instrument")||n.contains("incall")||n.contains("launcher")||n.contains("settings")||n.contains("vehicle"))return false;
        PackageManager pm=c.getPackageManager();
        for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),0))
            if(pkg.equals(r.activityInfo.packageName))return false;
        return pm.getLaunchIntentForPackage(pkg)!=null;
    }
    static String launch(Context c,Config cfg,int role){
        DisplayManager dm=c.getSystemService(DisplayManager.class);
        Display d=dm.getDisplay(cfg.id(role));
        if(role==Route.RIGHT && !cfg.matches(Route.LEFT,dm.getDisplay(cfg.id(Route.LEFT))))return "Назначьте приборку для исключения её из маршрута";
        String error=LaunchPolicy.check(role,cfg.id(role),cfg.id(Route.CENTER),cfg.id(Route.LEFT),
            d==null?"":d.getName(),d!=null&&(d.getFlags()&Display.FLAG_PRIVATE)!=0,cfg.matches(role,d));
        if(error!=null)return error;
        String pkg=cfg.selected();
        if(pkg.isEmpty()||!cfg.allowed().contains(pkg)||!selectable(c,pkg))return "Выберите разрешённое приложение";
        PackageManager pm=c.getPackageManager();
        if(role==Route.RIGHT&&!pm.hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS))return "Android не заявил поддержку запуска на дополнительных дисплеях";
        Intent i=pm.getLaunchIntentForPackage(pkg);
        if(i==null)return "Приложение недоступно";
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try{
            ActivityManager am=c.getSystemService(ActivityManager.class);
            if(!am.isActivityStartAllowedOnDisplay(c,d.getDisplayId(),i))return "Android запретил запуск на дисплее #"+d.getDisplayId();
            c.startActivity(i,ActivityOptions.makeBasic().setLaunchDisplayId(d.getDisplayId()).toBundle());
            cfg.requested(role);
            cfg.report("Запрос запуска "+pkg+" на #"+d.getDisplayId()+" отправлен. Проверьте экран.");
            return null;
        }catch(RuntimeException e){return "Запуск не разрешён: "+e.getClass().getSimpleName();}
    }
}
