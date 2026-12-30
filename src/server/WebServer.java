package server;

import authentication.AuthService;
import authentication.Session;
import authentication.User;
import booking.BookingService;
import common.AppException;
import common.Json;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import data.Database;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import lecturer.Lecturer;
import notification.NotificationService;
import student.Student;

// The web server. It implements HttpHandler (interface): handle() is called for every request from the browser.
// URLs that start with /api/ are the system functions. Other URLs return the HTML, CSS and JavaScript files.
public class WebServer implements HttpHandler {
    private AuthService auth;
    private BookingService bookingService;
    private NotificationService notificationService;
    private Database db;
    private Path root;                        

    public WebServer(Database db) {
        auth = new AuthService(db);
        this.db = db;
        notificationService = new NotificationService(db);
        bookingService = new BookingService(db, notificationService);
        root = findRoot();
    }

    
    public static Path findRoot() {
        Path here = Path.of("").toAbsolutePath();
        Path[] choices = {here, here.getParent(), here.resolve("STUDENT-CONSULTATION-BOOKING-SYSTEM")};
        for (Path p : choices) {
            if (p != null && Files.isRegularFile(p.resolve("src/index.html"))) {
                return p;
            }
        }
        System.out.println("WARNING: cannot find src/index.html. Open the project folder in VS Code and run again.");
        return here;
    }

