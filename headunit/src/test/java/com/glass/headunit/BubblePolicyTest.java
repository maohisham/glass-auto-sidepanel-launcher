package com.glass.headunit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BubblePolicyTest {

    @Test
    public void hiddenWhilePanelInFront() { assertFalse(BubblePolicy.showMediaAndApps(true)); }

    @Test
    public void shownOverOtherApps() { assertTrue(BubblePolicy.showMediaAndApps(false)); }
}
