import ru.swipecontrol.Route;
public class RouteTest {
    public static void main(String[] args) {
        int[][] expected={{0,1},{0,2},{1,2}};
        for(int p=0;p<3;p++)for(int d=-1;d<=1;d+=2)
            if(Route.next(p,d)!=expected[p][d==1?1:0]) throw new AssertionError();
        if(!Route.validDisplays(new int[]{2,0,3})||Route.validDisplays(new int[]{0,0,2})||Route.validDisplays(new int[]{-1,0,2}))throw new AssertionError();
        try {Route.next(3,1);throw new AssertionError();}catch(IllegalArgumentException ok){}
        System.out.println("PASS: six routes, boundaries, invalid position and display IDs");
    }
}
