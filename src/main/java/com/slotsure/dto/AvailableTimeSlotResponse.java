
package com.slotsure.dto;

import java.time.LocalTime;

/**
 * Represents one generated appointment time slot.
 */
public class AvailableTimeSlotResponse {

    private LocalTime startTime;
    private LocalTime endTime;

    public AvailableTimeSlotResponse() {
    }

    public AvailableTimeSlotResponse(LocalTime startTime, LocalTime endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }
}
