package booking;

import common.Json;
import common.JsonSerializable;

public class Subject implements JsonSerializable {
    private String code;
    private String name;
    private String lecturerId;
    private String lecturerName;

    public Subject(String code, String name, String lecturerId, String lecturerName) {
        this.code = code;
        this.name = name;
        this.lecturerId = lecturerId;
        this.lecturerName = lecturerName;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getLecturerId() {
        return lecturerId;
    }

    public String getLecturerName() {
        return lecturerName;
    }

    @Override
    public String toJson() {
        return "{\"code\":" + Json.quote(code) + ",\"name\":" + Json.quote(name) + ",\"lecturer\":"
                + Json.quote(lecturerName) + ",\"lecturer_id\":" + Json.quote(lecturerId) + "}";
    }
}
