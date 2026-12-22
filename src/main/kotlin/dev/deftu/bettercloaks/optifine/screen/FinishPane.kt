@file:OptIn(ExperimentalDesignUiApi::class)

package dev.deftu.bettercloaks.optifine.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.components.CardBorder
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.StatusTone
import org.polyfrost.design.ui.components.Text
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.Toasts
import org.polyfrost.design.ui.components.cardSurface
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.utils.v1.ClipboardHelper

/** What to fill in on the page that just opened, with a copy button for everything that is typed there. */
@Composable
fun FinishPane(model: EditorModel, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val theme = PolyTheme.current
    ScrollContainer(modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("bettercloaks.optifine.finish.title"), style = PolyTheme.typography.titleSmall)
            Text(tr("bettercloaks.optifine.finish.text"), color = theme.textColorSecondary)
            if (model.draft.mode == EditorMode.BANNER) Text(tr("bettercloaks.optifine.finish.copied"), color = theme.textColorSecondary)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (field in model.draft.siteFields()) key(field.name) { FieldRow(field) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(tr("bettercloaks.optifine.keep_editing"), model::keepEditing)
                TextButton(tr("bettercloaks.optifine.done"), onDone, style = ControlStyle.Primary)
            }
        }
    }
}

@Composable
private fun FieldRow(field: SiteField) {
    val theme = PolyTheme.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .cardSurface(PolyTheme.shapes.field, hoverGlow = false, border = CardBorder.Solid)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(field.name, Modifier.width(64.dp), color = theme.textColorSecondary, style = PolyTheme.typography.label)
        Text(field.value, Modifier.weight(1f))
        if (field.typed) {
            IconButton(
                "copy",
                tr("bettercloaks.optifine.copy", field.name),
                { if (ClipboardHelper.setString(field.value)) Toasts.show(tr("bettercloaks.optifine.copied", field.name), StatusTone.Success) },
                size = ControlSize.Compact,
            )
        }
    }
}
