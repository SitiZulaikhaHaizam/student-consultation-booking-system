package booking;

import common.Json;
import common.JsonSerializable;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class Slot implements JsonSerializable, Comparable<Slot> {
    private int id;
    private String subjectCode;
    private String lecturerId;
    private String date;                // yyyy-MM-dd
    private String startTime;           // HH:mm
    private String endTime;             // HH:mm
    private String status;              // Available, Booked or Deleted

    // The id comes from the database (AUTO_INCREMENT)
    public Slot(int id, String subjectCode, String lecturerId, String date, String startTime, String endTime,
                String status) {
        this.id = id;
        this.subjectCode = subjectCode;
        this.lecturerId = lecturerId;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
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

    // MODIFICATION 2 (Prevent Double Booking): true if the start time has passed (Malaysia time)
    public boolean hasStarted() {
        return startsWithin(0);
    }

    // true if the slot starts in the given number of hours or less, or has already started
    public boolean startsWithin(int hours) {
        LocalDateTime start = LocalDateTime.parse(date + "T" + startTime);
        return !start.isAfter(LocalDateTime.now(ZoneId.of("Asia/Kuala_Lumpur")).plusHours(hours));
    }

    public void book() {
        status = "Booked";
    }

    public void release() {
        status = "Available";
    }

    // Closed by the lecturer. It is not shown to students any more.
    public void close() {
        status = "Deleted";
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
