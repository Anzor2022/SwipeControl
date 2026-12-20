package ru.swipecontrol;
import android.content.*;
import android.provider.Settings;

public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent){
        String a=intent.getAction();
        if(!Intent.ACTION_BOOT_COMPLETED.equals(a)&&!Intent.ACTION_MY_PACKAGE_REPLACED.equals(a))return;
        Config cfg=new Config(c);
        cfg.log(a+"; автозапуск="+cfg.boot()+"; панель="+cfg.panelEnabled()+"; overlay="+Settings.canDrawOverlays(c));
        if(!cfg.boot()||!cfg.panelEnabled()||!Settings.canDrawOverlays(c))return;
        try{c.startForegroundService(new Intent(c,PanelService.class));}
        catch(RuntimeException e){cfg.report("Автозапуск отклонён: "+e.getClass().getSimpleName());}
    }
}
