package campusnav.ds;
import java.util.ArrayList;

public final class SearchSort {

    
    public static int lastComparisons;

    private SearchSort() {}

    public static ArrayList<Location> linearSearch(ArrayList<Location> list, String query) {
        ArrayList<Location> out = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase();
        lastComparisons = 0;
        for (int i = 0; i < list.size(); i++) {
            Location l = list.get(i);
            lastComparisons++;
            if (q.isEmpty()
                    || l.name.toLowerCase().contains(q)
                    || l.category.label.toLowerCase().contains(q)) {
                out.add(l);
            }
        }
        return out;
    }

    
    public static ArrayList<Location> bubbleSortByName(ArrayList<Location> input) {
        ArrayList<Location> a = new ArrayList<>(input);
        int n = a.size();
        for (int pass = 0; pass < n - 1; pass++) {
            boolean swapped = false;
            for (int j = 0; j < n - 1 - pass; j++) {
                if (a.get(j).name.compareToIgnoreCase(a.get(j + 1).name) > 0) {
                    Location tmp = a.get(j);
                    a.set(j, a.get(j + 1));
                    a.set(j + 1, tmp);
                    swapped = true;
                }
            }
            if (!swapped) break; 
        }
        return a;
    }
}
