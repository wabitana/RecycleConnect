package com.recycleconnect.dto;

public class RequestActionDto {
    private String notes;
    private String scheduledAt;

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(String scheduledAt) { this.scheduledAt = scheduledAt; }
}
