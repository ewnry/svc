package dev.ewnry.svc

import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable fun SettingValue(value: String) {
    val qualifier = optionQualifier(value)
    val label = qualifier?.let { "${it.first} ${L10n.text(it.second)}" } ?: value
    Txt(label, Modifier.widthIn(max = 160.dp), size = if(LocalLook.current.glass)17 else 15, secondary = true, maxLines = 1)
}
