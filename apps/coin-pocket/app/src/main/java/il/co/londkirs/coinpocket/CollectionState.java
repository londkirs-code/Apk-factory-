package il.co.londkirs.coinpocket;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.Locale;

/** One presentation of the current attempt, independent of its entry point. */
final class CollectionState {
    enum Mode { READY, BEFORE_OPEN, RUNNING, LOGIN, VERIFY, OFFLINE, UNCONFIRMED, PENDING_WALLET, DONE, LOAD_ERROR }
    final Mode mode;
    final String title, detail;
    final long retryAt;

    private CollectionState(Mode mode, String title, String detail, long retryAt) {
        this.mode = mode;
        this.title = title;
        this.detail = detail;
        this.retryAt = retryAt;
    }

    static CollectionState read(Context context) {
        SharedPreferences p = Collector.prefs(context);
        long now = System.currentTimeMillis();
        Collector task = Collector.current;
        if (task != null) {
            long seconds = Math.max(0, SystemClock.elapsedRealtime() - task.startedElapsed) / 1000;
            String elapsed = String.format(Locale.US, "זמן בדיקה %02d:%02d", seconds / 60, seconds % 60);
            return new CollectionState(Mode.RUNNING, task.phase(), elapsed, 0);
        }
        String network = OfflineRetry.reason(context);
        if (network != null) {
            long retry = p.getLong("offlineNext", 0);
            return new CollectionState(Mode.OFFLINE, "ממתין לרשת", network, retry > now ? retry : 0);
        }
        String account = p.getString("account", "unknown");
        if ("verify".equals(account)) return state(Mode.VERIFY, "נדרש אימות");
        if ("out".equals(account)) return state(Mode.LOGIN, "נדרשת התחברות");
        if (!DailyTime.open(now)) {
            long minutes = (DailyTime.nextBoundary(now) - now + 59999) / 60000;
            return new CollectionState(Mode.BEFORE_OPEN, "האיסוף נפתח ב־10:00",
                    minutes==1?"נותרה דקה":minutes<60?"נותרו "+minutes+" דקות":
                            String.format(Locale.US, "נותרו %d:%02d שעות", minutes / 60, minutes % 60), 0);
        }
        if (DailyTime.confirmedToday(p.getLong("confirmedAt", 0), now)) {
            if (p.getBoolean("walletPending", false))
                return new CollectionState(Mode.PENDING_WALLET, "✓ נאסף היום", "ממתין לעדכון יתרה", 0);
            return state(Mode.DONE, "✓ נאסף היום");
        }
        if (DailyTime.confirmedToday(p.getLong("unconfirmedAt", 0), now))
            return state(Mode.UNCONFIRMED, "טרם התקבל אישור איסוף");
        if (DailyTime.confirmedToday(p.getLong("loadFailureAt", 0), now))
            return state(Mode.LOAD_ERROR, "טעינת האתר נכשלה");
        return state(Mode.READY, "איסוף עכשיו");
    }

    private static CollectionState state(Mode mode, String title) {
        return new CollectionState(mode, title, "", 0);
    }

    boolean needsAccount() { return mode == Mode.LOGIN || mode == Mode.VERIFY; }

    boolean inspectOnly() {
        return mode == Mode.BEFORE_OPEN || mode == Mode.UNCONFIRMED
                || mode == Mode.PENDING_WALLET || mode == Mode.DONE;
    }

    String action() {
        if (needsAccount()) return mode == Mode.VERIFY ? "השלמת אימות" : "פתיחת החשבון";
        switch (mode) {
            case RUNNING: return "פרטי הניסיון הפעיל";
            case BEFORE_OPEN: return "בדיקת החשבון והנתונים";
            case UNCONFIRMED: return "בדיקת מצב האיסוף";
            case PENDING_WALLET: return "בדיקת יתרה באתר";
            case DONE: return "רענון ידני";
            case OFFLINE: case LOAD_ERROR: return "בדיקה חוזרת";
            default: return "התחלת איסוף";
        }
    }
}
