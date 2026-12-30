package notification;

import authentication.User;
import booking.Booking;
import booking.GroupMember;
import data.Database;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;

// Creates a notification for the student and the lecturer every time a booking changes,
// and a reminder 30 minutes before the consultation.
// It implements Runnable: run() works in the background to check for reminders.
public class NotificationService implements Runnable {
    private static final int REMINDER_MINUTES = 30;
    private static final int CHECK_SECONDS = 20;

    private Database db;

    public NotificationService(Database db) {
        this.db = db;
    }

    public void start() {
        Thread thread = new Thread(this);
        thread.setDaemon(true);             // stops together with the system
        thread.start();
    }

    // Newest first
    public ArrayList<Notification> getNotifications(User user) throws SQLException {
        return db.getNotifications(user.getId());
    }

    public void markAsRead(User user) throws SQLException {
        db.markNotificationsRead(user.getId());
    }

    // ---------- Messages for each event ----------

    public void bookingCreated(Booking b) {
        toStudents(b, "New", "Request sent", "Waiting for the lecturer to respond.");
        toLecturer(b, "New", "New consultation request", "From " + b.getStudent().getName() + ".");
    }

    public void bookingApproved(Booking b) {
        toStudents(b, "Approved", "Consultation approved", "Your lecturer approved the request.");
        toLecturer(b, "Approved", "You approved a request", "From " + b.getStudent().getName() + ".");
    }

    public void bookingRejected(Booking b) {
        toStudents(b, "Rejected", "Consultation rejected", "Your lecturer rejected the request.");
        toLecturer(b, "Rejected", "You rejected a request", "From " + b.getStudent().getName() + ".");
    }

    public void bookingCompleted(Booking b) {
        toStudents(b, "Completed", "Consultation completed", "Your lecturer marked it as completed.");
        toLecturer(b, "Completed", "You completed a consultation", "With " + b.getStudent().getName() + ".");
    }

    public void cancelledByStudent(Booking b) {
        toStudents(b, "Cancelled", "Consultation cancelled", "Cancelled by " + b.getStudent().getName() + ".");
        toLecturer(b, "Cancelled", "Consultation cancelled", "Cancelled by " + b.getStudent().getName()
                + ". The slot is available again.");
    }

    public void cancelledByLecturer(Booking b) {
        toStudents(b, "Cancelled", "Consultation cancelled by lecturer", "Please book another slot.");
        toLecturer(b, "Cancelled", "You cancelled a consultation", "With " + b.getStudent().getName()
                + ". The slot is closed.");
    }

    private void toLecturer(Booking b, String type, String title, String text) {
        save(b.getSlot().getLecturerId(), b, type, title, text);
    }

    // The student who booked, and the group members who have an account
    private void toStudents(Booking b, String type, String title, String text) {
        ArrayList<String> ids = new ArrayList<>();
        ids.add(b.getStudent().getId());
        for (GroupMember m : b.getMembers()) {
            if (!ids.contains(m.getMatricNo())) {
                ids.add(m.getMatricNo());
            }
        }
        for (String id : ids) {
            save(id, b, type, title, text);
        }
    }

    // A problem here is only printed. The booking itself must still succeed.
    private void save(String userId, Booking b, String type, String title, String text) {
        try {
            if (db.findUser(userId) != null) {          // a group member may not have an account
                db.addNotification(userId, b.getId(), type, title, text + "\n" + details(b));
            }
        } catch (SQLException e) {
            System.out.println("Notification not saved: " + e.getMessage());
        }
    }

    private String details(Booking b) {
        String s = b.getSubject().getCode() + " " + b.getSubject().getName()
                + "\n" + b.getSlot().getDate() + ", " + b.getSlot().getStartTime() + " to " + b.getSlot().getEndTime();
        if (b.getStatus().equals("Approved")) {
            if (b.getMeetingMode().equals("Online")) {
                s = s + "\nMeeting link: " + b.getNote();
            } else {
                s = s + "\nLocation: " + b.getNote();
            }
        }
        if (!b.getReason().isEmpty()) {
            s = s + "\nReason: " + b.getReason();
        }
        return s;
    }

    // ---------- Reminders (background) ----------

    @Override
    public void run() {
        while (true) {
            try {
                synchronized (db) {         // one thread at a time may use the database
                    makeReminders();
                }
            } catch (SQLException | RuntimeException e) {
                System.out.println("Reminder problem: " + e.getMessage());
            }
            try {
                Thread.sleep(CHECK_SECONDS * 1000L);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    // Approved consultations that start in the next 30 minutes. Each one gets a reminder only once.
    private void makeReminders() throws SQLException {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Kuala_Lumpur"));
        LocalDateTime limit = now.plusMinutes(REMINDER_MINUTES);
        for (Booking b : db.getBookings()) {
            LocalDateTime start = LocalDateTime.parse(b.getSlot().getDate() + "T" + b.getSlot().getStartTime());
            boolean soon = start.isAfter(now) && !start.isAfter(limit);
            if (b.getStatus().equals("Approved") && soon && !db.hasReminder(b.getId())) {
                String text = "Your consultation starts at " + b.getSlot().getStartTime() + ".";
                toStudents(b, "Reminder", "Consultation reminder", text);
                toLecturer(b, "Reminder", "Consultation reminder", text);
            }
        }
    }
}
