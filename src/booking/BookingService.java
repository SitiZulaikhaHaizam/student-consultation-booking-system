package booking;

import common.AppException;
import data.Database;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import lecturer.Lecturer;
import notification.NotificationService;
import authentication.User;
import student.Student;


public class BookingService {
    // MODIFICATION 2 (Prevent Double Booking): one message, used by checks 1 and 3 in createBooking()
    private static final String SLOT_TAKEN = "This consultation slot is no longer available.";

    private Database db;
    private NotificationService notifications;

    public BookingService(Database db, NotificationService notifications) {
        this.db = db;
        this.notifications = notifications;
    }



    public ArrayList<Slot> getSlots(User user, String code) throws AppException, SQLException {
        Subject subject = db.findSubject(code);
        if (subject == null || !user.hasSubject(code)) {
            throw new AppException(403, "Not your subject.");
        }
        ArrayList<Slot> list = new ArrayList<>();
        for (Slot s : db.getSlots()) {
            if (s.getSubjectCode().equals(code) && s.getLecturerId().equals(subject.getLecturerId())) {
                list.add(s);
            }
        }
        Collections.sort(list);
        return list;
    }

    public void createSlot(Lecturer lecturer, String subjectCode, String date, String start, String end)
            throws AppException, SQLException {
        if (!lecturer.canManage(subjectCode)) {
            throw new AppException(403, "You do not teach this subject.");
        }
        checkSlotTime(lecturer, 0, date, start, end);
        db.addSlot(subjectCode, lecturer.getId(), date, start, end);
    }

    // Lecturer changes the date or time of an own slot. Only a slot that is not booked can be edited.
    public void editSlot(Lecturer lecturer, int slotId, String date, String start, String end)
            throws AppException, SQLException {
        Slot slot = db.findSlot(slotId);
        if (slot == null || !slot.getLecturerId().equals(lecturer.getId()) || !slot.isAvailable()) {
            throw new AppException(400, "Only unbooked slots can be edited.");
        }
        checkSlotTime(lecturer, slotId, date, start, end);
        if (!db.replaceSlot(slot, date, start, end)) {
            throw new AppException(400, "Only unbooked slots can be edited.");
        }
    }

