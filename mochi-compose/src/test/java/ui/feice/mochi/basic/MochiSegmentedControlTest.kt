// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ui.feice.mochi.theme.MochiTheme

/** [MochiSegmentedControl] 泛型版的可空值域与无选中态。 */
@RunWith(RobolectricTestRunner::class)
class MochiSegmentedControlTest {
    @get:Rule val rule = createComposeRule()

    private val items = persistentListOf(
        MochiSegmentedItem<String?>(null, "按场景"),
        MochiSegmentedItem<String?>("detach", "全部分离"),
        MochiSegmentedItem<String?>("cover", "全部包裹"),
    )

    @Test
    fun nullItemValueIsInitiallySelected() {
        rule.setContent {
            MochiTheme {
                MochiSegmentedControl<String?>(
                    selected = null,
                    onValueChange = {},
                    items = items,
                )
            }
        }

        rule.onNodeWithText("按场景").assertIsSelected()
        rule.onNodeWithText("全部分离").assertIsNotSelected()
        rule.onNodeWithText("全部包裹").assertIsNotSelected()
    }

    @Test
    fun clickingNullItemSelectsIt() {
        var selected: String? by mutableStateOf("detach")
        rule.setContent {
            MochiTheme {
                MochiSegmentedControl<String?>(
                    selected = selected,
                    onValueChange = { selected = it },
                    items = items,
                )
            }
        }

        rule.onNodeWithText("全部分离").assertIsSelected()
        rule.onNodeWithText("按场景").performClick()
        rule.onNodeWithText("按场景").assertIsSelected()
        rule.onNodeWithText("全部分离").assertIsNotSelected()
    }

    @Test
    fun missingValueSelectsNothing() {
        rule.setContent {
            MochiTheme {
                MochiSegmentedControl<String?>(
                    selected = "missing",
                    onValueChange = {},
                    items = items,
                )
            }
        }

        rule.onNodeWithText("按场景").assertIsNotSelected()
        rule.onNodeWithText("全部分离").assertIsNotSelected()
        rule.onNodeWithText("全部包裹").assertIsNotSelected()
    }

    @Test
    fun nullWithoutNullItemSelectsNothing() {
        val noNullItems = persistentListOf(
            MochiSegmentedItem<String?>("detach", "全部分离"),
            MochiSegmentedItem<String?>("cover", "全部包裹"),
        )
        rule.setContent {
            MochiTheme {
                MochiSegmentedControl<String?>(
                    selected = null,
                    onValueChange = {},
                    items = noNullItems,
                )
            }
        }

        rule.onNodeWithText("全部分离").assertIsNotSelected()
        rule.onNodeWithText("全部包裹").assertIsNotSelected()
    }
}
