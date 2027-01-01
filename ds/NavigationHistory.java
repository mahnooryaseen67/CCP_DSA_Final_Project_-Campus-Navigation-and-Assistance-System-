package campusnav.ds;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;


public class NavigationHistory {

    public static class Entry {
        public final Location from, to;
        public final double meters;
        public final String time;
        public final boolean emergency;

        Entry(Location from, Location to, double meters, boolean emergency) {
            this.from = from;
            this.to = to;
            this.meters = meters;
            this.emergency = emergency;
            this.time = new SimpleDateFormat("hh:mm a").format(new Date());
        }
    }

    private final ArrayList<Entry> entries = new ArrayList<>();

    public void add(Location from, Location to, double meters, boolean emergency) {
        entries.add(new Entry(from, to, meters, emergency));
    }

    public ArrayList<Entry> newestFirst() {
        ArrayList<Entry> out = new ArrayList<>();
        for (int i = entries.size() - 1; i >= 0; i--) out.add(entries.get(i));
        return out;
    }

    public int size() { return entries.size(); }

    public void clear() { entries.clear(); }
}
