STIWK2014 Software Engineering,
First Semester | Session 2026/2027 (A261)
Group KACIP

Group Member
1. Siti Zulaikha binti Haizam [312356]
2. Annur Najwa Maisarah binti Anuar [304930]
3. Nurain Farisha binti Mohd Fadhil [311075]

# Project Description 
The Student Consultation Booking System is a web-based system designed to help students book consultation appointments with lecturers.

The system allows students to view available consultation slots, submit consultation requests, and manage their appointments. Lecturers can manage their availability and approve or reject consultation requests.

# Project Objective 
- To provide an online platform where students can view available consultation slots and request appointments based on the subjects they are enrolled in.
- To help lecturers manage consultation schedules by creating slots per subject and reviewing student booking requests.
- To reduce overlapping appointments and prevent multiple students from booking the same slot, including simultaneous bookings.
- To support individual and group consultations, in Face-to-Face or Online mode.
- To keep students and lecturers informed through automated notifications and reminders in the system.
- To allow students and lecturers to monitor booking status easily (Pending, Approved, Rejected, Completed, Cancelled).
- To simulate integration with a Student Portal so that user profiles and subject enrolment are retrieved automatically after login.

# Working System Version 1
- Student and lecturer login (simulated Student Portal)
- Lecturer creates and deletes consultation slots
- Student views available slots and makes a booking (Individual/Group, Face-to-Face/Online)
- Student views and cancels bookings (filter by status)
- Lecturer views booking requests, approves (with location/link) or rejects (with reason), and marks as completed
- Double booking prevention
- Data saved in an SQL database (H2), so it is still there after a restart
- Passwords saved as SHA-256 hash

# Code Modification (D4)
Every changed part has a comment `MODIFICATION 1` to `MODIFICATION 4` in the code. In VS Code press `Ctrl + Shift + F` and search for it.

| Modification | What changed | Main files | Contributor |
|---|---|---|---|
| 1. Consultation Status | One method holds all status rules, clear message for a wrong change, progress line, confirmation before Completed | `Booking.java`, `common.js`, `main.js` | Annur Najwa Maisarah |
| 2. Prevent Double Booking | Three checks: slot taken or time passed, student already has a consultation at that time, database lock | `BookingService.java`, `Slot.java`, `Student.java`, `Database.java` | Annur Najwa Maisarah |
| 3. Consultation Type | Online needs a valid link that can be clicked, Face-to-Face shows the location | `Booking.java`, `common.js`, `student.js` | Annur Najwa Maisarah |
| 4. Improve Consultation Listing | Search, date range and status buttons for the consultation list | `common.js`, `booking.js`, `lecturer.js` | Annur Najwa Maisarah |

# Final Version
- Lecturer edits the date or time of a slot that is not booked
- Notification button in the top bar for every booking update, newest first, with the number of new notifications
- Reminder notification to the student and the lecturer 30 minutes before an approved consultation
- Lecturer cancels an approved consultation with a reason
- An approved consultation can only be cancelled at least 2 hours before it starts (`CANCEL_HOURS` in `Booking.java`)
- Next consultation shown on the student dashboard
- Automatic logout after 30 minutes of inactivity
- A student can only see and book the subjects they are enrolled in
- Clear message if the simulated Student Portal does not respond

The Student Portal is simulated with sample data. The system is not connected to the real university portal.

## Technology
Java (object-oriented, built-in `HttpServer`, no framework), HTML, CSS, JavaScript (Fetch API, JSON). Data is saved in an **H2** SQL database through JDBC. H2 is a relational database written in Java, so there is no database server to install: it only needs `lib/h2-2.4.240.jar`. All SQL is in `src/data/Database.java`, and the 7 tables are in `database/database.sql`. The same tables also work in MySQL.

# How to run
Requires JDK 17 or newer.

**In VS Code (Extension Pack for Java):** open this folder, open `src/Main.java` and click **Run**.

**Or from the terminal:** `run.bat` (Windows) or `./run.sh` (Mac/Linux).

Then open **http://localhost:3000** in the browser (do not use Live Server). Keep the terminal open while using the system.

| Role    | ID     | Password| Programme and subjects |
|---------|--------|---------|---|
| Student | 304930 | abc123  | IT: STIW2014, STID1103, STID1013, STIW2024 |
| Student | 312356 | abc123  | IT: STIW2014, STID1103, STID1013, STIW2024 |
| Student | 311075 | abc123  | IT: STIW2014, STID1103, STID1013, STIW2024 |
| Student | 305512 | abc123  | Accounting: BKAL1013, BKAF1023 |
| Lecturer| 123456 | lect123 | IT: STIW2014, STID1103, STID1013 |
| Lecturer| 654321 | lect123 | IT: STIW2024 |
| Lecturer| 222333 | lect123 | Accounting: BKAL1013, BKAF1023 |

To test double booking, log in as two students at the same time: one in a normal window and one in an Incognito window.

# Database
- The tables and sample data are created automatically on the first run.
- The data is saved in the user's home folder, in the file `scbs.mv.db` (Windows: `C:\Users\<name>\scbs.mv.db`).
- To view the tables while the system is running, open **http://localhost:8082**, set JDBC URL to `jdbc:h2:~/scbs`, User Name to `sa`, leave the password empty and click **Connect**.
- To start again with new sample data, stop the system, delete `scbs.mv.db` and run again.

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
│   ├── notification/          Notification, NotificationService, notification.js
│   ├── common/                AppException, JsonSerializable, Json
│   ├── data/                  Database (SQL connection, all queries, sample data)
│   └── server/                WebServer (API and file serving)
├── lib/h2-2.4.240.jar         H2 database (JDBC driver)
├── database/database.sql      CREATE TABLE for the 7 tables
├── assets/ (css, js, images)
└── PROJECT REQUIREMENT/       D1, D2, D3 and D4 reports
```
