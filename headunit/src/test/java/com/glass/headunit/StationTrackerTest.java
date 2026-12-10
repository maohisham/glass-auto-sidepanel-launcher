package com.glass.headunit;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class StationTrackerTest {

    private static final int PLAYING = 3, PAUSED = 2, BUFFERING = 6;

    @Test
    public void theFirstTitleIsTheStation() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void aSongTitleFromRdsDoesNotReplaceTheStation() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        t.onMetadata("Some Song - Some Band", "logo1", 20_000);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void aNewTitleRightAfterBufferingIsANewStation() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        t.onMetadata("Some Song - Some Band", "logo1", 20_000);
        t.onState(BUFFERING, 30_000);
        t.onMetadata("Fly FM", "logo1", 31_000);
        assertEquals("Fly FM", t.name());
    }

    @Test
    public void aNewTitleLongAfterBufferingIsJustRds() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        t.onState(BUFFERING, 30_000);
        t.onMetadata("Some Song - Some Band", "logo1", 30_000 + StationTracker.WINDOW_MS + 1);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void theTitleThatWasAlreadyThereWhenBufferingStartedIsNotTheNewStation() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        t.onMetadata("Some Song - Some Band", "logo1", 20_000);
        t.onState(BUFFERING, 30_000);
        t.onMetadata("Some Song - Some Band", "logo1", 31_000);   // the same text again: not a station
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void aDifferentLogoThenTheNewTitleIsANewStation() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        t.onMetadata("Some Song - Some Band", "logo1", 20_000);
        t.onMetadata("Some Song - Some Band", "logo2", 30_000);   // the logo changed first
        t.onMetadata("Fly FM", "logo2", 30_500);
        assertEquals("Fly FM", t.name());
    }

    @Test
    public void theNewTitleThenADifferentLogoIsANewStation() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        t.onMetadata("Some Song - Some Band", "logo1", 20_000);
        t.onMetadata("Fly FM", "logo1", 30_000);   // the title came first, the logo a moment later
        t.onMetadata("Fly FM", "logo2", 30_400);
        assertEquals("Fly FM", t.name());
    }

    @Test
    public void aLogoArrivingLateForTheFirstStationIsNotAChange() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "", 1_000);
        t.onMetadata("Hot FM", "logo1", 1_300);
        t.onMetadata("Some Song - Some Band", "logo1", 20_000);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void pausingAndPlayingAgainIsNotAChange() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        t.onState(PAUSED, 10_000);
        t.onState(PLAYING, 12_000);
        t.onMetadata("Some Song - Some Band", "logo1", 13_000);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void aNewSessionStartsAStationChange() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        t.newSession(40_000);
        t.onMetadata("Era", "logo3", 40_500);
        assertEquals("Era", t.name());
    }

    @Test
    public void tuningOneOurselvesSetsTheName() {
        StationTracker t = new StationTracker();
        t.expect("Suria FM");
        t.onMetadata("Some Song - Some Band", "logo1", 5_000);
        assertEquals("Suria FM", t.name());
    }

    @Test
    public void anEmptyTitleIsNeverTheStation() {
        StationTracker t = new StationTracker();
        t.onMetadata("", "logo1", 1_000);
        assertEquals("", t.name());
        t.onMetadata("Hot FM", "logo1", 2_000);
        t.onState(BUFFERING, 5_000);
        t.onMetadata("", "logo1", 5_500);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void aSavedNameStaysWhenTheLogoIsTheSameAndTheTitleIsSongText() {
        StationTracker t = new StationTracker();
        t.newSession(1_000);
        t.restore("Hot FM", "logo1");
        t.onMetadata("Some Song - Some Band", "logo1", 1_500);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void aSavedNameIsReplacedWhenTheLogoIsDifferent() {
        StationTracker t = new StationTracker();
        t.newSession(1_000);
        t.restore("Hot FM", "logo1");
        t.onMetadata("Fly FM", "logo2", 1_500);
        assertEquals("Fly FM", t.name());
    }

    @Test
    public void aSavedNameStaysWhenNoLogoIsKnown() {
        StationTracker t = new StationTracker();
        t.newSession(1_000);
        t.restore("Hot FM", "");
        t.onMetadata("Some Song - Some Band", "", 1_500);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void aSavedNameYieldsToABufferingStationChange() {
        StationTracker t = new StationTracker();
        t.newSession(1_000);
        t.restore("Hot FM", "logo1");
        t.onState(6, 30_000);
        t.onMetadata("Fly FM", "logo1", 30_500);
        assertEquals("Fly FM", t.name());
    }

    @Test
    public void restoringNothingChangesNothing() {
        StationTracker t = new StationTracker();
        t.newSession(1_000);
        t.restore("", "logo1");
        t.onMetadata("Hot FM", "logo1", 1_500);
        assertEquals("Hot FM", t.name());
    }

    @Test
    public void theLogoIsRemembered() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        assertEquals("logo1", t.logo());
    }

    @Test
    public void aLogoThatKeepsItsIdAcrossSongUpdatesNeverChangesTheStation() {
        StationTracker t = new StationTracker();
        t.onMetadata("Hot FM", "logo1", 1_000);
        for (int i = 1; i <= 5; i++) t.onMetadata("Song " + i, "logo1", 1_000 + i * 20_000);
        assertEquals("Hot FM", t.name());
    }
}
