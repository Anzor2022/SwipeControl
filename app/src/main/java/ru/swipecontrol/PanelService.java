package ru.swipecontrol;
import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;


public final class PanelService extends Service {
    private static volatile boolean visible;
    static boolean isVisible(){return visible;}
    private static final String STOP="ru.swipecontrol.STOP_PANEL";
    private static final int NOTICE=107, ORANGE=0xffff922b;
    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private TouchPanel panel;
    private TextView grip;
    private Config cfg;
    private DisplayManager dm;
    private boolean registered;
    private boolean displayRegistered;
    private final SharedPreferences.OnSharedPreferenceChangeListener observer=(p,key)->{
        if("requested".equals(key)||"selected".equals(key))updatePosition();
        if("display1".equals(key)||"displayName1".equals(key)) reconcile();
    };
    private final BroadcastReceiver wake=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            cfg.log(i.getAction());
            if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())) hidePanel();
            else reconcile();
        }
    };
    private final DisplayManager.DisplayListener displays=new DisplayManager.DisplayListener(){
        public void onDisplayAdded(int id){cfg.log("Display added #"+id);reconcile();}
        public void onDisplayRemoved(int id){cfg.log("Display removed #"+id);reconcile();}
        public void onDisplayChanged(int id){
            if(id==Display.DEFAULT_DISPLAY)reconcile();
        }
    };
    private long lastMove;
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onCreate(){
        super.onCreate();cfg=new Config(this);cfg.p.registerOnSharedPreferenceChangeListener(observer);
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("panel","Плавающая панель",NotificationManager.IMPORTANCE_LOW));
        cfg.log("Сервис создан");
        dm=getSystemService(DisplayManager.class);
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(wake,filter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(wake,filter);
        registered=true;
        dm.registerDisplayListener(displays,new Handler(Looper.getMainLooper()));
        displayRegistered=true;
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        try{
            startForeground(NOTICE,notice());
            if(intent!=null && STOP.equals(intent.getAction())){disable();return START_NOT_STICKY;}
            cfg.log("Запуск сервиса: "+(intent==null?"восстановление Android":"запрос"));
            if(!cfg.panelEnabled()){stopSelf();return START_NOT_STICKY;}
            if(!Settings.canDrawOverlays(this)){cfg.report("Нет разрешения на показ поверх приложений");stopSelf();return START_NOT_STICKY;}
            reconcile();
        }catch(RuntimeException e){
            cfg.report("Сервис не запущен: "+e.getClass().getSimpleName());stopSelf();return START_NOT_STICKY;
        }
        return START_STICKY;
    }
    private void reconcile(){
        if(!cfg.panelEnabled()||!Settings.canDrawOverlays(this)){hidePanel();stopSelf();return;}
        Display d=dm.getDisplay(Display.DEFAULT_DISPLAY);
        if(d==null||!cfg.matches(Route.CENTER,d)||LaunchPolicy.protectedName(d.getName())||cfg.id(Route.LEFT)==d.getDisplayId()){
            hidePanel();cfg.report("ГУ не назначен или недоступен");return;
        }
        if(!getSystemService(PowerManager.class).isInteractive()||d.getState()!=Display.STATE_ON){
            hidePanel();return;
        }
        if(panel==null){
            try{showPanel();}catch(RuntimeException e){hidePanel();cfg.report("Панель не восстановлена: "+e.getClass().getSimpleName());}
        }
    }
    private Notification notice(){
        PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,PanelService.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this,"panel").setSmallIcon(R.drawable.ic_swipe_foreground)
            .setContentTitle("Swipe Control").setContentText("Локальная панель · нажмите для настроек")
            .setContentIntent(open).setOngoing(true)
            .addAction(new Notification.Action.Builder(null,"Закрыть панель",stop).build()).build();
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private Point bounds(){Point p=new Point();wm.getDefaultDisplay().getSize(p);return p;}
    private GradientDrawable style(int color,int stroke){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));
        if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private TextView control(String value,String label,int width,Runnable action){
        TextView t=new TextView(this);t.setText(value);t.setContentDescription(label);t.setTextColor(Color.WHITE);
        t.setTextSize(20);t.setTypeface(null,Typeface.BOLD);t.setGravity(Gravity.CENTER);
        if(action!=null){t.setOnClickListener(v->action.run());t.setBackground(style(0xff3d2c20,0));}
        panel.addView(t,new LinearLayout.LayoutParams(dp(width),-1));return t;
    }
    private void showPanel(){
        wm=getSystemService(WindowManager.class);
        int target=cfg.id(Route.CENTER);
        if(target<0 || wm.getDefaultDisplay().getDisplayId()!=target || LaunchPolicy.protectedName(wm.getDefaultDisplay().getName()))throw new IllegalStateException("ГУ не является основным дисплеем");
        Point size=bounds();
        if(size.x<dp(272)||size.y<dp(150))throw new IllegalStateException("Размер дисплея недостаточен");
        panel=new TouchPanel(this);panel.setOrientation(LinearLayout.HORIZONTAL);panel.setPadding(dp(4),dp(4),dp(4),dp(4));
        panel.setBackground(style(0xff172332,ORANGE));
        control("←","Переместить влево",56,()->command(-1));
        grip=control("ГУ","Позиция окна. Перетащите панель за эту область",112,null);
        control("→","Переместить вправо",56,()->command(1));
        control("×","Закрыть плавающую панель",40,this::disable);
        lp=new WindowManager.LayoutParams(dp(272),dp(64),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT;
        lp.x=cfg.p.getInt("panelX",size.x-lp.width-dp(12));
        lp.y=cfg.p.getInt("panelY",dp(90));
        clamp();
        grip.setOnTouchListener(new View.OnTouchListener(){
            float x,y;int initialX,initialY;
            public boolean onTouch(View v,MotionEvent e){
                if(e.getPointerCount()!=1)return false;
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:x=e.getRawX();y=e.getRawY();initialX=lp.x;initialY=lp.y;return true;
                    case MotionEvent.ACTION_MOVE:
                        lp.x=initialX+Math.round(e.getRawX()-x);lp.y=initialY+Math.round(e.getRawY()-y);clamp();
                        if(visible)try{wm.updateViewLayout(panel,lp);}catch(RuntimeException ignored){}
                        return true;
                    case MotionEvent.ACTION_UP:
                        cfg.p.edit().putInt("panelX",lp.x).putInt("panelY",lp.y).apply();return true;
                    case MotionEvent.ACTION_CANCEL:return true;
                    default:return false;
                }
            }
        });
        wm.addView(panel,lp);visible=true;
        updatePosition();cfg.report("Панель подключена к ГУ. Касания вне панели не перехватываются.");
    }
    private void clamp(){
        Point size=bounds();lp.x=Math.max(0,Math.min(lp.x,Math.max(0,size.x-lp.width)));
        lp.y=Math.max(0,Math.min(lp.y,Math.max(0,size.y-lp.height)));
    }
    private void updatePosition(){
        if(grip!=null)grip.setText(cfg.requested()==Route.RIGHT?"Запрос →":"ГУ");
    }
    private void command(int direction){
        if(!visible||!cfg.panelEnabled())return;
        if(!Settings.canDrawOverlays(this)){hidePanel();return;}
        long now=SystemClock.elapsedRealtime();
        if(now-lastMove<300)return;lastMove=now;
        int role=Route.next(cfg.requested(),direction);
        if(role==cfg.requested())return;
        String error=AppLaunch.launch(this,cfg,role);
        if(error!=null){cfg.report(error);Toast.makeText(this,error,Toast.LENGTH_LONG).show();}
        updatePosition();
    }
    private final class TouchPanel extends LinearLayout {
        private boolean tracking,used,invalid;
        private float startX,startY;
        TouchPanel(Context c){super(c);setClickable(true);}
        @Override public boolean dispatchTouchEvent(MotionEvent e){
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN){tracking=false;used=false;invalid=false;}
            if(a==MotionEvent.ACTION_POINTER_DOWN&&e.getPointerCount()==3&&!tracking){
                tracking=true;startX=meanX(e);startY=meanY(e);
                MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);cancel.recycle();return true;
            }
            if(tracking){
                if(e.getPointerCount()>3)invalid=true;
                if(a==MotionEvent.ACTION_POINTER_UP&&e.getPointerCount()==3&&!used){
                    used=true;
                    if(!invalid){int d=SwipeGesture.direction(meanX(e)-startX,meanY(e)-startY,dp(45),3);if(d!=0)command(d);}
                }
                if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL)tracking=false;
                return true;
            }
            return super.dispatchTouchEvent(e);
        }
        private float meanX(MotionEvent e){return (e.getX(0)+e.getX(1)+e.getX(2))/3;}
        private float meanY(MotionEvent e){return (e.getY(0)+e.getY(1)+e.getY(2))/3;}
    }
    private void disable(){
        cfg.p.edit().putBoolean("panelEnabled",false).apply();
        cfg.report("Панель выключена пользователем");
        hidePanel();stopSelf();
    }
    private void hidePanel(){
        boolean was=visible;
        visible=false;
        if(panel!=null&&wm!=null)try{wm.removeViewImmediate(panel);}catch(RuntimeException ignored){}
        panel=null;grip=null;
        if(was)cfg.report("Панель скрыта");
    }
    @Override public void onConfigurationChanged(Configuration c){
        super.onConfigurationChanged(c);
        if(visible&&lp!=null){clamp();try{wm.updateViewLayout(panel,lp);}catch(RuntimeException ignored){}}
    }
    @Override public void onDestroy(){
        hidePanel();
        if(registered)unregisterReceiver(wake);
        if(displayRegistered)dm.unregisterDisplayListener(displays);
        cfg.p.unregisterOnSharedPreferenceChangeListener(observer);
        cfg.log("Сервис остановлен");
        stopForeground(true);super.onDestroy();
    }
}
