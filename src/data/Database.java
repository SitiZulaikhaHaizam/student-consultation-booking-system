package data;

import authentication.Session;
import authentication.User;
import booking.Booking;
import booking.GroupMember;
import booking.Slot;
import booking.Subject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import lecturer.Lecturer;
import notification.Notification;
import org.h2.tools.Server;
import student.Student;

// All SQL is in this class. Other classes call these methods and never write SQL.
//   SELECT                 -> executeQuery()  returns a ResultSet (the rows)
//   INSERT/UPDATE          -> executeUpdate() returns how many rows changed
//   ? in the SQL           -> filled by setString()/setInt(), safe from SQL injection
public class Database {
    // H2 database, saved in the user's home folder as scbs.mv.db
    // WRITE_DELAY=0: save to disk at every commit, so no data is lost if the program is stopped suddenly
    private static final String URL = "jdbc:h2:~/scbs;MODE=MySQL;WRITE_DELAY=0";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    private Connection con;
    private ArrayList<Session> sessions = new ArrayList<>();    // who is logged in now (not saved)

    public Database(Path root) throws SQLException, IOException {
        con = DriverManager.getConnection(URL, USER, PASSWORD);

        // Create the 7 tables (only if they do not exist yet)
        String script = Files.readString(root.resolve("database/database.sql"));
        Statement st = con.createStatement();
        st.execute(script);
        // A database from the older version has an email column and no is_read column
        st.execute("ALTER TABLE notification DROP COLUMN IF EXISTS email_status");
        st.execute("ALTER TABLE notification ADD COLUMN IF NOT EXISTS is_read BOOLEAN DEFAULT FALSE NOT NULL");
        st.close();

        if (findUser("304930") == null) {       // first run only: the tables are still empty
            addSampleData();
        }
        if (findUser("312356") == null) {       // MODIFICATION 2: also runs once on an old database
            addTestUsers();
        }
        if (findUser("305512") == null) {       // also runs once on an old database
            addAccountingUsers();
        }
    }

    // Opens the H2 web page at http://localhost:8082 to view the tables
    public void startConsole() {
        try {
            Server.createWebServer("-webPort", "8082").start();
            System.out.println("Database tables: http://localhost:8082  (JDBC URL: jdbc:h2:~/scbs , User: sa , no password)");
        } catch (SQLException e) {
            System.out.println("Database page not started: " + e.getMessage());
        }
    }

    // ---------- Sample data (first run) ----------

