package campusnav.ds;
import java.awt.geom.Rectangle2D;

public final class CampusData {

    public static final double WORLD_W = 2400, WORLD_H = 1540;
    public static final Rectangle2D.Double BOUNDARY = new Rectangle2D.Double(40, 70, 2320, 1430);

    private CampusData() {}

    private static Rectangle2D.Double r(double x, double y, double w, double h) {
        return new Rectangle2D.Double(x, y, w, h);
    }

    public static CampusGraph build() {
        CampusGraph g = new CampusGraph();
        Category J = Category.JUNCTION;


        int j1 = g.addLocation("North-West Junction", J, 600, 300, null, "", false).id;
        int j2 = g.addLocation("North Junction", J, 1200, 300, null, "", false).id;
        int j3 = g.addLocation("North-East Junction", J, 1800, 300, null, "", false).id;
        int j4 = g.addLocation("West Junction", J, 600, 760, null, "", false).id;
        int j5 = g.addLocation("Central Junction", J, 1200, 760, null, "", false).id;
        int j6 = g.addLocation("East Junction", J, 1800, 760, null, "", false).id;
        int j7 = g.addLocation("South-West Junction", J, 600, 1200, null, "", false).id;
        int j8 = g.addLocation("South Junction", J, 1200, 1200, null, "", false).id;
        int j9 = g.addLocation("South-East Junction", J, 1800, 1200, null, "", false).id;
        int jw = g.addLocation("Garden West Gate", J, 1200, 530, null, "", false).id;
        int je = g.addLocation("Garden East Gate", J, 1800, 530, null, "", false).id;

        
        int gate = g.addLocation("Main Gate", Category.GATE, 100, 760, r(62, 688, 76, 144),
                "Main entrance and exit of the campus", true).id;
        int reception = g.addLocation("Reception & Help Desk", Category.ADMIN, 250, 760, r(185, 600, 140, 128),
                "Visitor desk, enquiries and help queue", false).id;
        int security = g.addLocation("Security Office", Category.SAFETY, 430, 760, r(365, 792, 130, 88),
                "Campus security, lost and found", true).id;
        int parking = g.addLocation("Parking Area", Category.PARKING, 600, 520, r(390, 335, 178, 250),
                "Parking for students, staff and visitors", false).id;
        int admin = g.addLocation("Admin Block", Category.ADMIN, 600, 420, r(632, 345, 220, 150),
                "Admissions, accounts and the registrar", false).id;
        int atm = g.addLocation("Bank & ATM", Category.SERVICE, 680, 760, r(632, 600, 120, 128),
                "Fee deposit counter and ATM", false).id;
        int cafe = g.addLocation("Cafeteria", Category.FOOD, 820, 760, r(720, 792, 210, 150),
                "Meals, tea and snacks", false).id;
        int library = g.addLocation("Central Library", Category.ACADEMIC, 1010, 760, r(900, 560, 250, 168),
                "Books, journals and quiet study halls", false).id;
        int lecture = g.addLocation("Lecture Hall Complex", Category.ACADEMIC, 1200, 425, r(905, 345, 262, 170),
                "Main lecture theatres LH-1 to LH-8", false).id;
        int mosque = g.addLocation("Jamia Mosque", Category.RELIGIOUS, 800, 300, r(715, 120, 170, 148),
                "Campus mosque and prayer area", false).id;
        int girls = g.addLocation("Girls Hostel", Category.HOSTEL, 1050, 300, r(940, 110, 220, 158),
                "Residence for female students", false).id;
        int cs = g.addLocation("CS Department", Category.ACADEMIC, 1360, 300, r(1235, 332, 230, 160),
                "Department of Computer Sciences & Related Studies", false).id;
        int boys = g.addLocation("Boys Hostel", Category.HOSTEL, 1500, 300, r(1400, 108, 250, 160),
                "Residence for male students", false).id;
        int labs = g.addLocation("Computer Labs", Category.ACADEMIC, 1660, 300, r(1535, 332, 232, 160),
                "Programming, networking and AI labs", false).id;
        int garden = g.addLocation("Central Garden", Category.PARK, 1500, 530, r(1442, 472, 116, 116),
                "Fountain garden and sitting area", false).id;
        int exam = g.addLocation("Examination Hall", Category.ACADEMIC, 1340, 760, r(1235, 575, 220, 153),
                "Mid-term and final examinations", false).id;
        int mgmt = g.addLocation("Management Sciences", Category.ACADEMIC, 1660, 760, r(1535, 575, 232, 153),
                "Department of Management Sciences", false).id;
        int back = g.addLocation("Back Gate", Category.GATE, 2150, 760, r(2112, 688, 76, 144),
                "Secondary exit towards the city road", true).id;
        int audi = g.addLocation("Auditorium", Category.ACADEMIC, 1200, 960, r(955, 880, 212, 200),
                "Seminars, convocation and events", false).id;
        int student = g.addLocation("Student Activity Center", Category.SERVICE, 1200, 1040, r(1235, 950, 230, 150),
                "Clubs, societies and common room", false).id;
        int workshop = g.addLocation("Engineering Workshop", Category.ACADEMIC, 1800, 950, r(1540, 860, 228, 170),
                "Hardware and electronics workshop", false).id;
        int faculty = g.addLocation("Faculty Offices", Category.ADMIN, 1800, 1080, r(1832, 990, 210, 150),
                "Teachers' offices and meeting rooms", false).id;
        int research = g.addLocation("Research Center", Category.ACADEMIC, 1800, 420, r(1832, 345, 230, 150),
                "Postgraduate research and incubation", false).id;
        int medical = g.addLocation("Medical Center", Category.MEDICAL, 600, 980, r(395, 905, 175, 160),
                "First aid, doctor on duty and ambulance", true).id;
        int sports = g.addLocation("Sports Ground", Category.SPORTS, 900, 1200, r(640, 1232, 520, 230),
                "Cricket and football ground with track", false).id;
        int bus = g.addLocation("Bus Stop", Category.SERVICE, 1500, 1200, r(1420, 1110, 160, 58),
                "University point buses", false).id;
        int assembly = g.addLocation("Assembly Point", Category.SAFETY, 1650, 1200, r(1560, 1235, 200, 170),
                "Safe open area for emergencies", true).id;

        // ---- streets (each consecutive pair becomes a weighted edge)
        g.addLine("North Road", false, j1, mosque, girls, j2, cs, boys, labs, j3);
        g.addLine("University Avenue", false, gate, reception, security, j4, atm, cafe, library, j5, exam, mgmt, j6, back);
        g.addLine("South Road", false, j7, sports, j8, bus, assembly, j9);
        g.addLine("West Lane", false, j1, admin, parking, j4, medical, j7);
        g.addLine("Central Lane", false, j2, lecture, jw, j5, audi, student, j8);
        g.addLine("East Lane", false, j3, research, je, j6, workshop, faculty, j9);
        g.addLine("Garden Walk", true, jw, garden, je);
        return g;
    }
}
