package com.pmdeveloper.shiftgrid;

import java.util.*;

public final class ShiftCore {
    private ShiftCore() {}

    public enum ShiftCode { OFF, MORNING, AFTERNOON, NIGHT, HOLIDAY_WORK }

    public static final class DayEntry {
        public ShiftCode code = ShiftCode.OFF;
        public double otHours = 0.0;
        public DayEntry() {}
        public DayEntry(ShiftCode c, double ot) { this.code = c; this.otHours = ot; }
    }

    public static final class PayrollSummary {
        public final int workDays;
        public final int nightShifts;
        public final int holidayDays;
        public final double totalOtHours;
        public final double otPay;
        public final double nightAllowance;
        public final double holidayPay;
        public final double totalGrossPay;

        public PayrollSummary(int workDays, int nightShifts, int holidayDays, double totalOtHours,
                              double otPay, double nightAllowance, double holidayPay, double totalGrossPay) {
            this.workDays = workDays; this.nightShifts = nightShifts; this.holidayDays = holidayDays;
            this.totalOtHours = totalOtHours; this.otPay = otPay; this.nightAllowance = nightAllowance;
            this.holidayPay = holidayPay; this.totalGrossPay = totalGrossPay;
        }
    }

    public static PayrollSummary computePayroll(
            double baseMonthlySalary, double hoursPerDay, double nightAllowancePerShift,
            List<DayEntry> days) {
        double hourlyRate = baseMonthlySalary / (30.0 * Math.max(1.0, hoursPerDay));
        int workDays = 0, nightShifts = 0, holDays = 0;
        double otHours = 0.0, otPay = 0.0, nightPay = 0.0, holPay = 0.0;

        for (DayEntry d : days) {
            if (d == null || d.code == ShiftCode.OFF) continue;
            if (d.code == ShiftCode.HOLIDAY_WORK) {
                holDays++;
                workDays++;
                holPay += hourlyRate * hoursPerDay * 2.0; // Thai Labor Law 2.0x holiday pay
                if (d.otHours > 0) {
                    otHours += d.otHours;
                    otPay += d.otHours * hourlyRate * 3.0; // 3.0x holiday OT
                }
            } else {
                workDays++;
                if (d.code == ShiftCode.NIGHT) {
                    nightShifts++;
                    nightPay += nightAllowancePerShift;
                }
                if (d.otHours > 0) {
                    otHours += d.otHours;
                    otPay += d.otHours * hourlyRate * 1.5; // 1.5x weekday OT
                }
            }
        }
        double total = baseMonthlySalary + otPay + nightPay + holPay;
        return new PayrollSummary(workDays, nightShifts, holDays, otHours, otPay, nightPay, holPay, total);
    }

    public static String codeShort(ShiftCode c, boolean thai) {
        switch (c) {
            case MORNING: return thai ? "ช" : "M";
            case AFTERNOON: return thai ? "บ" : "A";
            case NIGHT: return thai ? "ด" : "N";
            case HOLIDAY_WORK: return thai ? "ข" : "H";
            default: return thai ? "-" : "-";
        }
    }
}