    private void addSampleData() throws SQLException {
        addUser("304930", "abc123", "Student", "Annur Najwa Maisarah", "najwa@student.uum.edu.my");
        addUser("123456", "lect123", "Lecturer", "Dr. Nurul Huda Ahmad", "huda@uum.edu.my");

        addSubject("STIW2014", "Web Application Development", "123456", "304930");
        addSubject("STID1103", "Computer Applications", "123456", "304930");
        addSubject("STID1013", "Programming I", "123456", "304930");

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));
        addSlot("STIW2014", "123456", today.plusDays(1).toString(), "10:00", "10:30");
        addSlot("STIW2014", "123456", today.plusDays(2).toString(), "14:00", "14:30");
        addSlot("STIW2014", "123456", today.plusDays(3).toString(), "09:30", "10:00");
        addSlot("STID1103", "123456", today.plusDays(1).toString(), "11:00", "11:30");
    }

    // MODIFICATION 2: more users, so that double booking can be tested with different students.
    // The second lecturer has a slot at the same time as Dr. Nurul Huda, to test "already have a consultation".
    private void addTestUsers() throws SQLException {
        addUser("312356", "abc123", "Student", "Siti Zulaikha", "zulaikha@student.uum.edu.my");
        addUser("311075", "abc123", "Student", "Nurain Farisha", "nurain@student.uum.edu.my");
        addUser("654321", "lect123", "Lecturer", "Dr. Ahmad Faiz", "faiz@uum.edu.my");
        addSubject("STIW2024", "Software Engineering", "654321", "304930");

        String[] subjects = {"STIW2014", "STID1103", "STID1013", "STIW2024"};
        for (String code : subjects) {
            addEnrolment("312356", code);
            addEnrolment("311075", code);
        }
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));
        addSlot("STIW2014", "123456", today.plusDays(4).toString(), "17:00", "17:30");
        addSlot("STIW2024", "654321", today.plusDays(4).toString(), "17:00", "17:30");
    }

    // A student and a lecturer from another programme, to show that a student can only see and book
    // the subjects they are enrolled in.
    private void addAccountingUsers() throws SQLException {
        addUser("305512", "abc123", "Student", "Aina Sofea", "aina@student.uum.edu.my");
        addUser("222333", "lect123", "Lecturer", "Dr. Farah Izzati", "farah@uum.edu.my");
        addSubject("BKAL1013", "Business Accounting", "222333", "305512");
        addSubject("BKAF1023", "Financial Accounting", "222333", "305512");

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));
        addSlot("BKAL1013", "222333", today.plusDays(1).toString(), "10:00", "10:30");
        addSlot("BKAL1013", "222333", today.plusDays(2).toString(), "15:00", "15:30");
        addSlot("BKAF1023", "222333", today.plusDays(3).toString(), "11:00", "11:30");

        // Programme of every user: the accounting users, then everyone else
        Statement st = con.createStatement();
        st.executeUpdate("UPDATE portal_user SET program_department = 'Accounting' "
                + "WHERE user_id IN ('305512', '222333')");
        st.executeUpdate("UPDATE portal_user SET program_department = 'Information Technology' "
                + "WHERE program_department IS NULL");
        st.close();
    }

    private void addUser(String id, String password, String role, String name, String email) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "INSERT INTO portal_user (user_id, password_hash, role, full_name, email) VALUES (?, ?, ?, ?, ?)");
        ps.setString(1, id);
        ps.setString(2, User.hash(password));       // the real password is never saved
        ps.setString(3, role);
        ps.setString(4, name);
        ps.setString(5, email);
        ps.executeUpdate();
        ps.close();
    }

    private void addSubject(String code, String name, String lecturerId, String studentId) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "INSERT INTO subject (subject_code, subject_name, semester, lecturer_id) VALUES (?, ?, 'A261', ?)");
        ps.setString(1, code);
        ps.setString(2, name);
        ps.setString(3, lecturerId);
        ps.executeUpdate();
        ps.close();

        addEnrolment(studentId, code);
    }

    private void addEnrolment(String studentId, String code) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "INSERT INTO enrolment (student_id, subject_code, semester) VALUES (?, ?, 'A261')");
        ps.setString(1, studentId);
        ps.setString(2, code);
        ps.executeUpdate();
        ps.close();
    }

    // ---------- Users and subjects ----------

    public ArrayList<Session> getSessions() {
        return sessions;
    }

    public User findUser(String id) throws SQLException {
        PreparedStatement ps = con.prepareStatement("SELECT * FROM portal_user WHERE user_id = ?");
        ps.setString(1, id);
        ResultSet rs = ps.executeQuery();
        User user = null;
        if (rs.next()) {
            String hash = rs.getString("password_hash");
            String name = rs.getString("full_name");
            String email = rs.getString("email");
            if (rs.getString("role").equals("Student")) {
                user = new Student(id, hash, name, email);
                loadSubjects(user, "SELECT subject_code FROM enrolment WHERE student_id = ? ORDER BY enrolment_id");
            } else {
                user = new Lecturer(id, hash, name, email);
                loadSubjects(user, "SELECT subject_code FROM subject WHERE lecturer_id = ? ORDER BY subject_code");
            }
        }
        if (user != null && rs.getString("program_department") != null) {
            user.setProgram(rs.getString("program_department"));
        }
        ps.close();
        return user;
    }

    private void loadSubjects(User user, String sql) throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        ps.setString(1, user.getId());
        ResultSet rs = ps.executeQuery();
        while (rs.next()) {
            user.addSubject(findSubject(rs.getString("subject_code")));
        }
        ps.close();
    }

    public Subject findSubject(String code) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "SELECT s.subject_name, s.lecturer_id, u.full_name FROM subject s "
                + "JOIN portal_user u ON s.lecturer_id = u.user_id WHERE s.subject_code = ?");
        ps.setString(1, code);
        ResultSet rs = ps.executeQuery();
        Subject subject = null;
        if (rs.next()) {
            subject = new Subject(code, rs.getString("subject_name"),
                    rs.getString("lecturer_id"), rs.getString("full_name"));
        }
        ps.close();
        return subject;
    }

    // ---------- Slots ----------

    public ArrayList<Slot> getSlots() throws SQLException {
        PreparedStatement ps = con.prepareStatement("SELECT * FROM consultation_slot WHERE status <> 'Deleted'");
        ResultSet rs = ps.executeQuery();
        ArrayList<Slot> list = new ArrayList<>();
        while (rs.next()) {
            list.add(readSlot(rs));
        }
        ps.close();
        return list;
    }

    public Slot findSlot(int id) throws SQLException {
        PreparedStatement ps = con.prepareStatement("SELECT * FROM consultation_slot WHERE slot_id = ?");
        ps.setInt(1, id);
        ResultSet rs = ps.executeQuery();
        Slot slot = null;
        if (rs.next()) {
            slot = readSlot(rs);
        }
        ps.close();
        return slot;
    }

    // Change one table row into one Slot object
    private Slot readSlot(ResultSet rs) throws SQLException {
        return new Slot(rs.getInt("slot_id"), rs.getString("subject_code"), rs.getString("lecturer_id"),
                rs.getString("slot_date"),
                rs.getString("start_time").substring(0, 5),         // 10:00:00 -> 10:00
                rs.getString("end_time").substring(0, 5),
                rs.getString("status"));
    }

    public void addSlot(String subjectCode, String lecturerId, String date, String start, String end)
            throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "INSERT INTO consultation_slot (subject_code, lecturer_id, slot_date, start_time, end_time) "
                + "VALUES (?, ?, ?, ?, ?)");
        ps.setString(1, subjectCode);
        ps.setString(2, lecturerId);
        ps.setString(3, date);
        ps.setString(4, start);
        ps.setString(5, end);
        ps.executeUpdate();
        ps.close();
    }

    // The row is only marked Deleted, because old cancelled/rejected bookings still refer to it (foreign key)
    public void deleteSlot(int id) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "UPDATE consultation_slot SET status = 'Deleted' WHERE slot_id = ? AND status = 'Available'");
        ps.setInt(1, id);
        ps.executeUpdate();
        ps.close();
    }

    // Edit slot: the old row is marked Deleted and a new row is added, both or nothing (transaction).
    // Old cancelled/rejected bookings keep the old time, and a student who is still looking at the old time
    // cannot book the new time by mistake. Returns false if the slot was booked in the meantime.
    public boolean replaceSlot(Slot old, String date, String start, String end) throws SQLException {
        con.setAutoCommit(false);
        try {
            PreparedStatement ps = con.prepareStatement(
                    "UPDATE consultation_slot SET status = 'Deleted' WHERE slot_id = ? AND status = 'Available'");
            ps.setInt(1, old.getId());
            int rows = ps.executeUpdate();
            ps.close();
            if (rows == 0) {
                con.rollback();
                return false;
            }
            addSlot(old.getSubjectCode(), old.getLecturerId(), date, start, end);
            con.commit();
            return true;
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    // ---------- Notifications ----------

    public void addNotification(String userId, int bookingId, String type, String title, String message)
            throws SQLException {
        PreparedStatement ps = con.prepareStatement("INSERT INTO notification (user_id, consultation_id, type, "
                + "subject, message, created_at) VALUES (?, ?, ?, ?, ?, ?)");
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Kuala_Lumpur"));
        ps.setString(1, userId);
        ps.setInt(2, bookingId);
        ps.setString(3, type);
        ps.setString(4, title);
        ps.setString(5, message);
        ps.setString(6, now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        ps.executeUpdate();
        ps.close();
    }

    // Notifications of one user, newest first
    public ArrayList<Notification> getNotifications(String userId) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "SELECT * FROM notification WHERE user_id = ? ORDER BY notification_id DESC");
        ps.setString(1, userId);
        ResultSet rs = ps.executeQuery();
        ArrayList<Notification> list = new ArrayList<>();
        while (rs.next()) {
            list.add(new Notification(rs.getInt("notification_id"), rs.getString("type"), rs.getString("subject"),
                    rs.getString("message"), rs.getBoolean("is_read"), rs.getString("created_at")));
        }
        ps.close();
        return list;
    }

    public void markNotificationsRead(String userId) throws SQLException {
        PreparedStatement ps = con.prepareStatement("UPDATE notification SET is_read = TRUE WHERE user_id = ?");
        ps.setString(1, userId);
        ps.executeUpdate();
        ps.close();
    }

    // true if this booking already has a reminder
    public boolean hasReminder(int bookingId) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "SELECT notification_id FROM notification WHERE consultation_id = ? AND type = 'Reminder'");
        ps.setInt(1, bookingId);
        boolean found = ps.executeQuery().next();
        ps.close();
        return found;
    }

    // ---------- Bookings (table: consultation) ----------

    public ArrayList<Booking> getBookings() throws SQLException {
        PreparedStatement ps = con.prepareStatement("SELECT * FROM consultation ORDER BY consultation_id");
        ResultSet rs = ps.executeQuery();
        ArrayList<Booking> list = new ArrayList<>();
        while (rs.next()) {
            list.add(readBooking(rs));
        }
        ps.close();
        return list;
    }

    public Booking findBooking(int id) throws SQLException {
        PreparedStatement ps = con.prepareStatement("SELECT * FROM consultation WHERE consultation_id = ?");
        ps.setInt(1, id);
        ResultSet rs = ps.executeQuery();
        Booking booking = null;
        if (rs.next()) {
            booking = readBooking(rs);
        }
        ps.close();
        return booking;
    }

    // Change one table row into one Booking object
    private Booking readBooking(ResultSet rs) throws SQLException {
        int id = rs.getInt("consultation_id");
        String mode = rs.getString("consultation_type");
        String note = rs.getString("location");
        if (mode.equals("Online")) {
            note = rs.getString("meeting_link");
        }
        return new Booking(id, findSlot(rs.getInt("slot_id")), findSubject(rs.getString("subject_code")),
                (Student) findUser(rs.getString("student_id")), mode, rs.getString("group_mode"),
                rs.getString("topic"), getMembers(id), rs.getString("status"), note,
                rs.getString("rejection_reason"));
    }

    private ArrayList<GroupMember> getMembers(int bookingId) throws SQLException {
        PreparedStatement ps = con.prepareStatement(
                "SELECT * FROM group_member WHERE consultation_id = ? ORDER BY member_id");
        ps.setInt(1, bookingId);
        ResultSet rs = ps.executeQuery();
        ArrayList<GroupMember> members = new ArrayList<>();
        while (rs.next()) {
            members.add(new GroupMember(rs.getString("member_name"), rs.getString("matric_no")));
        }
        ps.close();
        return members;
    }

    // Save a new booking. Returns false if the slot is already booked (prevents double booking).
    // Transaction: all SQL below succeeds together (commit) or nothing is saved (rollback).
    public boolean addBooking(Booking b) throws SQLException {
        con.setAutoCommit(false);
        try {
            // 1. Lock the slot. 0 rows changed means the slot is not Available any more.
            PreparedStatement ps = con.prepareStatement(
                    "UPDATE consultation_slot SET status = 'Booked' WHERE slot_id = ? AND status = 'Available'");
            ps.setInt(1, b.getSlot().getId());
            int rows = ps.executeUpdate();
            ps.close();
            if (rows == 0) {
                con.rollback();
                return false;
            }

            // 2. Save the booking and get the id made by AUTO_INCREMENT
            ps = con.prepareStatement(
                    "INSERT INTO consultation (slot_id, student_id, lecturer_id, subject_code, consultation_type, "
                    + "group_mode, topic, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, b.getSlot().getId());
            ps.setString(2, b.getStudent().getId());
            ps.setString(3, b.getSlot().getLecturerId());
            ps.setString(4, b.getSlot().getSubjectCode());
            ps.setString(5, b.getMeetingMode());
            ps.setString(6, b.getGroupMode());
            ps.setString(7, b.getTopic());
            ps.setString(8, b.getStatus());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            keys.next();
            b.setId(keys.getInt(1));
            ps.close();

            // 3. Save the group members
            for (GroupMember m : b.getMembers()) {
                ps = con.prepareStatement(
                        "INSERT INTO group_member (consultation_id, member_name, matric_no) VALUES (?, ?, ?)");
                ps.setInt(1, b.getId());
                ps.setString(2, m.getName());
                ps.setString(3, m.getMatricNo());
                ps.executeUpdate();
                ps.close();
            }
            con.commit();
            return true;
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    // Save the new status after cancel, approve, reject or complete (booking and its slot together)
    public void updateBooking(Booking b) throws SQLException {
        String noteColumn = "location";
        if (b.getMeetingMode().equals("Online")) {
            noteColumn = "meeting_link";
        }
        con.setAutoCommit(false);
        try {
            PreparedStatement ps = con.prepareStatement("UPDATE consultation SET status = ?, " + noteColumn
                    + " = ?, rejection_reason = ? WHERE consultation_id = ?");
            ps.setString(1, b.getStatus());
            ps.setString(2, b.getNote());
            ps.setString(3, b.getReason());
            ps.setInt(4, b.getId());
            ps.executeUpdate();
            ps.close();

            ps = con.prepareStatement("UPDATE consultation_slot SET status = ? WHERE slot_id = ?");
            ps.setString(1, b.getSlot().getStatus());
            ps.setInt(2, b.getSlot().getId());
            ps.executeUpdate();
            ps.close();
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }
}
