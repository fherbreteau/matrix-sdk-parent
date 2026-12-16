package io.github.fherbreteau.matrix_client.test.internal;

import org.jspecify.annotations.NonNull;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestPlan;

/** Registers lifecycle callbacks that release shared Matrix test servers. */
public final class MatrixServerRegistration implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(@NonNull LauncherSession session) {
        session.getLauncher().registerTestExecutionListeners(new MatrixTestExecutionListener());
    }

    @Override
    public void launcherSessionClosed(@NonNull LauncherSession session) {
        MatrixServerRegistry.closeAll();
    }

    private static final class MatrixTestExecutionListener implements TestExecutionListener {
        @Override
        public void testPlanExecutionFinished(@NonNull TestPlan testPlan) {
            MatrixServerRegistry.closeAll();
        }
    }
}
