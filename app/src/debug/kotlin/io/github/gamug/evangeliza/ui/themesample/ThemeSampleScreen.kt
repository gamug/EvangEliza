package io.github.gamug.evangeliza.ui.themesample

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.AppTheme
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.ReaderFontSize
import io.github.gamug.evangeliza.ui.theme.ReaderLineHeight

@Composable
fun ThemeSampleScreen(
    selection: SampleSelection,
    onSelectionChange: (SampleSelection) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier.fillMaxSize(), color = EvangelizaTheme.colors.bg) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 16.dp)
        ) {
            Selectors(selection, onSelectionChange)
            ThemeSampleContent(size = selection.size, lineHeight = selection.lineHeight)
        }
    }
}

@Composable
private fun Selectors(selection: SampleSelection, onSelectionChange: (SampleSelection) -> Unit) {
    OptionGroup(
        title = stringResource(R.string.theme_sample_tema),
        options = AppTheme.entries,
        selected = selection.theme,
        onSelect = { onSelectionChange(selection.copy(theme = it)) },
        label = { stringResource(themeLabel(it)) }
    )
    OptionGroup(
        title = stringResource(R.string.theme_sample_tamano),
        options = ReaderFontSize.entries,
        selected = selection.size,
        onSelect = { onSelectionChange(selection.copy(size = it)) },
        label = { stringResource(R.string.theme_sample_size_format, it.sizeSp) }
    )
    OptionGroup(
        title = stringResource(R.string.theme_sample_interlineado),
        options = ReaderLineHeight.entries,
        selected = selection.lineHeight,
        onSelect = { onSelectionChange(selection.copy(lineHeight = it)) },
        label = { stringResource(lineHeightLabel(it)) }
    )
}

@Composable
private fun <T> OptionGroup(
    title: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String
) {
    Column {
        Text(text = title, style = EvangelizaTheme.textStyles.subtitle)
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp)
        ) {
            options.forEach { option ->
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = option == selected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) }
                        )
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = option == selected, onClick = null)
                    Text(text = label(option), modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
    }
}

private fun themeLabel(theme: AppTheme): Int = when (theme) {
    AppTheme.Light -> R.string.theme_sample_claro
    AppTheme.Dark -> R.string.theme_sample_oscuro
    AppTheme.Sepia -> R.string.theme_sample_sepia
}

private fun lineHeightLabel(lineHeight: ReaderLineHeight): Int = when (lineHeight) {
    ReaderLineHeight.Tight -> R.string.theme_sample_ajustado
    ReaderLineHeight.Normal -> R.string.theme_sample_normal
    ReaderLineHeight.Wide -> R.string.theme_sample_amplio
}
