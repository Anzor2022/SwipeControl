package ru.swipecontrol;
public class LaunchPolicyTest {
    private static void expect(boolean allow,int role,int id,int center,int left,String name,boolean priv,boolean matches) {
        boolean actual=LaunchPolicy.check(role,id,center,left,name,priv,matches)==null;
        if(actual!=allow)throw new AssertionError(role+" "+id+" "+name+" "+actual);
    }
    public static void main(String[] args) {
        expect(false,Route.LEFT,2,0,2,"MeterDisplay#0",false,true);
        expect(true,Route.CENTER,0,0,2,"Built-in Screen",false,true);
        expect(false,Route.CENTER,1,1,2,"Passenger",false,true);
        expect(true,Route.RIGHT,3,0,2,"Passenger",false,true);
        expect(false,Route.RIGHT,2,0,2,"Passenger",false,true);
        expect(false,Route.RIGHT,3,0,2,"MeterDisplay#0",false,true);
        expect(false,Route.RIGHT,3,0,2,"Passenger",true,true);
        expect(false,Route.RIGHT,3,0,2,"Passenger",false,false);
        expect(false,Route.RIGHT,3,0,-1,"Passenger",false,true);
        expect(false,Route.RIGHT,0,0,2,"Passenger",false,true);
        System.out.println("PASS: display launch policy");
    }
}
