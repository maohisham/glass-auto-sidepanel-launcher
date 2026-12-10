package com.glass.headunit;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class RadioTextTest {

    @Test
    public void theStationIsTheNameAndTheRdsTextIsTheInfo() {
        assertArrayEquals(new String[]{"Hot FM", "Some Song - Some Band"}, RadioText.lines("Hot FM", "Some Song - Some Band", ""));
    }

    @Test
    public void anArtistGoesOnItsOwnLine() {
        assertArrayEquals(new String[]{"Hot FM", "Some Song\nSome Band"}, RadioText.lines("Hot FM", "Some Song", "Some Band"));
    }

    @Test
    public void whenTheTitleIsStillTheStationThereIsNoInfoLine() {
        assertArrayEquals(new String[]{"Hot FM", ""}, RadioText.lines("Hot FM", "hot fm", ""));
    }

    @Test
    public void withoutAStationTheTitleIsTheNameAndTheArtistIsTheInfo() {
        assertArrayEquals(new String[]{"Some Title", "Some Artist"}, RadioText.lines("", "Some Title", "Some Artist"));
    }

    @Test
    public void nothingAtAllGivesEmptyLines() {
        assertArrayEquals(new String[]{"", ""}, RadioText.lines(null, null, null));
    }
}
