package ru.swipecontrol;
import java.util.Locale;
public final class LaunchPolicy {
    private LaunchPolicy(){}
    static boolean protectedName(String name){
        String n=name.toLowerCase(Locale.ROOT);
        return n.contains("meter")||n.contains("cluster")||n.contains("instrument")||n.contains("hud")||n.contains("прибор");
    }
    public static String check(int role,int id,int central,int left,String name,boolean privateDisplay,boolean matches) {
        if(role==Route.LEFT)return "Приборка: нужен разрешённый интерфейс производителя";
        if(!matches||id<0)return "Назначьте доступный дисплей заново";
        if(protectedName(name)||id==left)return "Защищённый дисплей";
        if(role==Route.CENTER)return id==0&&id==central?null:"ГУ должен быть основным дисплеем";
        if(role!=Route.RIGHT||id==0||id==central||privateDisplay)return "Правый дисплей недоступен для обычного APK";
        if(left<0||left==central)return "Сначала укажите отдельный дисплей приборки";
        return null;
    }
}
