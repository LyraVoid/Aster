package me.bmax.apatch.ui.screen

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.bmax.apatch.R
import me.bmax.apatch.ui.module.ModuleShortcutKind
import me.bmax.apatch.ui.viewmodel.APModuleViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.HorizontalSplit
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Undo
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun APModuleCard(
    module: APModuleViewModel.ModuleInfo,
    checked: Boolean,
    updateAvailable: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onUpdate: () -> Unit,
    onAction: () -> Unit,
    onUninstall: () -> Unit,
    onUndoUninstall: () -> Unit,
) {
    val decoration = if (module.remove) {
        TextDecoration.LineThrough
    } else {
        TextDecoration.None
    }
    var shortcutKind by remember(module.id) { mutableStateOf<ModuleShortcutKind?>(null) }
    val offersShortcut = !module.remove

    shortcutKind?.let { kind ->
        ModuleShortcutDialog(
            module = module,
            initialKind = kind,
            onDismiss = { shortcutKind = null },
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onOpen.takeIf { module.hasWebUi },
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        ModuleNameRow(module = module, decoration = decoration)

                        Text(
                            text = "${stringResource(R.string.apm_version)}: ${module.version}",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp),
                            fontWeight = FontWeight(550),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textDecoration = decoration,
                        )

                        Text(
                            text = "${stringResource(R.string.apm_author)}: ${module.author}",
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 1.dp),
                            fontWeight = FontWeight(550),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textDecoration = decoration,
                        )
                    }

                    Switch(
                        checked = checked,
                        onCheckedChange = onCheckedChange,
                        enabled = !module.update && !module.remove,
                    )
                }

                Text(
                    text = module.description,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = decoration,
                )
                HorizontalDivider(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MiuixTheme.colorScheme.outline.copy(alpha = 0.5f),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val hideText = module.hasWebUi && module.hasActionScript

                    if (module.hasActionScript) {
                        ModuleActionButton(
                            icon = MiuixIcons.Play,
                            contentDescription = stringResource(R.string.apm_action),
                            text = if (hideText) null else stringResource(R.string.apm_action),
                            showText = !hideText,
                            enabled = !module.remove && module.enabled,
                            onClick = onAction,
                            onLongClick = if (offersShortcut) ({ shortcutKind = ModuleShortcutKind.Action }) else null,
                        )
                        Spacer(Modifier.width(12.dp))
                    }

                    if (module.hasWebUi) {
                        ModuleActionButton(
                            icon = MiuixIcons.HorizontalSplit,
                            contentDescription = stringResource(R.string.apm_webui_open),
                            text = if (hideText) null else stringResource(R.string.apm_webui_open),
                            showText = !hideText,
                            enabled = !module.remove && module.enabled,
                            onClick = onOpen,
                            onLongClick = if (offersShortcut) ({ shortcutKind = ModuleShortcutKind.WebUi }) else null,
                        )
                        Spacer(Modifier.width(12.dp))
                    }

                    Spacer(Modifier.weight(1f))

                    if (updateAvailable) {
                        ModuleActionButton(
                            icon = MiuixIcons.Download,
                            contentDescription = stringResource(R.string.apm_update),
                            text = stringResource(R.string.apm_update),
                            enabled = !module.remove,
                            onClick = onUpdate,
                        )
                        Spacer(Modifier.width(12.dp))
                    }

                    if (module.remove) {
                        ModuleActionButton(
                            icon = MiuixIcons.Undo,
                            contentDescription = stringResource(R.string.apm_undo),
                            text = stringResource(R.string.apm_undo),
                            onClick = onUndoUninstall,
                        )
                    } else {
                        ModuleActionButton(
                            icon = MiuixIcons.Delete,
                            contentDescription = stringResource(R.string.apm_uninstall),
                            text = stringResource(R.string.apm_uninstall),
                            onClick = onUninstall,
                        )
                    }
                }
            }
            if (module.update) {
                ModuleStateIndicator(MiuixIcons.Download)
            }
        }
    }
}

