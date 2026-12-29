package com.slotsure.dto;

/**
 * Response DTO containing admin dashboard statistics.
 */
public class AdminDashboardResponse {

    private long totalPatients;
    private long totalDoctors;
    private long pendingDoctors;
    private long approvedDoctors;
    private long rejectedDoctors;

    private long totalAppointments;
    private long bookedAppointments;
    private long acceptedAppointments;
    private long rejectedAppointments;
    private long cancelledAppointments;
    private long completedAppointments;

    public AdminDashboardResponse() {
    }

    public AdminDashboardResponse(
            long totalPatients,
            long totalDoctors,
            long pendingDoctors,
            long approvedDoctors,
            long rejectedDoctors,
            long totalAppointments,
            long bookedAppointments,
            long acceptedAppointments,
            long rejectedAppointments,
            long cancelledAppointments,
            long completedAppointments) {

        this.totalPatients = totalPatients;
        this.totalDoctors = totalDoctors;
        this.pendingDoctors = pendingDoctors;
        this.approvedDoctors = approvedDoctors;
        this.rejectedDoctors = rejectedDoctors;
        this.totalAppointments = totalAppointments;
        this.bookedAppointments = bookedAppointments;
        this.acceptedAppointments = acceptedAppointments;
        this.rejectedAppointments = rejectedAppointments;
        this.cancelledAppointments = cancelledAppointments;
        this.completedAppointments = completedAppointments;
    }

    public long getTotalPatients() { return totalPatients; }
    public long getTotalDoctors() { return totalDoctors; }
    public long getPendingDoctors() { return pendingDoctors; }
    public long getApprovedDoctors() { return approvedDoctors; }
    public long getRejectedDoctors() { return rejectedDoctors; }
    public long getTotalAppointments() { return totalAppointments; }
    public long getBookedAppointments() { return bookedAppointments; }
    public long getAcceptedAppointments() { return acceptedAppointments; }
    public long getRejectedAppointments() { return rejectedAppointments; }
    public long getCancelledAppointments() { return cancelledAppointments; }
    public long getCompletedAppointments() { return completedAppointments; }
}