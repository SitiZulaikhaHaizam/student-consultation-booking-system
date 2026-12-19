package booking;

import common.Json;
import common.JsonSerializable;

public class GroupMember implements JsonSerializable {
    private String name;
    private String matricNo;

    public GroupMember(String name, String matricNo) {
        this.name = name;
        this.matricNo = matricNo;
    }

    public String getName() {
        return name;
    }

    public String getMatricNo() {
        return matricNo;
    }

    @Override
    public String toJson() {
        return "{\"name\":" + Json.quote(name) + ",\"matric\":" + Json.quote(matricNo) + "}";
    }
}
