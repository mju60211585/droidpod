package me.hyunseob.droidpod;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** bimo fork: Public Funnel is impossible, whatever is stored. */
@RunWith(RobolectricTestRunner.class)
public class TailnetOnlyTest {
    @Before
    public void freshInstall() {
        TestApp.reset();
    }

    @Test
    public void storedFunnelStillMeansTailnet() {
        for (String stored : new String[] {Prefs.MODE_FUNNEL, "funnel", "", "junk", null}) {
            TestApp.prefs().edit().putString(Prefs.KEY_NETWORK_MODE, stored).commit();
            assertEquals(Prefs.MODE_TAILNET, Prefs.networkMode(TestApp.app()));
        }
        TestApp.prefs().edit().remove(Prefs.KEY_NETWORK_MODE).commit();
        assertEquals(Prefs.MODE_TAILNET, Prefs.networkMode(TestApp.app()));
    }

    @Test
    public void setNetworkModeFunnelDoesNotStoreFunnel() {
        BridgeService.setNetworkMode(TestApp.app(), Prefs.MODE_FUNNEL);
        assertEquals(Prefs.MODE_TAILNET, Prefs.networkMode(TestApp.app()));
    }
}
