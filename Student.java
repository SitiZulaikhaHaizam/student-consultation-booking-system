package student;

import authentication.User;
import booking.Booking;
import booking.Slot;

// Student is a User (inheritance). The student ID is the matric number.
public class Student extends User {

    public Student(String id, String password, String name, String email) {
        super(id, password, name, email);   // call the parent constructor
    }

    @Override
    public String getRole() {
        return "student";
    }

    // A student owns the bookings that he or she made
    @Override
    public boolean ownsBooking(Booking booking) {
        return booking.getStudent().getId().equals(getId());
    }

    // A student may book a slot only for an enrolled subject and only if it is still available
    public boolean canBook(Slot slot) {
        return hasSubject(slot.getSubjectCode()) && slot.isAvailable();
    }
}
