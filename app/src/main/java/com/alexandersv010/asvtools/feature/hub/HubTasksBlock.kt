package com.alexandersv010.asvtools.feature.hub

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.tasks.RunningTask
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.core.theme.LocalAppTheme
import com.alexandersv010.asvtools.core.theme.Motion
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.core.ui.components.AsvIconBadge
import com.alexandersv010.asvtools.core.ui.components.Card

/**
 * Bloque de tareas activas del hub: una tarjeta por tarea con icono, nombre,
 * barra animada, fase y acciones «Abrir» y «Cancelar». En Sereno se pintan
 * como filas limpias separadas por una línea fina, sin caja pesada.
 */
@Composable
fun HubTasksBlock(
    tasks: List<RunningTask>,
    onTaskOpen: (String) -> Unit,
    onTaskCancel: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tasks.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(id = R.string.hub_tasks_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = tasks.size.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        NotificationPermissionNotice()
        tasks.forEach { task ->
            TaskCard(
                task = task,
                onOpen = { onTaskOpen(task.toolId) },
                onCancel = { onTaskCancel(task.id) },
            )
        }
    }
}

/** Aviso discreto si faltan notificaciones en Android 13 o superior. */
@Composable
private fun NotificationPermissionNotice() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var dismissed by rememberSaveable { mutableStateOf(false) }
    val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
    if (granted || dismissed) return
    val request = rememberPermissionsRequest(listOf(Manifest.permission.POST_NOTIFICATIONS))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(id = R.string.task_permission_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(Spacing.sm))
        TextButton(onClick = { dismissed = true }) {
            Text(text = stringResource(id = R.string.task_cancel))
        }
        TextButton(onClick = { request.onRequestPermissions() }) {
            Text(text = stringResource(id = R.string.task_permission_action))
        }
    }
}

@Composable
private fun TaskCard(
    task: RunningTask,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val tool = TaskTool.fromKey(task.toolId)
    val content: @Composable () -> Unit = {
        TaskCardContent(task = task, tool = tool, onOpen = onOpen, onCancel = onCancel)
    }
    if (theme == ThemeMode.SERENO) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Radius.small))
                    .clickable(onClick = onOpen)
                    .padding(vertical = Spacing.sm),
            ) {
                content()
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    } else {
        Card(
            onClick = onOpen,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Radius.medium),
        ) {
            Column(modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)) {
                content()
            }
        }
    }
}

@Composable
private fun TaskCardContent(
    task: RunningTask,
    tool: TaskTool?,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
) {
    val progress by animateFloatAsState(
        targetValue = task.progress ?: 0f,
        animationSpec = tween(durationMillis = Motion.SLOW),
        label = "taskProgress",
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (tool != null) {
                AsvIconBadge(
                    icon = tool.icon,
                    accent = MaterialTheme.colorScheme.primary,
                    size = 34.dp,
                    iconSize = 18.dp,
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.phase.isNotBlank()) {
                    Text(
                        text = task.phase,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TextButton(onClick = onOpen) {
                Text(text = stringResource(id = R.string.task_open))
            }
            if (task.cancelable) {
                TextButton(onClick = onCancel) {
                    Text(text = stringResource(id = R.string.task_cancel))
                }
            }
        }
        val progressValue = task.progress
        if (progressValue == null) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
