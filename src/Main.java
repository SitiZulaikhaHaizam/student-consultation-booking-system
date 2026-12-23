import data.Database;
import java.io.IOException;
import java.sql.SQLException;
import server.WebServer;

// Start here. Run this file in VS Code, then open http://localhost:3000
public class Main {
    public static void main(String[] args) {
        try {
            Database db = new Database(WebServer.findRoot());   // connect to the SQL database
            WebServer server = new WebServer(db);
            server.start(3000);
            db.startConsole();                                  // web page to view the tables
        } catch (SQLException e) {
            System.out.println("Cannot open the database: " + e.getMessage());
            System.out.println("1. Stop the old terminal if the system is already running, then run again.");
            System.out.println("2. Open the folder that contains README.md in VS Code (the lib folder must be there).");
        } catch (IOException e) {
            System.out.println("Cannot read database/database.sql: " + e.getMessage());
        }
    }
}
