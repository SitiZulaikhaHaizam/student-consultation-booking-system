package data;

import authentication.Session;
import authentication.User;
import booking.Booking;
import booking.Slot;
import booking.Subject;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import lecturer.Lecturer;
import student.Student;

// Version 1 "database": ArrayLists kept in memory. The data is reset when the server restarts.
public class Database {
    private ArrayList<User> users = new ArrayList<>();
    private ArrayList<Subject> subjects = new ArrayList<>();
    private ArrayList<Slot> slots = new ArrayList<>();
    private ArrayList<Booking> bookings = new ArrayList<>();
    private ArrayList<Session> sessions = new ArrayList<>();

    // Sample data (simulated Student Portal) loaded when the server starts
    public Database() {
        Lecturer lecturer = new Lecturer("123456", "lect123", "Dr. Nurul Huda Ahmad", "huda@uum.edu.my");
        Student student = new Student("304930", "abc123", "Annur Najwa Maisarah", "najwa@student.uum.edu.my");
        users.add(student);
        users.add(lecturer);

        addSubject("STIW2014", "Web Application Development", lecturer, student);
        addSubject("STID1103", "Computer Applications", lecturer, student);
        addSubject("STID1013", "Programming I", lecturer, student);

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));
        slots.add(new Slot("STIW2014", "123456", today.plusDays(1).toString(), "10:00", "10:30"));
        slots.add(new Slot("STIW2014", "123456", today.plusDays(2).toString(), "14:00", "14:30"));
        slots.add(new Slot("STIW2014", "123456", today.plusDays(3).toString(), "09:30", "10:00"));
        slots.add(new Slot("STID1103", "123456", today.plusDays(1).toString(), "11:00", "11:30"));
    }

    private void addSubject(String code, String name, Lecturer lecturer, Student student) {
        Subject subject = new Subject(code, name, lecturer.getId(), lecturer.getName());
        subjects.add(subject);
        lecturer.addSubject(subject);
        student.addSubject(subject);
    }

    public ArrayList<Slot> getSlots() {
        return slots;
    }

    public ArrayList<Booking> getBookings() {
        return bookings;
    }

    public ArrayList<Session> getSessions() {
        return sessions;
    }

    public User findUser(String id) {
        for (User u : users) {
            if (u.getId().equals(id)) {
                return u;
            }
        }
        return null;
    }

    public Subject findSubject(String code) {
        for (Subject s : subjects) {
            if (s.getCode().equals(code)) {
                return s;
            }
        }
        return null;
    }

    public Slot findSlot(int id) {
        for (Slot s : slots) {
            if (s.getId() == id) {
                return s;
            }
        }
        return null;
    }

    public Booking findBooking(int id) {
        for (Booking b : bookings) {
            if (b.getId() == id) {
                return b;
            }
        }
        return null;
    }
}
