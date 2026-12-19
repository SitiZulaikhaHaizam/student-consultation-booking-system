package lecturer;

import authentication.User;
import booking.Booking;

// Lecturer is a User (inheritance).
public class Lecturer extends User {

    public Lecturer(String id, String password, String name, String email) {
        super(id, password, name, email);
    }

    @Override
    public String getRole() {
        return "lecturer";
    }

    // A lecturer owns the bookings made on his or her slots
    @Override
    public boolean ownsBooking(Booking booking) {
        return booking.getSlot().getLecturerId().equals(getId());
    }

    // A lecturer can create slots only for the subjects he or she teaches
    public boolean canManage(String subjectCode) {
        return hasSubject(subjectCode);
    }
}
