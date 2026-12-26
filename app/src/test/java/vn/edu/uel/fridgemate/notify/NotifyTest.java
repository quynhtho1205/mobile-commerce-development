package vn.edu.uel.fridgemate.notify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationManager;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import vn.edu.uel.fridgemate.data.Kitchen;
import vn.edu.uel.fridgemate.data.TestKitchen;
import vn.edu.uel.fridgemate.logic.Dates;
import vn.edu.uel.fridgemate.logic.Shelf;

@RunWith(RobolectricTestRunner.class)
public class NotifyTest {
    private Application app;
    private Kitchen kitchen;

    @Before
    public void setUp() {
        app = ApplicationProvider.getApplicationContext();
        kitchen = TestKitchen.fresh();
    }

    private Notification[] shown() {
        return app.getSystemService(NotificationManager.class).getActiveNotifications().length == 0
                ? new Notification[0]
                : new Notification[]{app.getSystemService(NotificationManager.class).getActiveNotifications()[0].getNotification()};
    }

    @Test
    public void asksAfterTheMealOrNinetyMinutesLater() {
        LocalDateTime noon = LocalDateTime.of(2026, 12, 26, 11, 0);
        assertEquals(LocalDateTime.of(2026, 12, 26, 13, 30), Reminders.askTime("T", noon));
        assertEquals(LocalDateTime.of(2026, 12, 26, 20, 0), Reminders.askTime("C", noon));
        assertEquals(noon.plusMinutes(90), Reminders.askTime("S", noon));
        assertEquals(LocalDateTime.of(2026, 12, 27, 17, 0),
                Reminders.next(LocalDateTime.of(2026, 12, 26, 17, 0), LocalTime.of(17, 0)));
    }

    @Test
    public void manyFoodsBecomeOneNotification() {
        kitchen.loadSample();
        List<Shelf.Group> soon = UseSoonWorker.onlySoon(kitchen.groups());
        assertTrue(soon.size() > 1);
        assertFalse("Chưa cho phép thì không gửi", Notifier.showSoon(app, soon, Dates.today()));
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        assertTrue(Notifier.showSoon(app, soon, Dates.today()));
        assertEquals(1, shown().length);
        assertTrue(shown()[0].extras.getCharSequence(Notification.EXTRA_TEXT).toString()
                .contains((soon.size() - 1) + " món khác"));
    }

    @Test
    public void cookQuestionHasThreeAnswers() {
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        assertTrue(Notifier.showCook(app, "Cháo gà"));
        assertEquals(3, shown()[0].actions.length);
        Notifier.cancelCook(app);
        assertEquals(0, shown().length);
    }

    @Test
    public void switchingOffIsRemembered() {
        Reminders.setEnabled(app, false);
        assertFalse(Reminders.isEnabled(app));
        Reminders.markSent(app, 5);
        assertTrue(Reminders.alreadySent(app, 5));
        assertFalse(Reminders.alreadySent(app, 6));
    }
}
