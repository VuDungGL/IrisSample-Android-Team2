package com.iritech.irissample;

import java.io.BufferedReader;
import java.io.StringReader;
import org.junit.Test;
import static org.junit.Assert.*;

public class Mod4ValidationTest {
    @Test public void optionalEmailChecksDomainAtAndWhitespace() {
        for (String email : new String[]{"emailkhonghople", "a@", "a@domain", "a b@example.com", "a@.com"})
            assertNotNull(StudentValidation.emailError(email));
        for (String email : new String[]{"", "  ", " a@example.com ", "first.last+tag@example.com"})
            assertNull(StudentValidation.emailError(email));
    }
    @Test public void optionalPhoneKeepsExistingDigitLengthsButRejectsLettersAndPunctuation() {
        for (String phone : new String[]{"abc123xyz", "123-456", "12 34", "１２３"})
            assertNotNull(StudentValidation.phoneError(phone));
        for (String phone : new String[]{"", "  ", " 0912345678 ", "123", "0123"})
            assertNull(StudentValidation.phoneError(phone));
    }
    @Test public void csvReportsContactErrorsByPhysicalLineAndKeepsValidRows() throws Exception {
        StudentCsvParser.Result result = parse("student_id,full_name,phone,email\r\n"
                + "S1,One,abc123xyz,a@example.com\r\nS2,Two,123,emailkhonghople\r\n"
                + "S3,Three,0912345678,three@example.com\r\n");
        assertEquals(2, result.skipped);
        assertEquals(1, result.students.size());
        assertTrue(result.errors.get(0).startsWith("Dòng 2:"));
        assertTrue(result.errors.get(1).startsWith("Dòng 3:"));
    }
    @Test public void quotedCommaWithSpacesBomEscapesAndReorderedHeaders() throws Exception {
        StudentCsvParser.Result result = parse("\uFEFFemail,phone,full_name,student_id\r\n"
                + "an@gmail.com,0912345678,  \"Nguyễn, Văn \"\"An\"\"\"  ,SV300\r\n");
        assertEquals(0, result.skipped);
        assertEquals("Nguyễn, Văn \"An\"", result.students.get(0).fullName);
        assertEquals("0912345678", result.students.get(0).phone);
        assertEquals("an@gmail.com", result.students.get(0).email);
        assertEquals("SV300", result.students.get(0).studentId);
    }
    @Test public void multilineQuotedFieldIsExplicitlyRejectedAndNextRecordSurvives() throws Exception {
        StudentCsvParser.Result result = parse("student_id,full_name\nS1,\"Line\nbreak\"\nS2,Valid\n");
        assertEquals(2, result.skipped);
        assertEquals("S2", result.students.get(0).studentId);
    }
    private StudentCsvParser.Result parse(String csv) throws Exception {
        return StudentCsvParser.parse(new BufferedReader(new StringReader(csv)));
    }
}
