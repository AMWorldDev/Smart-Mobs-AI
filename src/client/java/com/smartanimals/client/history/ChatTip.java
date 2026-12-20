package com.smartanimals.client.history;

public record ChatTip(String description, String mobId, long timestamp) {

    public ChatTip {
        if (description == null) description = "";
        if (mobId == null) mobId = "";
    }
}
