package authentication;

import booking.Booking;
import booking.Subject;
import common.Json;
import common.JsonSerializable;
import java.util.ArrayList;

// Parent class of Student and Lecturer (Week 5-7: inheritance and abstract class).
// Fields are private (encapsulation) and accessed through getters.
public abstract class User implements JsonSerializable {
    private String id;
    private String password;
    private String name;
    private String email;
    private ArrayList<Subject> subjects = new ArrayList<>();

    public User(String id, String password, String name, String email) {
        this.id = id;
        this.password = password;
        this.name = name;
        this.email = email;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public boolean checkPassword(String input) {
        return password.equals(input);
    }

    public void addSubject(Subject subject) {
        subjects.add(subject);
    }

    public ArrayList<Subject> getSubjects() {
        return subjects;
    }

    // true if this user is enrolled in (student) or teaches (lecturer) the subject
    public boolean hasSubject(String code) {
        for (Subject s : subjects) {
            if (s.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    // Abstract methods: Student and Lecturer must write their own version (polymorphism)
    public abstract String getRole();

    public abstract boolean ownsBooking(Booking booking);

    @Override
    public String toJson() {
        return "{\"id\":" + Json.quote(id) + ",\"name\":" + Json.quote(name) + ",\"role\":" + Json.quote(getRole())
                + ",\"email\":" + Json.quote(email) + ",\"subjects\":" + Json.array(subjects) + "}";
    }
}
