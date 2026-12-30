package authentication;


public class Session {
    private String token;
    private User user;
    private long lastActive = System.currentTimeMillis();   // time of the last activity

    public Session(String token, User user) {
        this.token = token;
        this.user = user;
    }

    public void touch() {
        lastActive = System.currentTimeMillis();
    }

    // true if there was no activity for the given number of minutes
    public boolean isIdle(int minutes) {
        return System.currentTimeMillis() - lastActive > minutes * 60000L;
    }

    public String getToken() {
        return token;
    }

    public User getUser() {
        return user;
    }
}
