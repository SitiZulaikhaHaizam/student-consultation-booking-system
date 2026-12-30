package booking;

import common.AppException;
import common.Json;
import common.JsonSerializable;
import java.util.ArrayList;
import student.Student;

public class Booking implements JsonSerializable {
    private int id;
    private Slot slot;                          // the booked slot
    private Subject subject;
    private Student student;                    // the student who booked
    private String meetingMode;                 // FaceToFace or Online
    private String groupMode;                   // Individual or Group
    private String topic;
    private String status;
    private String note;                        // location or meeting link (set by lecturer)
    private String reason;                      // rejection reason
    private ArrayList<GroupMember> members;

    // New booking made by a student. The id is set after the database saves it.
    public Booking(Slot slot, Subject subject, Student student, String meetingMode, String groupMode,
                   String topic, ArrayList<GroupMember> members) {
        this.slot = slot;
        this.subject = subject;
        this.student = student;
        this.meetingMode = meetingMode;
        this.groupMode = groupMode;
        this.topic = topic;
        this.members = members;
        this.status = "Pending";
        this.note = "";
        this.reason = "";
    }

    // Existing booking read from the database (constructor overloading)
    public Booking(int id, Slot slot, Subject subject, Student student, String meetingMode, String groupMode,
                   String topic, ArrayList<GroupMember> members, String status, String note, String reason) {
        this(slot, subject, student, meetingMode, groupMode, topic, members);
        this.id = id;
        this.status = status;
        if (note != null) {             // empty (NULL) in the database until the lecturer approves
            this.note = note;
        }
        if (reason != null) {
            this.reason = reason;
        }
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Slot getSlot() {
        return slot;
    }

    public Student getStudent() {
        return student;
    }

    public String getMeetingMode() {
        return meetingMode;
    }

    public String getGroupMode() {
        return groupMode;
    }

    public String getTopic() {
        return topic;
    }

    public String getStatus() {
        return status;
    }

    public String getNote() {
        return note;
    }

    public String getReason() {
        return reason;
    }

    public ArrayList<GroupMember> getMembers() {
        return members;
    }

    // MODIFICATION 1 (Consultation Status): all status rules are in this one method.
    //   Pending  -> Approved, Rejected or Cancelled
    //   Approved -> Completed or Cancelled
    //   Rejected, Completed and Cancelled are final, so they cannot change any more.
    public boolean canChangeTo(String newStatus) {
        if (status.equals("Pending")) {
            return newStatus.equals("Approved") || newStatus.equals("Rejected") || newStatus.equals("Cancelled");
        }
        if (status.equals("Approved")) {
            return newStatus.equals("Completed") || newStatus.equals("Cancelled");
        }
        return false;
    }

    // MODIFICATION 1: stop a wrong status change and tell the user why
    private void checkChange(String newStatus) throws AppException {
        if (!canChangeTo(newStatus)) {
            throw new AppException(400, "This booking is already " + status + ". It cannot be changed to "
                    + newStatus + ".");
        }
    }

    // Student cancels: only Pending or Approved. The slot becomes Available again.
    public void cancel() throws AppException {
        checkChange("Cancelled");
        status = "Cancelled";
        slot.release();
    }

    // Lecturer approves: only Pending. A location or meeting link is required.
    public void approve(String newNote) throws AppException {
        checkChange("Approved");
        if (newNote.isEmpty()) {
            throw new AppException(400, "Enter the location (Face-to-Face) or meeting link (Online).");
        }
        status = "Approved";
        note = newNote;
    }

    // Lecturer rejects: only Pending. The slot becomes Available again.
    public void reject(String newReason) throws AppException {
        checkChange("Rejected");
        status = "Rejected";
        reason = newReason;
        slot.release();
    }

    // Lecturer completes: only Approved.
    public void complete() throws AppException {
        checkChange("Completed");
        status = "Completed";
    }

    @Override
    public String toJson() {
        return "{\"id\":" + id + ",\"slot_id\":" + slot.getId()
                + ",\"student\":" + Json.quote(student.getId())
                + ",\"subject\":" + Json.quote(subject.getCode())
                + ",\"mode\":" + Json.quote(meetingMode)
                + ",\"type\":" + Json.quote(groupMode)
                + ",\"topic\":" + Json.quote(topic)
                + ",\"status\":" + Json.quote(status)
                + ",\"note\":" + Json.quote(note)
                + ",\"reason\":" + Json.quote(reason)
                + ",\"date\":" + Json.quote(slot.getDate())
                + ",\"start\":" + Json.quote(slot.getStartTime())
                + ",\"end\":" + Json.quote(slot.getEndTime())
                + ",\"lecturer\":" + Json.quote(slot.getLecturerId())
                + ",\"subjectName\":" + Json.quote(subject.getName())
                + ",\"lecturerName\":" + Json.quote(subject.getLecturerName())
                + ",\"studentName\":" + Json.quote(student.getName())
                + ",\"members\":" + Json.array(members) + "}";
    }
}
