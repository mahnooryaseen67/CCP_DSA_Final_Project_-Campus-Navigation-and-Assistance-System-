package campusnav.ds;
import java.awt.Color;

public enum Category {
    ACADEMIC("Academic", new Color(0x3B6FE0)),
    ADMIN("Administration", new Color(0x7B61FF)),
    HOSTEL("Hostel", new Color(0xF28C38)),
    FOOD("Food", new Color(0xFF6B5B)),
    RELIGIOUS("Mosque", new Color(0x12A37F)),
    SPORTS("Sports", new Color(0x2FB344)),
    MEDICAL("Medical", new Color(0xE5484D)),
    GATE("Gate", new Color(0x26316E)),
    PARKING("Parking", new Color(0x6B7A90)),
    PARK("Garden", new Color(0x22A06B)),
    SERVICE("Service", new Color(0x0EA5B7)),
    SAFETY("Safety", new Color(0xF59E0B)),
    JUNCTION("Junction", new Color(0x9AA3B5));

    public final String label;
    public final Color color;

    Category(String label, Color color) {
        this.label = label;
        this.color = color;
    }
}
