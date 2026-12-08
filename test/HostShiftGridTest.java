import com.pmdeveloper.shiftgrid.OoxmlWriter;
import com.pmdeveloper.shiftgrid.ShiftCore;
import java.io.File;
import java.util.*;

public class HostShiftGridTest {
    public static void main(String[] args) throws Exception {
        // 1. Verify OT 1.5x, Night allowance, and Holiday 2x + 3x OT calculation
        List<ShiftCore.DayEntry> days = new ArrayList<>();
        days.add(new ShiftCore.DayEntry(ShiftCore.ShiftCode.MORNING, 2.0));       // 1.5x * 2h
        days.add(new ShiftCore.DayEntry(ShiftCore.ShiftCode.NIGHT, 0.0));         // +120 night allowance
        days.add(new ShiftCore.DayEntry(ShiftCore.ShiftCode.HOLIDAY_WORK, 2.0));  // 2x day + 3x * 2h
        days.add(new ShiftCore.DayEntry(ShiftCore.ShiftCode.OFF, 0.0));
        // Base 24,000 / (30*8) = 100 THB/hr
        ShiftCore.PayrollSummary sum = ShiftCore.computePayroll(24000.0, 8.0, 120.0, days);
        assert sum.workDays == 3 && sum.nightShifts == 1 && sum.holidayDays == 1 : "Shift count mismatch";
        // OT pay = 2*100*1.5 (300) + 2*100*3.0 (600) = 900; Hol pay = 1600; Night = 120; Total = 26620
        assert Math.abs(sum.otPay - 900.0) < 0.01 : "OT pay mismatch: " + sum.otPay;
        assert Math.abs(sum.totalGrossPay - 26620.0) < 0.01 : "Gross pay mismatch: " + sum.totalGrossPay;

        // 2. Verify ShiftGrid .xlsx workbook generation
        File out = File.createTempFile("shiftgrid_", ".xlsx");
        OoxmlWriter.writeWorkbook(out, "ShiftRoster", Arrays.asList(
            Arrays.asList("Day", "Shift", "OT"),
            Arrays.asList("1", "MORNING", "2.0")
        ));
        assert out.exists() && out.length() > 750 : "XLSX failed";
        out.delete();

        System.out.println("HostShiftGridTest: ALL 2 TESTS PASSED");
    }
}