    // Rules for the date and time, used by create and edit. editId is the slot being edited (0 = new slot).
    private void checkSlotTime(Lecturer lecturer, int editId, String date, String start, String end)
            throws AppException, SQLException {
        LocalDate slotDate;
        try {
            slotDate = LocalDate.parse(date);
            LocalTime.parse(start);
            LocalTime.parse(end);
        } catch (DateTimeParseException e) {
            throw new AppException(400, "Fill in date, start time and end time.");
        }
        if (start.length() != 5 || end.length() != 5) {
            throw new AppException(400, "Fill in date, start time and end time.");
        }
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));     // Malaysia time
        if (slotDate.isBefore(today)) {
            throw new AppException(400, "Date cannot be in the past.");
        }
        if (end.compareTo(start) <= 0) {
            throw new AppException(400, "End time must be after start time.");
        }
        // MODIFICATION 2: a slot earlier today can never be booked, so do not create it
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Kuala_Lumpur"));
        if (slotDate.isEqual(today) && !LocalTime.parse(start).isAfter(now)) {
            throw new AppException(400, "Start time has already passed.");
        }
        for (Slot s : db.getSlots()) {
            if (s.getId() != editId && s.getLecturerId().equals(lecturer.getId()) && s.overlaps(date, start, end)) {
                throw new AppException(409, "This slot overlaps with one of your existing slots.");
            }
        }
    }

    public void deleteSlot(Lecturer lecturer, int slotId) throws AppException, SQLException {
        Slot slot = db.findSlot(slotId);
        if (slot == null || !slot.getLecturerId().equals(lecturer.getId()) || !slot.isAvailable()) {
            throw new AppException(400, "Only unbooked slots can be deleted.");
        }
        db.deleteSlot(slotId);
    }



    public Booking createBooking(Student student, int slotId, String meetingMode, String groupMode,
                                 String topic, String membersText) throws AppException, SQLException {
        boolean modeOk = meetingMode.equals("FaceToFace") || meetingMode.equals("Online");
        boolean typeOk = groupMode.equals("Individual") || groupMode.equals("Group");
        if (!modeOk || !typeOk) {
            throw new AppException(400, "Choose the consultation type (Face-to-Face or Online) and session type.");
        }
        if (topic.isEmpty()) {
            throw new AppException(400, "Please state the topic of the consultation.");
        }
        checkLength(topic, 255, "Topic");
        ArrayList<GroupMember> members = new ArrayList<>();
        if (groupMode.equals("Group")) {
            String[] lines = membersText.split("\n");              // one member per line: name, matric no
            for (String line : lines) {
                String[] parts = line.split(",");
                String name = parts[0].trim();
                if (!name.isEmpty() && members.size() < 10) {
                    String matric = "";
                    if (parts.length > 1) {
                        matric = parts[1].trim();
                    }
                    checkLength(name, 100, "Member name");
                    checkLength(matric, 20, "Matric no");
                    members.add(new GroupMember(name, matric));
                }
            }
            if (members.isEmpty()) {
                throw new AppException(400, "Enter your group members (one per line: name, matric no).");
            }
        }
        Slot slot = db.findSlot(slotId);
        if (slot == null) {
            throw new AppException(400, "Invalid slot.");
        }
        if (!student.hasSubject(slot.getSubjectCode())) {          // only subjects the student is enrolled in
            throw new AppException(403, "You are not enrolled in this subject.");
        }
        // MODIFICATION 2, check 1: the slot is already Booked or its time has passed
        if (!student.canBook(slot)) {
            throw new AppException(409, SLOT_TAKEN);
        }
        // MODIFICATION 2, check 2: a student cannot be in two consultations at the same time
        for (Booking other : getBookings(student)) {
            boolean active = other.getStatus().equals("Pending") || other.getStatus().equals("Approved");
            if (active && other.getSlot().overlaps(slot.getDate(), slot.getStartTime(), slot.getEndTime())) {
                throw new AppException(409, "You already have a consultation at this time.");
            }
        }
        Booking booking = new Booking(slot, db.findSubject(slot.getSubjectCode()), student,
                meetingMode, groupMode, topic, members);
        // MODIFICATION 2, check 3: the database locks the slot. false means another student was faster.
        if (!db.addBooking(booking)) {
            throw new AppException(409, SLOT_TAKEN);
        }
        notifications.bookingCreated(booking);
        return booking;
    }

    // Bookings of the logged-in user, newest first. ownsBooking() is different for Student and Lecturer.
    public ArrayList<Booking> getBookings(User user) throws SQLException {
        ArrayList<Booking> list = new ArrayList<>();
        ArrayList<Booking> all = db.getBookings();
        for (int i = all.size() - 1; i >= 0; i--) {
            if (user.ownsBooking(all.get(i))) {
                list.add(all.get(i));
            }
        }
        return list;
    }

    // Both users can cancel. The lecturer must give a reason.
    public void cancel(User user, int id, String reason) throws AppException, SQLException {
        Booking booking = findOwnedBooking(user, id, user.getRole());
        if (user.getRole().equals("lecturer")) {
            checkLength(reason, 255, "Text");
            booking.cancelByLecturer(reason);
            db.updateBooking(booking);
            notifications.cancelledByLecturer(booking);
        } else {
            booking.cancel();
            db.updateBooking(booking);
            notifications.cancelledByStudent(booking);
        }
    }

    public void approve(User user, int id, String note) throws AppException, SQLException {
        checkLength(note, 255, "Text");
        Booking booking = findOwnedBooking(user, id, "lecturer");
        booking.approve(note);
        db.updateBooking(booking);
        notifications.bookingApproved(booking);
    }

    public void reject(User user, int id, String reason) throws AppException, SQLException {
        checkLength(reason, 255, "Text");
        Booking booking = findOwnedBooking(user, id, "lecturer");
        booking.reject(reason);
        db.updateBooking(booking);
        notifications.bookingRejected(booking);
    }

    public void complete(User user, int id) throws AppException, SQLException {
        Booking booking = findOwnedBooking(user, id, "lecturer");
        booking.complete();
        db.updateBooking(booking);
        notifications.bookingCompleted(booking);
    }

    // The text must fit in its database column (VARCHAR)
    private void checkLength(String text, int max, String label) throws AppException {
        if (text.length() > max) {
            throw new AppException(400, label + " is too long (maximum " + max + " characters).");
        }
    }

    // The booking must exist, belong to this user and the user must have the right role
    private Booking findOwnedBooking(User user, int id, String role) throws AppException, SQLException {
        Booking booking = db.findBooking(id);
        if (booking == null || !user.getRole().equals(role) || !user.ownsBooking(booking)) {
            throw new AppException(400, "This action is not allowed for this booking.");
        }
        return booking;
    }
}
