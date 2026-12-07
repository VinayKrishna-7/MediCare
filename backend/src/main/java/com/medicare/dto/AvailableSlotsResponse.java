package com.medicare.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class AvailableSlotsResponse {
    private Long doctorId;
    private String doctorName;
    private LocalDate date;
    private List<LocalTime> availableSlots;
    private List<LocalTime> bookedSlots;

    public AvailableSlotsResponse(Long doctorId, String doctorName, LocalDate date, List<LocalTime> availableSlots, List<LocalTime> bookedSlots) {
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.date = date;
        this.availableSlots = availableSlots;
        this.bookedSlots = bookedSlots;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public LocalDate getDate() {
        return date;
    }

    public List<LocalTime> getAvailableSlots() {
        return availableSlots;
    }

    public List<LocalTime> getBookedSlots() {
        return bookedSlots;
    }
}
