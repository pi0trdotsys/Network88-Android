package com.example.network88.update;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.LeadingMarginSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Update windows for screens built from classic views. Create it in onCreate and call {@link #detach} in onDestroy:
 * it offers a new version by itself and, after an update, shows once what has changed. {@link #open} is for a button;
 * the window it opens also has the switch of the notifications.
 */
public final class UpdateDialogs implements AppUpdater.Listener {
    private final Activity activity;
    private UpdateTexts texts;
    private AlertDialog dialog;
    private boolean news;
    private TextView changes;
    private TextView status;
    private CheckBox notices;
    private TextView blocked;

    public UpdateDialogs(Activity activity, UpdateTexts texts) {
        this.activity = activity;
        this.texts = texts;
        UpdateNotice.language(activity, texts);
        AppUpdater.start(activity.getApplication());
        AppUpdater.listen(this);
    }

    /** Words for the next window and the notification, for an app whose own language switch is on another screen. */
    public void setTexts(UpdateTexts texts) {
        this.texts = texts;
        UpdateNotice.language(activity, texts);
    }

    public void detach() {
        AppUpdater.unlisten(this);
        if (dialog != null) dialog.dismiss();
    }

    /** The "check for updates" button. */
    public void open() {
        show(false);
        AppUpdater.check(activity);
    }

    @Override
    public void onUpdateState(AppUpdater.State s) {
        if (activity.isFinishing()) return;
        if (AppUpdater.openAsked() && (dialog == null || !news)) {
            if (dialog == null) show(false);
            AppUpdater.openDone();
            return; // openDone has just called back here
        }
        if (dialog == null && !s.working()) {
            if (!AppUpdater.whatsNew(activity).isEmpty()) show(true);
            else if (AppUpdater.offerDue(activity)) show(false);
            else if (UpdateNotice.offerDue(activity)) askNotices();
        }
        if (dialog != null && !news) render(s);
    }

    /** Says what the notifications are for, before Android asks about them. */
    private void askNotices() {
        news = true; // nothing here follows the state of the update
        dialog = new AlertDialog.Builder(activity).setTitle(texts.offerTitle()).setMessage(texts.offerText())
            .setPositiveButton(texts.offerYes(), (d, w) -> UpdateNotice.offerAnswered(activity, true))
            .setNegativeButton(texts.offerNo(), null).create();
        dialog.setOnDismissListener(d -> {
            dialog = null;
            UpdateNotice.offerAnswered(activity, false);
        });
        dialog.show();
    }

    private void show(boolean whatsNew) {
        if (dialog != null) return;
        news = whatsNew;
        int gap = Math.round(20 * activity.getResources().getDisplayMetrics().density);
        changes = new TextView(activity);
        changes.setTextAppearance(activity, android.R.style.TextAppearance_DeviceDefault_Small);
        changes.setTextIsSelectable(true);
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(changes);
        status = new TextView(activity);
        status.setPadding(0, gap / 2, 0, 0);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(gap, gap / 2, gap, 0);
        box.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        box.addView(status);
        notices = new CheckBox(activity);
        notices.setText(texts.noticeSwitch());
        notices.setOnClickListener(v -> UpdateNotice.turn(activity, notices.isChecked()));
        blocked = new TextView(activity);
        blocked.setText(texts.noticeBlocked());
        if (!whatsNew) {
            box.addView(notices);
            box.addView(blocked);
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity).setView(box).setTitle(texts.title());
        if (whatsNew) builder.setPositiveButton(texts.close(), null);
        else builder.setPositiveButton(texts.update(), null).setNegativeButton(texts.later(), null);
        dialog = builder.create();
        dialog.setOnDismissListener(d -> {
            dialog = null;
            if (!news) {
                if (!AppUpdater.state().working()) AppUpdater.later(activity);
                return;
            }
            AppUpdater.whatsNewSeen(activity);
            onUpdateState(AppUpdater.state()); // what was waiting: the update asked for, or the notifications
        });
        dialog.show();
        if (whatsNew) {
            List<UpdateFeed.Release> all = AppUpdater.whatsNew(activity);
            dialog.setTitle(texts.whatsNew(all.get(0).version));
            changes.setText(describe(all));
            status.setVisibility(View.GONE);
        } else {
            // Set here, not in the builder: a click there would always close the window.
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                if (AppUpdater.state().release == null) AppUpdater.check(activity);
                else AppUpdater.update(activity);
            });
            render(AppUpdater.state());
        }
    }

    private void render(AppUpdater.State s) {
        boolean found = s.release != null;
        dialog.setTitle(found ? texts.newVersion(s.release.version) : texts.installed(AppUpdater.installedVersion(activity)));
        changes.setText(describe(found ? s.changes : AppUpdater.history(activity)));
        String line = texts.status(s);
        if (line.isEmpty() && found && !AppUpdater.allowed(activity)) line = texts.firstTime();
        status.setText(line);
        status.setVisibility(line.isEmpty() ? View.GONE : View.VISIBLE);
        UpdateNotice.Status told = UpdateNotice.status(activity);
        notices.setChecked(told == UpdateNotice.Status.ON);
        blocked.setVisibility(told == UpdateNotice.Status.BLOCKED ? View.VISIBLE : View.GONE);
        Button action = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        action.setText(s.phase == AppUpdater.Phase.FAILED ? texts.again() : found ? texts.update() : texts.check());
        action.setEnabled(s.phase != AppUpdater.Phase.DOWNLOADING && s.phase != AppUpdater.Phase.CHECKING);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setText(found && !s.working() ? texts.later() : texts.hide());
    }

    /** All changes of all given versions, newest first; nothing is cut off. */
    private CharSequence describe(List<UpdateFeed.Release> releases) {
        SpannableStringBuilder out = new SpannableStringBuilder();
        int indent = Math.round(14 * activity.getResources().getDisplayMetrics().density);
        for (UpdateFeed.Release r : releases) {
            if (out.length() > 0) out.append("\n");
            line(out, texts.version(r.version, r.date), new StyleSpan(Typeface.BOLD));
            if (texts.changes(r).isEmpty()) line(out, texts.noChanges(), null);
            for (UpdateFeed.Line l : texts.changes(r)) {
                if (l.kind == UpdateFeed.Kind.ITEM) line(out, "•  " + l.text, new LeadingMarginSpan.Standard(0, indent));
                else line(out, l.text, l.kind == UpdateFeed.Kind.HEADING ? new StyleSpan(Typeface.BOLD) : null);
            }
        }
        return out;
    }

    private static void line(SpannableStringBuilder out, String text, Object span) {
        int from = out.length();
        out.append(text).append("\n");
        if (span != null) out.setSpan(span, from, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
}
