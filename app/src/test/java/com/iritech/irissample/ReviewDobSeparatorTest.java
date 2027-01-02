package com.iritech.irissample;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class ReviewDobSeparatorTest {
    // 12. Từ chối ngày sinh dùng dấu gạch chéo trước và dấu gạch ngang sau.
    @Test public void rejectsSlashThenHyphen() {
        assertFalse(StudentDobPassword.isValidDob("29/02-2000"));
    }

    // 12. Từ chối cách trộn dấu ngược lại kể cả khi ngày và tháng chỉ có một chữ số.
    @Test public void rejectsHyphenThenSlash() {
        assertFalse(StudentDobPassword.isValidDob("7-3/2000"));
    }

    // 12. Hai kiểu dấu nhất quán vẫn cho cùng kết quả sau khi bỏ khoảng trắng ở hai đầu.
    @Test public void consistentSeparatorsGiveSameResult() {
        String result = StudentDobPassword.passwordFromDob(" 7/3/2000 ");
        assertNotNull(result);
        assertTrue(result.equals(StudentDobPassword.passwordFromDob(" 07-03-2000 ")));
    }
}
