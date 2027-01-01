package com.iritech.irissample;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AttendanceTimeUtilsTest {
    @Test public void classMustEndOnTheDayItStarts() {
        for (String slot : new String[]{"18:00 đến 06:00", "22:00 đến 01:00", "23:50 đến 00:30", "14:00 đến 10:00", "08:00 đến 08:00", "22:00 đến 23:45", "20:00 đến 23:59"})
            assertFalse(slot, AttendanceTimeUtils.isValidTimeSlot("Thứ 2 - " + slot));
        for (String slot : new String[]{"18:00 đến 21:00", "20:00 đến 23:44", "05:30 đến 07:00"})
            assertTrue(slot, AttendanceTimeUtils.isValidTimeSlot("Thứ 2 - " + slot));
    }

    @Test public void lateWindowOfTheLatestClassStaysInTheSameDay() {
        AttendanceTimeUtils.TimeWindow window =
                AttendanceTimeUtils.parseTimeSlot("Thứ 2 - 22:00 đến 23:44");
        assertEquals(AttendanceTimeUtils.STATUS_ON_TIME_WINDOW,
                AttendanceTimeUtils.evaluateCheckinWindow("22:15:00", window));
        assertEquals(AttendanceTimeUtils.STATUS_WAIT_END,
                AttendanceTimeUtils.evaluateCheckinWindow("23:30:00", window));
        assertEquals(AttendanceTimeUtils.STATUS_LATE_WINDOW,
                AttendanceTimeUtils.evaluateCheckinWindow("23:59:00", window));
        assertTrue(AttendanceTimeUtils.isLateRecordedCheckin("23:59:00", window));
        assertEquals(AttendanceTimeUtils.STATUS_CLOSED,
                AttendanceTimeUtils.evaluateCheckinWindow("00:05:00", window));
        assertEquals(AttendanceTimeUtils.STATUS_CLOSED,
                AttendanceTimeUtils.evaluateCheckinWindow("21:59:00", window));
    }

    @Test public void parseDayOfWeekIdentifiesCorrectDays() {
        assertEquals(java.util.Calendar.MONDAY, AttendanceTimeUtils.parseDayOfWeek("Thứ 2 - 07:00 đến 09:00"));
        assertEquals(java.util.Calendar.FRIDAY, AttendanceTimeUtils.parseDayOfWeek("Thứ 6 - 13:00 đến 15:00"));
        assertEquals(java.util.Calendar.SUNDAY, AttendanceTimeUtils.parseDayOfWeek("Chủ nhật - 08:00 đến 10:00"));
        assertEquals(-1, AttendanceTimeUtils.parseDayOfWeek("Không hợp lệ"));
    }
}
