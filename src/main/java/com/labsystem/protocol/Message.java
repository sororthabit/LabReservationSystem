package com.labsystem.protocol;

import java.io.Serializable;
import java.util.Map;

public class Message implements Serializable {

    private static final long serialVersionUID = 1L;

    private String type;
    private Map<String, String> data;

    public Message(String type, Map<String, String> data) {
        this.type = type;
        this.data = data;
    }

    public String getType() {
        return type;
    }

    public Map<String, String> getData() {
        return data;
    }
}
