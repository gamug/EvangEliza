package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

/** Stands in for a tab screen until it exists. */
@Composable
fun TabPlaceholder(tab: TopLevelTab, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(tab.screenTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(tab.labelRes),
            style = EvangelizaTheme.textStyles.titleLg,
            color = EvangelizaTheme.colors.ink,
            modifier = Modifier.semantics { heading() }
        )
    }
}
