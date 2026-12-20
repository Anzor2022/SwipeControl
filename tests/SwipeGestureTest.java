import ru.swipecontrol.SwipeGesture;
public class SwipeGestureTest {
    public static void main(String[] args) {
        if(SwipeGesture.direction(-80,10,45,3)!=-1)throw new AssertionError("left");
        if(SwipeGesture.direction(80,10,45,3)!=1)throw new AssertionError("right");
        if(SwipeGesture.direction(20,0,45,3)!=0)throw new AssertionError("short");
        if(SwipeGesture.direction(80,80,45,3)!=0)throw new AssertionError("diagonal");
        if(SwipeGesture.direction(80,0,45,2)!=0)throw new AssertionError("two fingers");
        if(SwipeGesture.direction(80,0,45,4)!=0)throw new AssertionError("four fingers");
        System.out.println("PASS: swipe direction, finger count, thresholds");
    }
}
