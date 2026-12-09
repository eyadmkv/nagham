package com.eyadmkv.nagham.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import com.eyadmkv.nagham.ui.components.NaghamSwitch
import com.eyadmkv.nagham.ui.components.SwitchThumbTag
import com.eyadmkv.nagham.ui.components.SwitchTrackTag
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The switch has to be the same switch in both states: same thumb, same inset, only the travel
 * changes, and the thumb never draws outside the track. Measured from the render rather than
 * trusted, because on the phone the two states looked like two different pieces of geometry.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w360dp-h780dp-xxhdpi")
class SwitchGeometryTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun thumbIsTheSameSizeAndStaysInsideTheTrackInBothStates() {
        rule.setContent {
            NaghamTheme(dynamic = false) {
                Column(Modifier.padding(8.dp)) {
                    NaghamSwitch(checked = false, onChange = {})
                    NaghamSwitch(checked = true, onChange = {})
                }
            }
        }
        val tracks = rule.onAllNodesWithTag(SwitchTrackTag, useUnmergedTree = true)
        val thumbs = rule.onAllNodesWithTag(SwitchThumbTag, useUnmergedTree = true)
        val offTrack = tracks[0].fetchSemanticsNode().boundsInRoot
        val onTrack = tracks[1].fetchSemanticsNode().boundsInRoot
        val offThumb = thumbs[0].fetchSemanticsNode().boundsInRoot
        val onThumb = thumbs[1].fetchSemanticsNode().boundsInRoot

        // Same thumb in both states.
        assertThat(offThumb.width).isEqualTo(onThumb.width)
        assertThat(offThumb.height).isEqualTo(onThumb.height)

        // Same inset: off sits inset from the leading edge, on sits the same distance from the
        // trailing edge, and neither draws outside the track.
        val offInset = offThumb.left - offTrack.left
        val onInset = onTrack.right - onThumb.right
        assertThat(offInset).isGreaterThan(0f)
        assertThat(onInset).isWithin(0.5f).of(offInset)
        assertThat(onThumb.top).isAtLeast(onTrack.top)
        assertThat(onThumb.bottom).isAtMost(onTrack.bottom)
        assertThat(offThumb.right).isAtMost(offTrack.right)

        // And it actually travelled: the on thumb is on the other side of the centre line.
        val centre = (onTrack.left + onTrack.right) / 2f
        val onCentre = (onThumb.left + onThumb.right) / 2f
        val offCentre = (offThumb.left + offThumb.right) / 2f
        assertThat(onCentre).isGreaterThan(centre)
        assertThat(onCentre - offCentre).isAtLeast(30f)
    }
}
