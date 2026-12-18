package es.alejandro.grandarbiter.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Issue #76: a button near the bottom of a very tall first (or last) row of a group did not get touches,
 * because the row's rounded-on-one-side shape also clipped its touch area. Touches more than about
 * 8,192 px below the row's top were lost (8,000 px worked, 8,150 px did not), so these rows are taller.
 */
@RunWith(AndroidJUnit4::class)
class GroupedItemTouchTest {

    @get:Rule val compose = createComposeRule()

    private fun clicksAtBottomOfRow(index: Int, count: Int, tallPx: Int = 20_000): Int {
        var clicks = 0
        compose.setContent {
            val tall = with(LocalDensity.current) { tallPx.toDp() }
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    repeat(count) { i ->
                        Box(Modifier.groupedItem(i, count)) {
                            Column {
                                Spacer(Modifier.height(if (i == index) tall else 40.dp))
                                if (i == index) Button(onClick = { clicks++ }) { Text("Target") }
                            }
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Target").performScrollTo().performClick()
        compose.waitForIdle()
        return clicks
    }

    @Test fun firstRow() = assertEquals(1, clicksAtBottomOfRow(index = 0, count = 2))

    @Test fun lastRow() = assertEquals(1, clicksAtBottomOfRow(index = 1, count = 2))

    @Test fun onlyRow() = assertEquals(1, clicksAtBottomOfRow(index = 0, count = 1))

    @Test fun middleRow() = assertEquals(1, clicksAtBottomOfRow(index = 1, count = 3))
}