@Composable
private fun ModuleNameRow(
    module: APModuleViewModel.ModuleInfo,
    decoration: TextDecoration,
) {
    SubcomposeLayout { constraints ->
        val tag = if (module.metamodule) {
            subcompose("meta") {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MiuixTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = "META",
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }.single().measure(constraints.copy(minWidth = 0, minHeight = 0))
        } else null
        val spacing = if (tag == null) 0 else 6.dp.roundToPx()
        val reserved = (tag?.width ?: 0) + spacing
        val nameWidth = (constraints.maxWidth - reserved).coerceAtLeast(0)
        var textLayout: TextLayoutResult? = null
        val name = subcompose("name") {
            Text(
                text = module.name,
                fontSize = 17.sp,
                fontWeight = FontWeight(550),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textDecoration = decoration,
                onTextLayout = { textLayout = it },
            )
        }.single().measure(constraints.copy(minWidth = constraints.minWidth.coerceAtMost(nameWidth), maxWidth = nameWidth))
        val width = (name.width + reserved).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = maxOf(name.height, tag?.height ?: 0)
        layout(width, height) {
            name.placeRelative(0, 0)
            if (tag != null) {
                val end = textLayout?.let { it.getLineRight(it.lineCount - 1).toInt() } ?: name.width
                tag.placeRelative((end + spacing).coerceAtMost(width - tag.width), (height - tag.height) / 2)
            }
        }
    }
}

@Composable
internal fun APModuleBadge(
    text: String,
    containerColor: Color = MiuixTheme.colorScheme.tertiaryContainer,
    contentColor: Color = MiuixTheme.colorScheme.onTertiaryContainer,
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
internal fun APModuleIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    containerColor: Color = MiuixTheme.colorScheme.secondaryVariant,
    contentColor: Color = MiuixTheme.colorScheme.onSecondaryVariant,
) {
    val interactionSource = remember { MutableInteractionSource() }
    // Miuix's IconButton has no long press and the card's own long press belongs to another
    // feature, so this is that button drawn the way Miuix draws it (same surface, same 40dp),
    // with the gesture the shortcut needs.
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
            .then(
                if (containerColor == Color.Unspecified) {
                    Modifier
                } else {
                    Modifier.squircleBackground(color = containerColor, cornerRadius = 40.dp)
                },
            )
            .combinedClickable(
                role = Role.Button,
                interactionSource = interactionSource,
                onLongClick = onLongClick,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
            tint = contentColor,
        )
    }
}

@Composable
internal fun ModuleMountWarningCard(
    text: String,
    onClosed: () -> Unit,
) {
    APModuleNoticeCard(
        message = text,
        icon = MiuixIcons.Info,
        onDismiss = onClosed,
    )
}

@Composable
internal fun APModuleNoticeCard(
    message: String,
    icon: ImageVector = MiuixIcons.Info,
    title: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.errorContainer,
            contentColor = MiuixTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MiuixTheme.colorScheme.onErrorContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = message,
                    modifier = Modifier.padding(top = if (title.isNullOrBlank()) 0.dp else 4.dp),
                    style = MiuixTheme.textStyles.body2,
                )
                if (!actionLabel.isNullOrBlank() && onAction != null) {
                    TextButton(
                        text = actionLabel,
                        onClick = onAction,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            if (onDismiss != null) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = MiuixIcons.Close,
                        contentDescription = stringResource(android.R.string.cancel),
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
    }
}

@Composable
internal fun APModuleLoadingState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
internal fun APModuleEmptyState(
    isSearching: Boolean,
    onInstall: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = if (isSearching) MiuixIcons.Search else MiuixIcons.Add,
            contentDescription = null,
            modifier = Modifier.size(38.dp),
            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Text(
            text = stringResource(
                if (isSearching) {
                    R.string.apm_no_search_results
                } else {
                    R.string.apm_empty
                },
            ),
            modifier = Modifier.padding(top = 12.dp),
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        if (!isSearching && onInstall != null) {
            Button(
                onClick = onInstall,
                modifier = Modifier.padding(top = 16.dp),
                colors = ButtonDefaults.buttonColorsPrimary(),
                insideMargin = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = MiuixIcons.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.apm_install),
                    style = MiuixTheme.textStyles.button,
                )
            }
        }
    }
}

@Composable
internal fun APModuleLoadErrorCard(
    onRetry: () -> Unit,
) {
    APModuleNoticeCard(
        message = stringResource(R.string.apm_load_failed),
        actionLabel = stringResource(R.string.apm_retry),
        onAction = onRetry,
    )
}
