package campusnav.ds;

public class RoadLine {
    public final String name;
    public final int[] ids;
    public final boolean footpath;

    public RoadLine(String name, boolean footpath, int... ids) {
        this.name = name;
        this.footpath = footpath;
        this.ids = ids;
    }
}
