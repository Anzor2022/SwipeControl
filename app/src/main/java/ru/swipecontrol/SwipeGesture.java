package ru.swipecontrol;

/** Geometry only; called for exactly three contacts inside our own panel. */
public final class SwipeGesture {
    private SwipeGesture(){}
    public static int direction(float dx,float dy,float threshold,int contacts){
        if(contacts!=3 || !Float.isFinite(dx) || !Float.isFinite(dy) || threshold<=0)return 0;
        if(Math.abs(dx)<threshold || Math.abs(dx)<=1.5f*Math.abs(dy))return 0;
        return dx>0?1:-1;
    }
}
