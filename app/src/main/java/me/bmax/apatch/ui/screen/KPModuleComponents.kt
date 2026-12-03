package me.bmax.apatch.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.bmax.apatch.R
import me.bmax.apatch.ui.kernelmodule.KPModuleStatus
import me.bmax.apatch.ui.kernelmodule.resolveKPModuleStatuses
import me.bmax.apatch.ui.viewmodel.KPModel
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Update
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun KPModuleCard(
    module: KPModel.KPMInfo,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onControl: () -> Unit,
    onRemove: () -> Unit,
    updateVersion: String?,
    onUpdate: () -> Unit,
) {
    val statuses = resolveKPModuleStatuses(
        loadSource = module.loadSource,
        loaded = module.loaded,
        installed = module.installed,
        disabled = module.disabled,
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        pressFeedbackType = PressFeedbackType.Sink,
    ) {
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = module.name,
                        modifier = Modifier.weight(1f, fill = false),
                        fontSize = 17.sp,
                        fontWeight = FontWeight(550),
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    statuses.firstOrNull { it != KPModuleStatus.LOADED }?.let { status ->
                        Spacer(Modifier.width(6.dp))
                        KPModuleStatusBadge(status)
                    }
                }

                Text(
                    text = "${stringResource(R.string.kpm_version)}: ${module.version}",
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp),
                    fontWeight = FontWeight(550),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )

                Text(
                    text = "${stringResource(R.string.kpm_author)}: ${module.author}",
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 1.dp),
                    fontWeight = FontWeight(550),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )

                if (module.args.isNotBlank()) {
                    Text(
                        text = "${stringResource(R.string.kpm_args)}: ${module.args}",
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 1.dp),
                        fontWeight = FontWeight(550),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                if (updateVersion != null) {
                    Text(
                        text = stringResource(R.string.kpm_update_available, updateVersion),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }

            }

            if (module.installed && module.loadSource != "embedded") {
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                )
            }
        }

        Text(
            text = module.description,
            modifier = Modifier.padding(horizontal = 16.dp),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )

        if (module.loaded || (module.installed && module.loadSource != "embedded") || updateVersion != null) {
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
                horizontalArrangement = Arrangement.End,
            ) {
                if (updateVersion != null) {
                    val update = stringResource(R.string.apm_update)
                    ModuleActionButton(icon = MiuixIcons.Update, contentDescription = update, text = update, onClick = onUpdate)
                    Spacer(Modifier.width(12.dp))
                }
                if (module.loaded) {
                    ModuleActionButton(
                        icon = MiuixIcons.Settings,
                        contentDescription = stringResource(R.string.kpm_control),
                        text = stringResource(R.string.kpm_control),
                        onClick = onControl,
                    )
                }

                if (module.loadSource != "embedded") {
                    Spacer(Modifier.width(12.dp))
                    ModuleActionButton(
                        icon = MiuixIcons.Delete,
                        contentDescription = stringResource(R.string.kpm_unload),
                        text = stringResource(R.string.kpm_unload),
                        onClick = onRemove,
                    )
                }
            }
        }
    }
}

@Composable
private fun KPModuleStatusBadge(status: KPModuleStatus) {
    val label = when (status) {
        KPModuleStatus.EMBEDDED -> stringResource(R.string.kpm_embedded)
        KPModuleStatus.LOADED -> stringResource(R.string.kpm_loaded)
        KPModuleStatus.INSTALLED -> stringResource(R.string.kpm_installed)
        KPModuleStatus.DISABLED -> stringResource(R.string.kpm_disabled)
    }
    Surface(shape = RoundedCornerShape(4.dp), color = MiuixTheme.colorScheme.tertiaryContainer) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            color = MiuixTheme.colorScheme.onTertiaryContainer,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            maxLines = 1,
        )
    }
}

@Composable
internal fun KPModuleLoadErrorCard(onRetry: () -> Unit) {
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
                imageVector = MiuixIcons.Info,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MiuixTheme.colorScheme.onErrorContainer,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.kpm_load_failed),
                    style = MiuixTheme.textStyles.body2,
                )
                TextButton(
                    text = stringResource(R.string.kpm_retry),
                    onClick = onRetry,
                    modifier = Modifier.padding(top = 6.dp),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}
