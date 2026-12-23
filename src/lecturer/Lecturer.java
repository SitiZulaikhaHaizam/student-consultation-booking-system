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

   
    @Override
    public boolean ownsBooking(Booking booking) {
        return booking.getSlot().getLecturerId().equals(getId());
    }

   
    public boolean canManage(String subjectCode) {
        return hasSubject(subjectCode);
    }
}
