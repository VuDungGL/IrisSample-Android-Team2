package com.iritech.irissample;

import com.iritech.irissample.auth.AdminFaceChallenge;
import com.iritech.irissample.auth.LoginResponse;
import org.junit.Test;
import static org.junit.Assert.*;

public class AdminFaceChallengeTest {
    private LoginResponse initial() {
        LoginResponse r = new LoginResponse(); r.requiresFaceVerification = true;
        r.faceVerifyToken = "qa-temporary"; r.expiresIn = 120; r.tokenType = "Bearer";
        r.admin = new LoginResponse.AdminInfo(); r.admin.adminId = "QA-A1"; r.admin.email = "qa@example.invalid";
        r.admin.fullName = "QA Lecturer"; r.admin.role = "ADMIN";
        return r;
    }
    private LoginResponse verified() {
        LoginResponse r = initial(); r.requiresFaceVerification = false;
        r.faceVerifyToken = null; r.verified = true; r.matched = true; r.status = "MATCHED";
        r.adminId = r.admin.adminId; r.model = "r50"; r.accessToken = "qa-access"; r.refreshToken = "qa-refresh";
        return r;
    }
    @Test public void challengeNeedsTemporaryTokenIdentityAndExpiryAndHasNoOfficialTokens() {
        LoginResponse r = initial(); new AdminFaceChallenge(r, 1000);
        r.accessToken = "qa-access"; assertThrows(IllegalArgumentException.class, () -> new AdminFaceChallenge(r, 1000));
        r.accessToken = null; r.faceVerifyToken = null;
        assertThrows(IllegalArgumentException.class, () -> new AdminFaceChallenge(r, 1000));
    }
    @Test public void onlyFullyVerifiedSameAccountWithOfficialTokensCompletes() {
        assertTrue(new AdminFaceChallenge(initial(), 1000).accepts(verified(), 2000));
    }
    @Test public void expiredChallengeCannotCompleteEvenWithPositiveFaceFlags() {
        assertFalse(new AdminFaceChallenge(initial(), 1000).accepts(verified(), 121000));
    }
    @Test public void wrongOrMissingFaceResultAndModelCannotComplete() {
        for (int missing = 0; missing < 6; missing++) {
            LoginResponse r = verified();
            if (missing == 0) r.verified = null; if (missing == 1) r.matched = false;
            if (missing == 2) r.status = "NO_MATCH"; if (missing == 3) r.model = "mbf";
            if (missing == 4) r.adminId = "QA-A2"; if (missing == 5) r.requiresFaceVerification = true;
            assertFalse(new AdminFaceChallenge(initial(), 0).accepts(r, 100));
        }
    }
    @Test public void temporaryTokenIsNeverAcceptedAsAccessOrRefreshToken() {
        LoginResponse r = verified(); r.accessToken = "qa-temporary";
        assertFalse(new AdminFaceChallenge(initial(), 0).accepts(r, 100));
        r = verified(); r.refreshToken = "qa-temporary";
        assertFalse(new AdminFaceChallenge(initial(), 0).accepts(r, 100));
        r = verified(); r.refreshToken = null;
        assertFalse(new AdminFaceChallenge(initial(), 0).accepts(r, 100));
    }
    @Test public void switchedIdentityRoleOrStudentCannotBorrowChallenge() {
        for (int change = 0; change < 4; change++) {
            LoginResponse r = verified();
            if (change == 0) r.admin.adminId = "QA-A2"; if (change == 1) r.admin.email = "other@example.invalid";
            if (change == 2) r.admin.role = "SUPER_ADMIN";
            if (change == 3) r.student = new com.iritech.irissample.auth.StudentIdentity();
            assertFalse(new AdminFaceChallenge(initial(), 0).accepts(r, 100));
        }
    }
    @Test public void superAdminStillMustVerifyWhenServerExplicitlyRequiresIt() {
        LoginResponse first = initial(); first.admin.role = "SUPER_ADMIN";
        LoginResponse result = verified(); result.admin.role = "SUPER_ADMIN";
        assertTrue(new AdminFaceChallenge(first, 0).accepts(result, 100));
        result.matched = false; assertFalse(new AdminFaceChallenge(first, 0).accepts(result, 100));
    }
}
