package id.mfarhan.project_uas.accessibility;

import android.os.Build;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;

public class AccessibilityHelper {

    private AccessibilityHelper() {}

    public static void announce(View anchorView, String message) {
        if (anchorView == null || message == null) return;
        anchorView.announceForAccessibility(message);
    }

    public static void setContentDescription(View view, String description) {
        if (view == null) return;
        view.setContentDescription(description);
    }

    public static void requestAccessibilityFocus(View view) {
        if (view == null) return;
        view.sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_FOCUSED);
        view.requestFocus();
    }

    public static void setImportantForAccessibility(View view, boolean important) {
        if (view == null) return;
        view.setImportantForAccessibility(
                important ? View.IMPORTANT_FOR_ACCESSIBILITY_YES
                          : View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public static void makeDecorativeForAccessibility(View view) {
        setContentDescription(view, null);
        setImportantForAccessibility(view, false);
    }
}
