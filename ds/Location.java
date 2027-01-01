package campusnav.ds;
import java.awt.geom.Rectangle2D;

public class Location {
    public final int id;
    public final String name;
    public final Category category;
    public final double x, y;            
    public final Rectangle2D.Double area; 
    public final String description;
    public final boolean emergency;     

    public Location(int id, String name, Category category, double x, double y,
                    Rectangle2D.Double area, String description, boolean emergency) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.x = x;
        this.y = y;
        this.area = area;
        this.description = description;
        this.emergency = emergency;
    }

    public boolean isJunction() {
        return category == Category.JUNCTION;
    }

    @Override
    public String toString() {
        return name;
    }
}
