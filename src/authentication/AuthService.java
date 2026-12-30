package authentication;

import common.AppException;
import data.Database;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.ArrayList;

// Login, logout and checking who is logged in.
public class AuthService {
    // Automatic logout after this time without any activity
    private static final int IDLE_MINUTES = 30;

    private Database db;
    private SecureRandom random = new SecureRandom();

    public AuthService(Database db) {
        this.db = db;
    }

    public Session login(String id, String password) throws AppException, SQLException {
        if (id.isEmpty() || password.isEmpty()) {
            throw new AppException(400, "Please enter your ID and password.");
        }
        User user = db.findUser(id);
        if (user == null || !user.checkPassword(password)) {
            throw new AppException(401, "Invalid ID or password.");
        }
        String token = Long.toHexString(random.nextLong()) + Long.toHexString(random.nextLong());
        Session session = new Session(token, user);
        db.getSessions().add(session);
        return session;
    }

    public void logout(String token) {
        ArrayList<Session> sessions = db.getSessions();
        for (int i = sessions.size() - 1; i >= 0; i--) {
            if (sessions.get(i).getToken().equals(token)) {
                sessions.remove(i);
            }
        }
    }

    // Find the user of a session cookie. No session means HTTP 401.
    // active = true: the user did something, so the 30 minutes start again.
    public User getUser(String token, boolean active) throws AppException {
        for (Session s : db.getSessions()) {
            if (s.getToken().equals(token)) {
                if (s.isIdle(IDLE_MINUTES)) {
                    logout(token);
                    throw new AppException(401, "You were logged out after " + IDLE_MINUTES
                            + " minutes of inactivity. Please log in again.");
                }
                if (active) {
                    s.touch();
                }
                return s.getUser();
            }
        }
        throw new AppException(401, "Please log in first.");
    }

    // Role-based access control. Wrong role means HTTP 403.
    public void requireRole(User user, String role) throws AppException {
        if (!user.getRole().equals(role)) {
            throw new AppException(403, "Access denied.");
        }
    }
}
