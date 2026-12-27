package com.iritech.irissample;

import android.app.Application;
import com.iritech.irissample.auth.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import static org.junit.Assert.*;

/** Protocol/credential publication tests. Synthetic photo, no camera or biometric verification. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=29, manifest=Config.NONE, application=Application.class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
public class AuthChallengeRepositoryRobolectricTest {
    private static final String ADMIN = "{\"admin_id\":\"QA-A1\",\"email\":\"qa@example.invalid\",\"full_name\":\"QA Lecturer\",\"role\":\"ADMIN\"}";
    private static final String CHALLENGE = "{\"requires_face_verification\":true,\"face_verify_token\":\"qa-temporary\",\"token_type\":\"Bearer\",\"expires_in\":120,\"admin\":" + ADMIN + "}";
    private static final String VERIFIED = "{\"verified\":true,\"matched\":true,\"status\":\"MATCHED\",\"model\":\"r50\",\"admin_id\":\"QA-A1\",\"access_token\":\"qa-official\",\"refresh_token\":\"qa-refresh\",\"token_type\":\"Bearer\",\"expires_in\":3600,\"admin\":" + ADMIN + "}";
    private AuthRepository repository(Interceptor interceptor) {
        AuthApi api = new Retrofit.Builder().baseUrl("http://127.0.0.1:1/")
                .client(new OkHttpClient.Builder().addInterceptor(interceptor).build())
                .callbackExecutor(Runnable::run).addConverterFactory(GsonConverterFactory.create()).build().create(AuthApi.class);
        return new AuthRepository(null, api);
    }
    private Response reply(Interceptor.Chain chain, String body) {
        return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("QA")
                .body(ResponseBody.create(MediaType.parse("application/json"), body)).build();
    }
    private static class Result implements AuthRepository.LoginCallback {
        final CountDownLatch done = new CountDownLatch(1);
        boolean challenged, success; String error;
        public void onFaceRequired(LoginResponse r) { challenged = true; done.countDown(); }
        public void onSuccess(LoginResponse r) { success = true; done.countDown(); }
        public void onError(String error) { this.error = error; done.countDown(); }
        void await() throws Exception { assertTrue(done.await(5, TimeUnit.SECONDS)); }
    }
    @Test public void firstStepNeverPublishesAnyTokenOrCallsMe() throws Exception {
        AtomicInteger requests = new AtomicInteger();
        AuthRepository repo = repository(chain -> { requests.incrementAndGet(); return reply(chain, CHALLENGE); });
        Result result = new Result(); repo.login("qa@example.invalid", "qa-password", result); result.await();
        assertTrue(result.challenged); assertFalse(result.success); assertNull(repo.getAccessToken()); assertNull(repo.getRefreshToken());
        assertNotNull(repo.getCaptureIdentity());
        repo.getCurrentUser(new AuthRepository.MeCallback() {
            public void onSuccess(MeResponse r) { fail("Pending challenge must not access normal API"); }
            public void onError(String message) { assertNotNull(message); }
        });
        assertEquals(1, requests.get()); repo.discard(); assertNull(repo.getCaptureIdentity());
    }
    @Test public void validSecondStepUsesOnlyTemporaryHeaderThenPublishesOfficialTokens() throws Exception {
        final String[] header = new String[1];
        AuthRepository repo = repository(chain -> {
            if (chain.request().url().encodedPath().endsWith("/login")) return reply(chain, CHALLENGE);
            header[0] = chain.request().header("Authorization");
            assertTrue(chain.request().body().contentType().toString().startsWith("multipart/form-data"));
            return reply(chain, VERIFIED);
        });
        Result first = new Result(); repo.login("qa@example.invalid", "qa-password", first); first.await();
        Result second = new Result(); repo.verifyFace(repo.getCaptureIdentity(), R50ContractFixtures.jpeg(), second); second.await();
        assertTrue(second.error, second.success); assertEquals("Bearer qa-temporary", header[0]);
        assertEquals("qa-official", repo.getAccessToken()); assertEquals("qa-refresh", repo.getRefreshToken());
        assertNull(repo.getCaptureIdentity()); repo.discard();
    }
    @Test public void malformedChallengeFailsWithoutPublishingTokens() throws Exception {
        AuthRepository repo = repository(chain -> reply(chain, CHALLENGE.replace("qa-temporary", "")));
        Result result = new Result(); repo.login("qa@example.invalid", "qa-password", result); result.await();
        assertNotNull(result.error); assertFalse(result.success); assertNull(repo.getAccessToken()); assertNull(repo.getCaptureIdentity());
    }
    @Test public void failedSecondStepNeverKeepsOfficialOrTemporarySession() throws Exception {
        AuthRepository repo = repository(chain -> reply(chain, chain.request().url().encodedPath().endsWith("/login")
                ? CHALLENGE : VERIFIED.replace("\"matched\":true", "\"matched\":false")));
        Result first = new Result(); repo.login("qa@example.invalid", "qa-password", first); first.await();
        Result second = new Result(); repo.verifyFace(repo.getCaptureIdentity(), R50ContractFixtures.jpeg(), second); second.await();
        assertNotNull(second.error); assertFalse(second.success); assertNull(repo.getAccessToken()); assertNull(repo.getRefreshToken());
    }
    @Test public void discardedPendingRequestCannotResurrectTokens() throws Exception {
        CountDownLatch entered = new CountDownLatch(1), release = new CountDownLatch(1);
        AuthRepository repo = repository(chain -> {
            entered.countDown();
            try { assertTrue(release.await(5, TimeUnit.SECONDS)); }
            catch (InterruptedException e) { throw new java.io.IOException(e); }
            return reply(chain, CHALLENGE);
        });
        Result result = new Result(); repo.login("qa@example.invalid", "qa-password", result);
        assertTrue(entered.await(5, TimeUnit.SECONDS)); repo.discard(); release.countDown();
        assertNull(repo.getAccessToken()); assertNull(repo.getCaptureIdentity());
    }
}
