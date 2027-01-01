package campusnav.ds;
import java.text.SimpleDateFormat;
import java.util.Date;

public class HelpRequest {
    private static int nextTicket = 101;

    public final int ticket;
    public final String name;
    public final String topic;
    public final String time;

    public HelpRequest(String name, String topic) {
        this.ticket = nextTicket++;
        this.name = name;
        this.topic = topic;
        this.time = new SimpleDateFormat("hh:mm a").format(new Date());
    }
}
