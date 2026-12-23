STIWK2014 Software Engineering,
First Semester | Session 2026/2027 (A261)
Group KACIP

| Name                             | Matric |
| Siti Zulaikha binti Haizam       | 312356 |
| Annur Najwa Maisarah binti Anuar | 304930 |
| Nurain Farisha binti Mohd Fadhil | 311075 |

# Project Description 
The Student Consultation Booking System is a web-based system designed to help students book consultation appointments with lecturers.

The system allows students to view available consultation slots, submit consultation requests, and manage their appointments. Lecturers can manage their availability and approve or reject consultation requests.

# Project Objective 
- To provide an online platform where students can view available consultation slots and request appointments based on the subjects they are enrolled in.
- To help lecturers manage consultation schedules by creating slots per subject and reviewing student booking requests.
- To reduce overlapping appointments and prevent multiple students from booking the same slot, including simultaneous bookings.
- To support individual and group consultations, in Face-to-Face or Online mode.
- To keep students and lecturers informed through automated email notifications and reminders.
- To allow students and lecturers to monitor booking status easily (Pending, Approved, Rejected, Completed, Cancelled).
- To simulate integration with a Student Portal so that user profiles and subject enrolment are retrieved automatically after login.

# Working System Version 1
- Student and lecturer login (simulated Student Portal)
- Lecturer creates and deletes consultation slots
- Student views available slots and makes a booking (Individual/Group, Face-to-Face/Online)
- Student views and cancels bookings (filter by status)
- Lecturer views booking requests, approves (with location/link) or rejects (with reason), and marks as completed
- Double booking prevention

Not yet in Version 1: email notifications and reminders, edit slot, 30-minute auto logout, password hashing, real database connection.

## Technology
Java (object-oriented, built-in `HttpServer`, no framework), HTML, CSS, JavaScript (Fetch API, JSON). Version 1 keeps data in memory using `ArrayList`. `database/database.sql` is the MySQL design for the next version.

# How to run
Requires JDK 17 or newer.

**In VS Code (Extension Pack for Java):** open this folder, open `src/Main.java` and click **Run**.

**Or from the terminal:** `run.bat` (Windows) or `./run.sh` (Mac/Linux).

Then open **http://localhost:3000** in the browser (do not use Live Server). Keep the terminal open while using the system.

| Role    | ID     | Password|
|---------|--------|---------|
| Student | 304930 | abc123  |
| Lecturer| 123456 | lect123 |

Data is reset every time the server restarts.

# Folder structure
```
STUDENT-CONSULTATION-BOOKING-SYSTEM/
├── README.md
├── run.bat / run.sh
├── src/
│   ├── Main.java              starts the server
│   ├── index.html             main page
│   ├── authentication/        User, Session, AuthService, auth.js (login screen)
│   ├── student/               Student, student.js (dashboard, slots, request form)
│   ├── lecturer/              Lecturer, lecturer.js (slot management, requests)
│   ├── booking/               Subject, Slot, GroupMember, Booking, BookingService, booking.js
│   ├── common/                AppException, JsonSerializable, Json
│   ├── data/                  Database (in-memory ArrayLists + sample data)
│   └── server/                WebServer (API and file serving)
├── database/database.sql
├── assets/ (css, js, images)
└── documentation/D3/
```
