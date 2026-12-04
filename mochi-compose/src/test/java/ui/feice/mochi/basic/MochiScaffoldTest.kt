// Copyright 2026, mochi-compose contributors
// SPDX-License-Identifier: Apache-2.0

package ui.feice.mochi.basic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import ui.feice.mochi.navigation.MochiTabScaffoldDefaults
import ui.feice.mochi.navigation.MochiTitleScaffold
import ui.feice.mochi.theme.MochiTheme

/** [MochiScaffold] 的槽位和正文内边距不依赖具体页面组件。 */
@RunWith(RobolectricTestRunner::class)
class MochiScaffoldTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun contentPaddingMatchesMeasuredBars() {
        var padding: PaddingValues? = null
        rule.setContent {
            MochiTheme {
                MochiScaffold(
                    topBar = { Box(Modifier.fillMaxWidth().height(24.dp).testTag("top")) },
                    bottomBar = { Box(Modifier.fillMaxWidth().height(40.dp).testTag("bottom")) },
                ) {
                    padding = it
                    Box(Modifier.fillMaxSize().testTag("body"))
                }
            }
        }
        rule.onNodeWithTag("top").assertExists()
        rule.onNodeWithTag("bottom").assertExists()
        rule.onNodeWithTag("body").assertExists()
        rule.runOnIdle {
            assertEquals(24.dp, padding?.calculateTopPadding())
            assertEquals(40.dp, padding?.calculateBottomPadding())
        }
    }

    @Test
    fun titleScaffoldClearsItsOwnBottomBar() {
        var bodyBottomInset = 0.dp
        rule.setContent {
            MochiTheme {
                MochiTitleScaffold(
                    title = "标题",
                    largeTitle = false,
                    bottomBar = { Box(Modifier.fillMaxWidth().height(56.dp).testTag("title-bar")) },
                ) {
                    bodyBottomInset = MochiTabScaffoldDefaults.contentBottomPadding()
                    Box(Modifier.testTag("title-content"))
                }
            }
        }
        rule.onNodeWithTag("title-bar").assertExists()
        rule.onNodeWithTag("title-content").assertExists()
        rule.runOnIdle { assertTrue(bodyBottomInset >= 56.dp) }
    }

    @Test
    fun nestedTitleScaffoldClearsOuterBottomBar() {
        var bodyBottomInset = 0.dp
        rule.setContent {
            MochiTheme {
                MochiScaffold(
                    bottomBar = { Box(Modifier.fillMaxWidth().height(48.dp).testTag("outer-bar")) },
                ) {
                    MochiTitleScaffold(title = "标题", largeTitle = false) {
                        bodyBottomInset = MochiTabScaffoldDefaults.contentBottomPadding()
                        Box(Modifier.testTag("nested-content"))
                    }
                }
            }
        }
        rule.onNodeWithTag("outer-bar").assertExists()
        rule.onNodeWithTag("nested-content").assertExists()
        rule.runOnIdle { assertTrue(bodyBottomInset >= 48.dp) }
    }

    @Test
    fun toolbarScaffoldKeepsOverlaySlot() {
        rule.setContent {
            MochiTheme {
                MochiToolbarScaffold(
                    toolbar = { Box(Modifier.fillMaxWidth().height(32.dp).testTag("toolbar")) },
                ) {
                    Box(Modifier.fillMaxSize().testTag("content"))
                }
            }
        }
        rule.onNodeWithTag("content").assertExists()
        rule.onNodeWithTag("toolbar").assertExists()
    }
}
