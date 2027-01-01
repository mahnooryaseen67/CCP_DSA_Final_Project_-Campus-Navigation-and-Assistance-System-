package campusnav.ds;

public class Road {
    public final int a, b;          
    public final double length;    
    public final String name;
    public final boolean footpath;
    public boolean blocked;         

    public Road(int a, int b, double length, String name, boolean footpath) {
        this.a = a;
        this.b = b;
        this.length = length;
        this.name = name;
        this.footpath = footpath;
    }

    public int other(int v) {
        return v == a ? b : a;
    }
}
