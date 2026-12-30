package authentication;

import booking.Booking;
import booking.Subject;
import common.Json;
import common.JsonSerializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;


public abstract class User implements JsonSerializable {
    private String id;
    private String passwordHash;
    private String name;
    private String email;
    private String program = "";        // programme (student) or department (lecturer)
    private ArrayList<Subject> subjects = new ArrayList<>();

    public User(String id, String passwordHash, String name, String email) {
        this.id = id;
        this.passwordHash = passwordHash;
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

    public String getProgram() {
        return program;
    }

    public void setProgram(String program) {
        this.program = program;
    }

    public boolean checkPassword(String input) {
        return passwordHash.equals(hash(input));
    }

    // Change a password into a SHA-256 code. The code cannot be changed back into the password.
    public static String hash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] code = md.digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(code);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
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
                + ",\"email\":" + Json.quote(email) + ",\"program\":" + Json.quote(program) + ",\"subjects\":" + Json.array(subjects) + "}";
    }
}
