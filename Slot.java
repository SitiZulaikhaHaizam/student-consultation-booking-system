package booking;

import common.Json;
import common.JsonSerializable;

// One consultation slot created by a lecturer. Comparable lets us sort slots by date and time.
public class Slot implements JsonSerializable, Comparable<Slot> {
    private static int nextId = 1;      // static: one counter shared by all slots

    private int id;
    private String subjectCode;
    private String lecturerId;
    private String date;                // yyyy-MM-dd
    private String startTime;           // HH:mm
    private String endTime;             // HH:mm
    private String status;              // Available or Booked

    public Slot(String subjectCode, String lecturerId, String date, String startTime, String endTime) {
        this.id = nextId;
        nextId++;
        this.subjectCode = subjectCode;
        this.lecturerId = lecturerId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = "Available";
    }

    public int getId() {
        return id;
    }

    public String getSubjectCode() {
        return subjectCode;
    }

    public String getLecturerId() {
        return lecturerId;
    }

    public String getDate() {
        return date;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public String getStatus() {
        return status;
    }

    public boolean isAvailable() {
        return status.equals("Available");
    }

    public void book() {
        status = "Booked";
    }

    public void release() {
        status = "Available";
    }

    // true if the given time range overlaps with this slot (same date)
    public boolean overlaps(String otherDate, String otherStart, String otherEnd) {
        return date.equals(otherDate) && startTime.compareTo(otherEnd) < 0 && endTime.compareTo(otherStart) > 0;
    }

    @Override
    public int compareTo(Slot other) {
        int result = date.compareTo(other.date);
        if (result != 0) {
            return result;
        }
        return startTime.compareTo(other.startTime);
    }

    @Override
    public String toJson() {
        return "{\"id\":" + id + ",\"subject\":" + Json.quote(subjectCode) + ",\"date\":" + Json.quote(date)
                + ",\"start\":" + Json.quote(startTime) + ",\"end\":" + Json.quote(endTime)
                + ",\"status\":" + Json.quote(status) + "}";
    }
}
