package com.recipefinder.usecases.account;

import com.recipefinder.entities.UserId;
import com.recipefinder.interfaces.SessionManager;
import com.recipefinder.usecases.account.logout.LogoutInputData;
import com.recipefinder.usecases.account.logout.LogoutInteractor;
import com.recipefinder.usecases.account.logout.LogoutOutputBoundary;
import com.recipefinder.usecases.account.logout.LogoutOutputData;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogoutInteractorTest {

    private static final UserId USER_ID = new UserId("user-1");

    @Test
    void endsSessionAndReportsSuccess() {
        RecordingSessionManager sessionManager = new RecordingSessionManager(USER_ID);
        RecordingPresenter presenter = new RecordingPresenter();

        new LogoutInteractor(sessionManager, presenter).execute(new LogoutInputData());

        assertTrue(presenter.output.success());
        assertEquals("Logout successful.", presenter.output.message());
        assertTrue(sessionManager.getCurrentUserId().isEmpty());
        assertEquals(1, sessionManager.endSessionCalls);
    }

    @Test
    void reportsSessionFailureAndKeepsSessionState() {
        RecordingSessionManager sessionManager = new RecordingSessionManager(USER_ID);
        sessionManager.failEndSession = true;
        RecordingPresenter presenter = new RecordingPresenter();

        new LogoutInteractor(sessionManager, presenter).execute(new LogoutInputData());

        assertFalse(presenter.output.success());
        assertEquals("Could not end the session. Please try again.", presenter.output.message());
        assertEquals(Optional.of(USER_ID), sessionManager.getCurrentUserId());
        assertEquals(1, sessionManager.endSessionCalls);
    }

    private static final class RecordingPresenter implements LogoutOutputBoundary {
        private LogoutOutputData output;

        @Override
        public void present(LogoutOutputData outputData) {
            output = outputData;
        }
    }

    private static final class RecordingSessionManager implements SessionManager {
        private UserId currentUserId;
        private boolean failEndSession;
        private int endSessionCalls;

        private RecordingSessionManager(UserId currentUserId) {
            this.currentUserId = currentUserId;
        }

        @Override
        public void startSession(UserId userId) {
            currentUserId = userId;
        }

        @Override
        public Optional<UserId> getCurrentUserId() {
            return Optional.ofNullable(currentUserId);
        }

        @Override
        public void endSession() {
            endSessionCalls++;
            if (failEndSession) {
                throw new IllegalStateException("Simulated session failure.");
            }
            currentUserId = null;
        }
    }
}
