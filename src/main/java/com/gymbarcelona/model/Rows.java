package com.gymbarcelona.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DTO/record sederhana untuk menampilkan data database pada antarmuka JavaFX. */
public final class Rows {
    private Rows() { }

    public record DashboardStats(long totalMembers, long activeMembers, long newMembersThisMonth,
                                 long expiredMembers, long paymentsToday, BigDecimal incomeToday,
                                 long visitsToday) { }

    public record PaymentStats(long count, BigDecimal monthlyAmount, long monthlyCount,
                               BigDecimal dailyAmount, long dailyCount) {
        public BigDecimal totalAmount() { return monthlyAmount.add(dailyAmount); }
    }

    public record DayTotal(LocalDate date, BigDecimal amount) { }

    public record Tariff(int id, String code, String type, String category,
                         BigDecimal amount, boolean active, String createdBy) { }

    public record Member(int id, String code, String name, String category,
                         LocalDate joined, LocalDate expires, String status, String tariffCode,
                         BigDecimal tariffAmount, String registrar, String registrarCode) { }

    public record Payment(int id, String code, String payer, String type,
                          String memberCode, String tariffCode, BigDecimal amount,
                          LocalDate paidAt, String cashier) { }

    public record Visit(int id, String code, String visitor, String type,
                        LocalDate visitedAt, String recordedBy) { }

    public record Account(int id, String code, String username, String role, boolean active) { }
}
