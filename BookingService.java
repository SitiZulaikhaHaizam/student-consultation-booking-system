package booking;

import common.AppException;
import data.Database;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import lecturer.Lecturer;
import authentication.User;
import student.Student;

// All the rules for slots and bookings.
// The server handles one request at a time, so checking a slot and booking it cannot be interrupted
// by another student (this prevents double booking).
public class BookingService {
    private Database db;

    public BookingService(Database db) {
        this.db = db;
    }

    // ---------- slots ----------

    // Slots of one subject, sorted by date and time. The user must be enrolled in / teach the subject.
    public ArrayList<Slot> getSlots(User user, String code) throws AppException {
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
            throws AppException {
        if (!lecturer.canManage(subjectCode)) {
            throw new AppException(403, "You do not teach this subject.");
        }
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
        for (Slot s : db.getSlots()) {
            if (s.getLecturerId().equals(lecturer.getId()) && s.overlaps(date, start, end)) {
                throw new AppException(409, "This slot overlaps with one of your existing slots.");
            }
        }
        db.getSlots().add(new Slot(subjectCode, lecturer.getId(), date, start, end));
    }

    public void deleteSlot(Lecturer lecturer, int slotId) throws AppException {
        Slot slot = db.findSlot(slotId);
        if (slot == null || !slot.getLecturerId().equals(lecturer.getId()) || !slot.isAvailable()) {
            throw new AppException(400, "Only unbooked slots can be deleted.");
        }
        db.getSlots().remove(slot);
    }

    // ---------- bookings ----------

    public Booking createBooking(Student student, int slotId, String meetingMode, String groupMode,
                                 String topic, String membersText) throws AppException {
        boolean modeOk = meetingMode.equals("FaceToFace") || meetingMode.equals("Online");
        boolean typeOk = groupMode.equals("Individual") || groupMode.equals("Group");
        if (!modeOk || !typeOk) {
            throw new AppException(400, "Choose consultation type and meeting mode.");
        }
        if (topic.isEmpty()) {
            throw new AppException(400, "Please state the topic of the consultation.");
        }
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
                    members.add(new GroupMember(name, matric));
                }
            }
            if (members.isEmpty()) {
                throw new AppException(400, "Enter your group members (one per line: name, matric no).");
            }
        }
        Slot slot = db.findSlot(slotId);
        if (slot == null || !student.hasSubject(slot.getSubjectCode())) {
            throw new AppException(400, "Invalid slot.");
        }
        if (!student.canBook(slot)) {                              // slot already Booked
            throw new AppException(409, "This consultation slot is no longer available.");
        }
        slot.book();                                               // lock the slot
        Booking booking = new Booking(slot, db.findSubject(slot.getSubjectCode()), student,
                meetingMode, groupMode, topic, members);
        db.getBookings().add(booking);
        return booking;
    }

    // Bookings of the logged-in user, newest first. ownsBooking() is different for Student and Lecturer.
    public ArrayList<Booking> getBookings(User user) {
        ArrayList<Booking> list = new ArrayList<>();
        ArrayList<Booking> all = db.getBookings();
        for (int i = all.size() - 1; i >= 0; i--) {
            if (user.ownsBooking(all.get(i))) {
                list.add(all.get(i));
            }
        }
        return list;
    }

    public void cancel(User user, int id) throws AppException {
        findOwnedBooking(user, id, "student").cancel();
    }

    public void approve(User user, int id, String note) throws AppException {
        findOwnedBooking(user, id, "lecturer").approve(note);
    }

    public void reject(User user, int id, String reason) throws AppException {
        findOwnedBooking(user, id, "lecturer").reject(reason);
    }

    public void complete(User user, int id) throws AppException {
        findOwnedBooking(user, id, "lecturer").complete();
    }

    // The booking must exist, belong to this user and the user must have the right role
    private Booking findOwnedBooking(User user, int id, String role) throws AppException {
        Booking booking = db.findBooking(id);
        if (booking == null || !user.getRole().equals(role) || !user.ownsBooking(booking)) {
            throw new AppException(400, "This action is not allowed for this booking.");
        }
        return booking;
    }
}
