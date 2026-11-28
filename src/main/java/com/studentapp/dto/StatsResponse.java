package com.studentapp.dto;

/**
 * DTO returned by GET /api/admin/stats - powers the little dashboard summary
 * (total students, how many paid, how many haven't).
 */
public class StatsResponse {

    private long totalStudents;
    private long paidCount;
    private long unpaidCount;

    public StatsResponse(long totalStudents, long paidCount, long unpaidCount) {
        this.totalStudents = totalStudents;
        this.paidCount = paidCount;
        this.unpaidCount = unpaidCount;
    }

    public long getTotalStudents() { return totalStudents; }
    public void setTotalStudents(long totalStudents) { this.totalStudents = totalStudents; }

    public long getPaidCount() { return paidCount; }
    public void setPaidCount(long paidCount) { this.paidCount = paidCount; }

    public long getUnpaidCount() { return unpaidCount; }
    public void setUnpaidCount(long unpaidCount) { this.unpaidCount = unpaidCount; }
}
