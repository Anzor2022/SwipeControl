package ru.swipecontrol;
public final class Route {
    public static final int LEFT=0, CENTER=1, RIGHT=2;
    private Route() {}
    public static int next(int current, int direction) {
        if (current < LEFT || current > RIGHT || Math.abs(direction)!=1) throw new IllegalArgumentException();
        return Math.max(LEFT, Math.min(RIGHT, current + direction));
    }
    public static boolean validDisplays(int[] ids) {
        return ids != null && ids.length==3 && ids[0]>=0 && ids[1]>=0 && ids[2]>=0
            && ids[0]!=ids[1] && ids[1]!=ids[2] && ids[0]!=ids[2];
    }
}
