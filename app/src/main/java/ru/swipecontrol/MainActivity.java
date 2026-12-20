package ru.swipecontrol;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int BG=0xff10151d, PANEL=0xff1a2532, ORANGE=0xffff922b, MUTED=0xffa9b5c5;
    private LinearLayout root, screens;
    private TextView status, routeStatus, backgroundStatus;
    private Config cfg;

    private final SharedPreferences.OnSharedPreferenceChangeListener observer=(p,key)->{
        if("requested".equals(key)||"status".equals(key)||"panelEnabled".equals(key)) refresh();
    };
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        cfg=new Config(this);
        cfg.p.registerOnSharedPreferenceChangeListener(observer);
        render();
    }
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color, int stroke) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));if(stroke!=0)d.setStroke(dp(2),stroke);return d;
    }
    private TextView text(String content,int size,int color){
        TextView t=new TextView(this);t.setText(content);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(3),0,dp(3));return t;
    }
    private void heading(String s) {TextView t=text(s,21,Color.WHITE);t.setTypeface(null,Typeface.BOLD);root.addView(t); }
    private void gap(){View v=new View(this);root.addView(v,new LinearLayout.LayoutParams(1,dp(13)));}
    private void note(String s){root.addView(text(s,15,MUTED));}
    private Button button(String s,Runnable action){
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(16);b.setOnClickListener(v->action.run());return b;
    }
    private void toggle(String title,boolean value,java.util.function.Consumer<Boolean> action){
        Switch sw=new Switch(this);sw.setText(title);sw.setTextSize(17);sw.setPadding(0,dp(8),0,dp(8));sw.setChecked(value);sw.setOnCheckedChangeListener((v,x)->action.accept(x));root.addView(sw);
    }
    private void render(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=new LinearLayout(this);root.setPadding(dp(24),dp(20),dp(24),dp(24));root.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(root);setContentView(scroll);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(this);logo.setImageResource(ru.swipecontrol.R.mipmap.ic_launcher);header.addView(logo,new LinearLayout.LayoutParams(dp(54),dp(54)));
        TextView title=text("Swipe Control",30,Color.WHITE);title.setTypeface(null,Typeface.BOLD);title.setPadding(dp(12),0,0,0);header.addView(title);root.addView(header);
        note("Версия 0.3.0 • плавающая панель");
        gap();
        screens=new LinearLayout(this);screens.setOrientation(LinearLayout.HORIZONTAL);root.addView(screens);
        routeStatus=text("",17,ORANGE);root.addView(routeStatus);
        note("Стрелки и свайп тремя пальцами на плавающей панели отправляют запрос запуска выбранного приложения. Android может открыть его заново или отклонить запрос.");
        gap();heading("Дисплеи");
        String[] names={"Приборка","ГУ","Правый монитор"};
        DisplayManager dm=getSystemService(DisplayManager.class);
        Display[] displays=dm.getDisplays();
        for(int i=0;i<3;i++){
            int index=i;
            root.addView(text(names[i],17,Color.WHITE));
            ArrayList<String> labels=new ArrayList<>();ArrayList<Display> choices=new ArrayList<>();
            labels.add("Не назначен");choices.add(null);
            int chosen=0;
            for(Display d:displays){
                if(index==Route.CENTER && d.getDisplayId()!=Display.DEFAULT_DISPLAY)continue;
                if(index!=Route.CENTER && d.getDisplayId()==Display.DEFAULT_DISPLAY)continue;
                labels.add("#"+d.getDisplayId()+" — "+d.getName());choices.add(d);
                if(cfg.matches(index,d))chosen=choices.size()-1;
            }
            Spinner spin=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,labels);spin.setAdapter(a);
            spin.setSelection(chosen);
            spin.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
                public void onItemSelected(AdapterView<?> parent,View view,int pos,long id){
                    Display d=choices.get(pos);
                    if(d!=null&&cfg.matches(index,d))return;
                    if(d==null&&cfg.id(index)==-1)return;
                    cfg.assign(index,d);
                }
                public void onNothingSelected(AdapterView<?> p){}
            }); root.addView(spin,new LinearLayout.LayoutParams(-1,dp(52)));
        }
        note("Укажите фактические номера и названия трёх дисплеев. Приборка исключена из обычного запуска: для неё нужен разрешённый интерфейс производителя. Правый экран должен отличаться от неё и ГУ.");
        gap();heading("Разрешённые приложения");
        root.addView(button("Выбрать установленные приложения",this::chooseApps));
        note("Выбрано: "+cfg.allowed().size());
        root.addView(button("Выбрать приложение для запуска",this::chooseSelected));
        note("Выбранный пакет: "+(cfg.selected().isEmpty()?"не выбран":cfg.selected()));
        gap();heading("Плавающая панель");
        backgroundStatus=text("",17,ORANGE);root.addView(backgroundStatus);
        root.addView(button("Запустить панель",this::startPanel));
        root.addView(button("Закрыть панель",()->{
            cfg.p.edit().putBoolean("panelEnabled",false).apply();
            stopService(new Intent(this,PanelService.class));refresh();
        }));
        toggle("Автозапуск после включения ГУ",cfg.boot(),x->cfg.p.edit().putBoolean("startAtBoot",x).apply());
        note("Разрешите показ поверх приложений. Панель занимает только небольшую область ГУ; перетащите её за центр в свободное место. × немедленно закрывает панель. Проверяйте только на стоянке, не закрывая штатные органы управления.");
        note("При полном включении Android попробует запустить службу. После сна панель восстанавливается, если служба не была выгружена прошивкой.");
        root.addView(button("Диагностика дисплеев",this::diagnostics));
        root.addView(button("Журнал автозапуска",()->showReport("Журнал автозапуска",cfg.p.getString("journal","Событий пока нет"))));
        root.addView(button("Сбросить маршрут на ГУ (без запуска приложения)",()->cfg.requested(Route.CENTER)));
        status=text("",15,MUTED);root.addView(status);
        refresh();
    }
    private void refresh(){
        if(screens==null||status==null)return;
        screens.removeAllViews();
        String[] names={"Приборка","ГУ","Правый"};
        for(int i=0;i<3;i++){
            boolean selected=cfg.requested()==i;
            LinearLayout b=new LinearLayout(this);b.setOrientation(LinearLayout.VERTICAL);b.setGravity(Gravity.CENTER);
            b.setBackground(shape(PANEL,selected?ORANGE:0xff354252));b.setPadding(dp(6),dp(14),dp(6),dp(14));
            TextView mark=text(selected?"●":"▱",27,selected?ORANGE:MUTED);b.addView(mark);
            TextView name=text(names[i],15,Color.WHITE);name.setGravity(Gravity.CENTER);b.addView(name);
            if(i==Route.LEFT)b.addView(text("Закрыт",12,MUTED));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(108),1);lp.setMargins(dp(3),0,dp(3),0);screens.addView(b,lp);
        }
        routeStatus.setText(cfg.requested()==Route.RIGHT?"Последний запрос: правый монитор (проверьте экран)":"Маршрут: ГУ");
        status.setText(cfg.p.getString("status","Ожидание жеста"));
        if(backgroundStatus!=null){
            if(PanelService.isVisible())backgroundStatus.setText("● Панель активна");
            else backgroundStatus.setText(cfg.panelEnabled()?"○ Панель ожидает восстановления":"○ Панель закрыта");
        }
    }
    private void startPanel(){
        if(cfg.id(Route.CENTER)!=Display.DEFAULT_DISPLAY||!cfg.matches(Route.CENTER,getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY))){
            new AlertDialog.Builder(this).setTitle("Назначьте ГУ")
                .setMessage("Выберите центральный дисплей, на котором открыто меню. Панель запускается только на основном дисплее.")
                .setPositiveButton("OK",null).show();return;
        }
        if(!Settings.canDrawOverlays(this)){
            try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
            catch(ActivityNotFoundException e){Toast.makeText(this,"Настройки показа поверх приложений недоступны",Toast.LENGTH_LONG).show();}
            Toast.makeText(this,"Разрешите показ поверх приложений, затем снова нажмите «Запустить панель»",Toast.LENGTH_LONG).show();
            return;
        }
        cfg.p.edit().putBoolean("panelEnabled",true).apply();
        try{startForegroundService(new Intent(this,PanelService.class));}
        catch(RuntimeException e){cfg.report("Запуск панели запрещён прошивкой: "+e.getClass().getSimpleName());}
    }
    private void chooseSelected(){
        String[] list=cfg.allowed().toArray(new String[0]);Arrays.sort(list);
        if(list.length==0){Toast.makeText(this,"Сначала добавьте приложения в разрешённый список",Toast.LENGTH_SHORT).show();return;}
        new AlertDialog.Builder(this).setTitle("Приложение для запуска").setItems(list,(d,i)->{
            cfg.select(list[i]);render();
        }).setNegativeButton("Отмена",null).show();
    }
    private void chooseApps(){
        Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolve=getPackageManager().queryIntentActivities(intent,0);
        TreeMap<String,String> labels=new TreeMap<>();
        for(ResolveInfo r:resolve){String pkg=r.activityInfo.packageName;if(AppLaunch.selectable(this,pkg))labels.put(pkg,r.loadLabel(getPackageManager()).toString());}
        String[] packages=labels.keySet().toArray(new String[0]), items=new String[packages.length];boolean[] checked=new boolean[packages.length];
        for(int i=0;i<packages.length;i++){items[i]=labels.get(packages[i])+"  ("+packages[i]+")";checked[i]=cfg.allowed().contains(packages[i]);}
        new AlertDialog.Builder(this).setTitle("Разрешить запуск")
          .setMultiChoiceItems(items,checked,(d,i,value)->checked[i]=value)
          .setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{
              HashSet<String> selected=new HashSet<>();for(int i=0;i<packages.length;i++)if(checked[i])selected.add(packages[i]);
              cfg.p.edit().putStringSet("allowed",selected).apply();if(!selected.contains(cfg.selected()))cfg.select("");render();
          }).show();
    }
    private void diagnostics(){
        DisplayManager dm=getSystemService(DisplayManager.class);
        StringBuilder b=new StringBuilder("Android "+android.os.Build.VERSION.RELEASE+" / API "+android.os.Build.VERSION.SDK_INT+"\n"+android.os.Build.MANUFACTURER+" "+android.os.Build.MODEL+"\nСборка: "+android.os.Build.DISPLAY+"\n\n");
        for(Display d:dm.getDisplays()){android.graphics.Point p=new android.graphics.Point();d.getRealSize(p);b.append("#").append(d.getDisplayId()).append(" ").append(d.getName()).append(" ").append(p.x).append("×").append(p.y).append(" flags=").append(d.getFlags()).append("\n");}
        for(int role=0;role<3;role++)b.append("\nРоль ").append(role).append(": #").append(cfg.id(role)).append(" ").append(cfg.name(role));
        b.append("\nЗапуск на дополнительных дисплеях: ").append(getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS));
        b.append("\nПоказ поверх приложений: ").append(Settings.canDrawOverlays(this));
        b.append("\nАвтозапуск: ").append(cfg.boot()).append("; панель включена: ").append(cfg.panelEnabled());
        showReport("Диагностика",b.toString());
    }
    private void showReport(String title,String report){
        new AlertDialog.Builder(this).setTitle(title).setMessage(report).setNegativeButton("Закрыть",null)
           .setPositiveButton("Копировать",(d,w)->((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Swipe Control",report))).show();
    }
    @Override protected void onResume(){
        super.onResume();refresh();
        if(cfg.panelEnabled()&&!PanelService.isVisible()&&Settings.canDrawOverlays(this)){
            try{startForegroundService(new Intent(this,PanelService.class));}
            catch(RuntimeException e){cfg.report("Восстановление отклонено: "+e.getClass().getSimpleName());}
        }
    }
    @Override protected void onDestroy(){cfg.p.unregisterOnSharedPreferenceChangeListener(observer);super.onDestroy();}
}
