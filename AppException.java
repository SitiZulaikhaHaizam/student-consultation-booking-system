package common;

// Our own exception (Week 8-9). It is a checked exception, so methods must declare "throws AppException".
// It carries the HTTP status code (400, 401, 403, 404, 409) together with the error message.
public class AppException extends Exception {
    private int status;

    public AppException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
