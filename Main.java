import data.Database;
import server.WebServer;

// Start here. Run this file in VS Code, then open http://localhost:3000
public class Main {
    public static void main(String[] args) {
        Database db = new Database();        // sample users, subjects and slots
        WebServer server = new WebServer(db);
        server.start(3000);
    }
}
