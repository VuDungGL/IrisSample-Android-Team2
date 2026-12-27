package com.iritech.irissample;

import android.app.Application;
import com.iritech.irissample.StudentFaceModel.State;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Response-state tests only; no camera, local database or Server account. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=29,manifest=Config.NONE,application=Application.class)
public class StudentPhotoStateRobolectricTest {
    @Test public void missingPendingAndApprovedFollowServerFlags() {
        StudentFaceModel m=new StudentFaceModel();
        m.apply(false,200,"{\"registered\":false,\"needs_update\":false,\"pending\":false}");assertEquals(State.MISSING,m.state.getValue());
        m.apply(false,200,"{\"registered\":false,\"needs_update\":false,\"pending\":true}");assertEquals(State.PENDING,m.state.getValue());
        m.apply(false,200,"{\"registered\":true,\"needs_update\":false,\"pending\":false}");assertEquals(State.REGISTERED,m.state.getValue());
    }
    @Test public void needsUpdateIsNeverMisrepresentedAsValidR50() {
        StudentFaceModel m=new StudentFaceModel();
        m.apply(false,200,"{\"registered\":true,\"needs_update\":true,\"pending\":false}");assertEquals(State.NEEDS_UPDATE,m.state.getValue());
    }
    @Test public void acceptedUploadRemainsPendingAndDoesNotApproveItself() {
        StudentFaceModel m=new StudentFaceModel();m.apply(true,202,"{\"pending\":true}");
        assertEquals(State.PENDING,m.state.getValue());assertNotEquals(State.REGISTERED,m.state.getValue());
    }
    @Test public void missingRequiredFlagOrMalformedSuccessFailsClosed() {
        for(String body:new String[]{"{}","{\"registered\":true,\"pending\":false}","bad-json","{\"pending\":\"true\"}"}){
            StudentFaceModel m=new StudentFaceModel();m.apply(false,200,body);assertEquals(State.ERROR,m.state.getValue());
        }
    }
    @Test public void qualityAndPermissionErrorsStayDistinct() {
        StudentFaceModel m=new StudentFaceModel();m.apply(true,422,"{\"error\":{\"code\":\"FACE_QUALITY_FAILED\",\"details\":{\"reason\":\"BLURRY\"}}}");
        assertTrue(m.error.contains("mờ"));m.apply(true,403,"{}");assertTrue(m.error.contains("quyền"));
    }
    @Test public void conflictDoesNotResubmitAndLostResponseDoesNotClaimApproval() {
        StudentFaceModel m=new StudentFaceModel();m.apply(true,409,"{\"error\":{\"code\":\"FACE_ALREADY_REGISTERED\"}}");assertEquals(State.REGISTERED,m.state.getValue());
        m.apply(true,0,"");assertEquals(State.ERROR,m.state.getValue());assertTrue(m.error.contains("Chưa xác nhận"));
    }
}
