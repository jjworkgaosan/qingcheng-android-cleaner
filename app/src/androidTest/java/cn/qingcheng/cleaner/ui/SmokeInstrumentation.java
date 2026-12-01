package cn.qingcheng.cleaner.ui;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Device-only smoke test. It intentionally uses the platform Instrumentation API so the
 * production APK has no test dependencies.
 */
public final class SmokeInstrumentation extends Instrumentation {
    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override
    public void onStart() {
        Bundle outcome = new Bundle();
        Activity activity = null;
        try {
            if (!Environment.isExternalStorageManager()) {
                throw new AssertionError("MANAGE_EXTERNAL_STORAGE is not granted");
            }
            Intent intent = new Intent(getTargetContext(), MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity = startActivitySync(intent);

            Button scan = awaitButton(activity, "开始扫描", 30_000);
            require(scan != null, "home did not show the scan action");
            Activity finalActivity = activity;
            runOnMainSync(scan::performClick);

            Button clean = null;
            long deadline = System.currentTimeMillis() + 180_000;
            while (System.currentTimeMillis() < deadline && clean == null) {
                Thread.sleep(1_000);
                clean = findOnMain(finalActivity, view -> findButton(view, "清理已选 · "));
            }
            require(clean != null, "scan did not finish with selected safe results");
            require(clean.isEnabled(), "clean action should be enabled");

            TextView status = findOnMain(activity, view -> findTextContaining(view, "项 · 已扫描"));
            require(status != null, "scan completion counts were not displayed");
            outcome.putString("smoke_result", "PASS · " + status.getText());
            finish(Activity.RESULT_OK, outcome);
        } catch (Throwable error) {
            outcome.putString("smoke_result", "FAIL · " + error);
            finish(Activity.RESULT_CANCELED, outcome);
        } finally {
            if (activity != null) {
                Activity finalActivity = activity;
                runOnMainSync(finalActivity::finish);
            }
        }
    }

    private Button awaitButton(Activity activity, String label, long timeoutMillis)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        Button button = null;
        while (System.currentTimeMillis() < deadline && button == null) {
            Thread.sleep(500);
            button = findOnMain(activity, view -> findButton(view, label));
        }
        return button;
    }

    private <T> T findOnMain(Activity activity, Finder<T> finder) {
        AtomicReference<T> result = new AtomicReference<>();
        runOnMainSync(() -> result.set(finder.find(activity.getWindow().getDecorView())));
        return result.get();
    }

    private static Button findButton(View root, String label) {
        if (root instanceof Button && ((Button) root).getText().toString().startsWith(label)) {
            return (Button) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int index = 0; index < group.getChildCount(); index++) {
                Button found = findButton(group.getChildAt(index), label);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static TextView findTextContaining(View root, String text) {
        if (root instanceof TextView && ((TextView) root).getText().toString().contains(text)) {
            return (TextView) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int index = 0; index < group.getChildCount(); index++) {
                TextView found = findTextContaining(group.getChildAt(index), text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private interface Finder<T> {
        T find(View root);
    }
}
