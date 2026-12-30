package notification;

import common.Json;
import common.JsonSerializable;

// One message to one user, shown when the user clicks the notification button.
public class Notification implements JsonSerializable {
    private int id;
    private String type;            // New, Approved, Rejected, Completed, Cancelled or Reminder
    private String title;
    private String message;
    private boolean read;           // false = new message, counted on the button
    private String createdAt;       // yyyy-MM-dd HH:mm (Malaysia time)

    public Notification(int id, String type, String title, String message, boolean read, String createdAt) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.message = message;
        this.read = read;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public boolean isRead() {
        return read;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toJson() {
        return "{\"id\":" + id + ",\"type\":" + Json.quote(type) + ",\"title\":" + Json.quote(title)
                + ",\"message\":" + Json.quote(message) + ",\"read\":" + read
                + ",\"created\":" + Json.quote(createdAt) + "}";
    }
}