    public void start(int port) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", this);
            server.start();
            notificationService.start();            // reminders in the background
            System.out.println("Running at http://localhost:" + port);
            System.out.println("Project folder: " + root);
            System.out.println("Student : 304930 / abc123");
            System.out.println("Lecturer: 123456 / lect123");
        } catch (IOException e) {
            System.out.println("Cannot start the server on port " + port + ": " + e.getMessage());
            System.out.println("Close any other running server (stop the old terminal) and try again.");
        }
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (!path.startsWith("/api/")) {
            serveFile(ex, path);
            return;
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        int status = 200;
        String out;
        try {
            synchronized (db) {                          // the reminder thread uses the same database connection
                out = route(ex, ex.getRequestMethod(), path.substring(5).split("/"), body);
            }
        } catch (AppException e) {                       // expected problems: wrong password, slot taken, ...
            status = e.getStatus();
            out = Json.error(e.getMessage());
        } catch (SQLException e) {                       // database problem
            e.printStackTrace();
            status = 500;
            out = Json.error("Database error.");
        } catch (RuntimeException e) {                   // unexpected bug
            e.printStackTrace();
            status = 500;
            out = Json.error("Server error.");
        }
        send(ex, status, "application/json", out.getBytes(StandardCharsets.UTF_8));
    }

     
    private String route(HttpExchange ex, String method, String[] p, String body) throws AppException, SQLException {
        String name = p[0];

        if (name.equals("login") && method.equals("POST")) {
            Session session;
            try {
                session = auth.login(Json.read(body, "id"), Json.read(body, "password"));
            } catch (SQLException e) {
                throw new AppException(503, "The Student Portal is not responding. Please try again later.");
            }
            ex.getResponseHeaders().add("Set-Cookie", "sid=" + session.getToken() + "; Path=/; HttpOnly");
            return session.getUser().toJson();
        }
        if (name.equals("logout")) {
            auth.logout(getToken(ex));
            ex.getResponseHeaders().add("Set-Cookie", "sid=; Path=/; Max-Age=0");
            return Json.ok();
        }

        // The page checks for new notifications by itself, so that request does not count as user activity
        boolean checking = name.equals("notifications") && method.equals("GET");
        User me = auth.getUser(getToken(ex), !checking);            

        if (name.equals("me")) {
            return me.toJson();
        }
        if (name.equals("subjects") && p.length == 3) {                       // GET /api/subjects/{code}/slots
            return Json.array(bookingService.getSlots(me, p[1]));
        }
        if (name.equals("notifications") && method.equals("POST")) {          // POST /api/notifications: all read
            notificationService.markAsRead(me);
            return Json.ok();
        }
        if (name.equals("notifications")) {                                   // GET /api/notifications
            return Json.array(notificationService.getNotifications(me));
        }
        if (name.equals("slots")) {                                           // lecturer only
            auth.requireRole(me, "lecturer");
            Lecturer lecturer = (Lecturer) me;
            if (method.equals("POST")) {                                      // POST /api/slots
                bookingService.createSlot(lecturer, Json.read(body, "subject"), Json.read(body, "date"),
                        Json.read(body, "start"), Json.read(body, "end"));
                return Json.ok();
            }
            if (p.length == 2 && method.equals("PUT")) {                      // PUT /api/slots/{id}
                bookingService.editSlot(lecturer, toInt(p[1]), Json.read(body, "date"),
                        Json.read(body, "start"), Json.read(body, "end"));
                return Json.ok();
            }
            if (p.length == 2 && method.equals("DELETE")) {                   // DELETE /api/slots/{id}
                bookingService.deleteSlot(lecturer, toInt(p[1]));
                return Json.ok();
            }
        }
        if (name.equals("bookings")) {
            if (p.length == 1 && method.equals("GET")) {                      // GET /api/bookings
                return Json.array(bookingService.getBookings(me));
            }
            if (p.length == 1 && method.equals("POST")) {                     // POST /api/bookings (student only)
                auth.requireRole(me, "student");
                return bookingService.createBooking((Student) me, toInt(Json.read(body, "slot_id")),
                        Json.read(body, "consultation_type"), Json.read(body, "group_mode"),
                        Json.read(body, "topic"), Json.read(body, "members")).toJson();
            }
            if (p.length == 3 && method.equals("POST")) {                     // POST /api/bookings/{id}/{action}
                return doAction(me, toInt(p[1]), p[2], Json.read(body, "text"));
            }
        }
        throw new AppException(404, "Not found.");
    }

    private String doAction(User me, int id, String action, String text) throws AppException, SQLException {
        if (action.equals("cancel")) {
            bookingService.cancel(me, id, text);
        } else if (action.equals("approve")) {
            bookingService.approve(me, id, text);
        } else if (action.equals("reject")) {
            bookingService.reject(me, id, text);
        } else if (action.equals("complete")) {
            bookingService.complete(me, id);
        } else {
            throw new AppException(404, "Not found.");
        }
        return Json.ok();
    }

    
    private String getToken(HttpExchange ex) {
        String cookie = ex.getRequestHeaders().getFirst("Cookie");
        if (cookie == null) {
            return "";
        }
        for (String part : cookie.split(";")) {
            if (part.trim().startsWith("sid=")) {
                return part.trim().substring(4);
            }
        }
        return "";
    }

    private int toInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

 
    private void serveFile(HttpExchange ex, String path) throws IOException {
        String rel;
        if (path.equals("/")) {
            rel = "src/index.html";
        } else {
            rel = path.substring(1);
        }
        String type = contentType(rel);
        Path file = root.resolve(rel).normalize();
        if (type == null || !file.startsWith(root) || !Files.isRegularFile(file)) {
            send(ex, 404, "text/plain", "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        send(ex, 200, type, Files.readAllBytes(file));
    }

    
    private String contentType(String rel) {
        if (rel.equals("src/index.html")) {
            return "text/html; charset=utf-8";
        }
        if (!rel.startsWith("assets/") && !rel.startsWith("src/")) {
            return null;
        }
        if (rel.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (rel.endsWith(".js")) {
            return "text/javascript; charset=utf-8";
        }
        if (rel.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (rel.endsWith(".png")) {
            return "image/png";
        }
        return null;
    }

    private void send(HttpExchange ex, int status, String type, byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, data.length);
        ex.getResponseBody().write(data);
        ex.close();
    }
}
