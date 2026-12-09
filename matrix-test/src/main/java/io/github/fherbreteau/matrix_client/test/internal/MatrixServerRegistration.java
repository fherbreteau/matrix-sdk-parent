package io.github.fherbreteau.matrix_client.test.internal;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestPlan;

public final class MatrixServerRegistration implements LauncherSessionListener {
    @Override
    public void launcherSessionOpened(LauncherSession session) {
        session.getLauncher().registerTestExecutionListeners(new MatrixTestExecutionListener());
    }

    @Override
    public void launcherSessionClosed(LauncherSession session) {
        MatrixServerRegistry.closeAll();
    }

    private static final class MatrixTestExecutionListener implements TestExecutionListener {
        @Override
        public void testPlanExecutionFinished(TestPlan testPlan) {
            MatrixServerRegistry.closeAll();
        }
    }
}
