package common;

import java.util.ArrayList;

// Small helper to read and write JSON using ordinary String methods.
public class Json {

    // Read one value from a flat JSON text, e.g. read("{\"id\":\"1\"}", "id") returns 1
    public static String read(String body, String key) {
        String label = "\"" + key + "\"";
        int k = body.indexOf(label);
        if (k < 0) {
            return "";
        }
        int colon = body.indexOf(':', k + label.length());
        if (colon < 0) {
            return "";
        }
        int i = colon + 1;
        while (i < body.length() && body.charAt(i) == ' ') {
            i++;
        }
        StringBuilder value = new StringBuilder();
        if (i < body.length() && body.charAt(i) == '"') {      // text value
            i++;
            while (i < body.length() && body.charAt(i) != '"') {
                char c = body.charAt(i);
                if (c == '\\' && i + 1 < body.length()) {       // escaped character
                    i++;
                    char next = body.charAt(i);
                    if (next == 'n') {
                        value.append('\n');
                    } else {
                        value.append(next);
                    }
                } else {
                    value.append(c);
                }
                i++;
            }
        } else {                                                 // number value
            while (i < body.length() && body.charAt(i) != ',' && body.charAt(i) != '}') {
                value.append(body.charAt(i));
                i++;
            }
        }
        return value.toString().trim();
    }

    // Put text inside quotes and escape special characters
    public static String quote(String text) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\\') {
                sb.append('\\').append(c);
            } else if (c == '\n') {
                sb.append("\\n");
            } else if (c < 32) {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        return sb.append('"').toString();
    }

    // Convert a list of objects to a JSON array. Works for any list of JsonSerializable objects.
    public static String array(ArrayList<? extends JsonSerializable> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(list.get(i).toJson());   // polymorphism: each object uses its own toJson()
        }
        return sb.append(']').toString();
    }

    public static String ok() {
        return "{\"ok\":true}";
    }

    public static String error(String message) {
        return "{\"error\":" + quote(message) + "}";
    }
}
