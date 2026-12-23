package com.kapdroid.pomtom.settings.presentation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kapdroid.pomtom.designsystem.components.AuroraBackground
import com.kapdroid.pomtom.designsystem.components.CompanionAssets
import com.kapdroid.pomtom.designsystem.components.CompanionPreviewTile
import com.kapdroid.pomtom.designsystem.components.ErrorStrip
import com.kapdroid.pomtom.designsystem.components.ProgressMark
import com.kapdroid.pomtom.designsystem.components.ScreenHeader
import com.kapdroid.pomtom.designsystem.components.Toggle
import com.kapdroid.pomtom.designsystem.resources.Res
import com.kapdroid.pomtom.designsystem.theme.PomtomTheme
import com.kapdroid.pomtom.designsystem.theme.palettes.RipePalette
import com.kapdroid.pomtom.designsystem.theme.palettes.SundownPalette
import com.kapdroid.pomtom.designsystem.util.LocalBarSpace
import com.kapdroid.pomtom.designsystem.util.screenInsets
import com.kapdroid.pomtom.designsystem.util.softCard
import com.kapdroid.pomtom.domain.entity.AppTheme
import com.kapdroid.pomtom.domain.entity.CompanionType
import com.kapdroid.pomtom.domain.entity.SessionConfig
import com.kapdroid.pomtom.domain.entity.Wallpaper
import com.kapdroid.pomtom.domain.entity.WallpaperSource
import com.kapdroid.pomtom.filepicker.FileKind
import com.kapdroid.pomtom.filepicker.PickerCancelledException
import com.kapdroid.pomtom.filepicker.rememberFilePicker
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val launcher = rememberFilePicker(kind = FileKind.IMAGE) { result ->
        result.fold(
            onSuccess = { picked ->
                viewModel.onEvent(
                    SettingsUiEvent.ImportWallpaper(
                        sourceUri = picked.absolutePath,
                        displayName = picked.displayName,
                    ),
                )
            },
            onFailure = { error ->
                if (error !== PickerCancelledException) {
                    viewModel.onEvent(SettingsUiEvent.WallpaperPickerError(error.message))
                }
            },
        )
    }
    SettingsContent(
        state = state,
        onLaunchPicker = { launcher.launch() },
        onEvent = viewModel::onEvent,
    )
}

@Composable
private fun SettingsContent(
    state: SettingsUiState,
    onLaunchPicker: () -> Unit,
    onEvent: (SettingsUiEvent) -> Unit,
) {
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    AuroraBackground {
        Box(Modifier.fillMaxSize().then(screenInsets()), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxHeight().widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = LocalBarSpace.current + 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item { ScreenHeader("Settings") }
                item { SessionSection(state.sessionConfig, onEvent) }
                item { StrictSection(state.sessionConfig.strictMode, onEvent) }
                item { CompanionSection(state.companion, onEvent) }
                item { AestheticSection(state.theme, onEvent) }
                item {
                    WallpaperSection(
                        wallpapers = state.wallpapers,
                        activeId = state.activeWallpaperId,
                        isImporting = state.isImportingWallpaper,
                        errorMessage = state.wallpaperError,
                        onLaunchPicker = onLaunchPicker,
                        onEvent = onEvent,
                    )
                }
                item {
                    Section(title = "About") {
                        DurationRow(label = "Privacy policy", value = "", onClick = { showPrivacy = true })
                    }
                }
            }
        }
    }

    if (showPrivacy) PrivacySheet(onDismiss = { showPrivacy = false })

    state.activeEditor?.let { field ->
        DurationEditorSheet(
            field = field,
            sessionConfig = state.sessionConfig,
            onDismiss = { onEvent(SettingsUiEvent.DismissEditor) },
            onEvent = onEvent,
        )
    }
}

@Composable
private fun SessionSection(config: SessionConfig, onEvent: (SettingsUiEvent) -> Unit) {
    Section(title = "Session") {
        DurationRow(
            label = "Focus",
            value = "${config.focus.inWholeMinutes} min",
            onClick = { onEvent(SettingsUiEvent.OpenEditor(DurationField.FOCUS)) },
        )
        Divider()
        DurationRow(
            label = "Short break",
            value = "${config.shortBreak.inWholeMinutes} min",
            onClick = { onEvent(SettingsUiEvent.OpenEditor(DurationField.SHORT_BREAK)) },
        )
        Divider()
        DurationRow(
            label = "Long break",
            value = "${config.longBreak.inWholeMinutes} min",
            onClick = { onEvent(SettingsUiEvent.OpenEditor(DurationField.LONG_BREAK)) },
        )
        Divider()
        DurationRow(
            label = "Long break every",
            value = "${config.cyclesBeforeLong} rounds",
            onClick = { onEvent(SettingsUiEvent.OpenEditor(DurationField.CYCLES_BEFORE_LONG)) },
        )
    }
}

@Composable
private fun StrictSection(enabled: Boolean, onEvent: (SettingsUiEvent) -> Unit) {
    Section(title = "Strict mode") {
        ToggleRow(
            label = "Stay until it's done",
            description = if (enabled) "Leaving the app or locking the phone ends the session. Turn this off to pause, skip, or use other apps while the timer runs."
            else "Turn this on and leaving the app ends the session. The screen stays on, and giving up takes a 3 second hold.",
            checked = enabled,
            onCheckedChange = { onEvent(SettingsUiEvent.SetStrictMode(it)) },
        )
    }
}

@Composable
private fun CompanionSection(selected: CompanionType, onEvent: (SettingsUiEvent) -> Unit) {
    Section(title = "Your company") {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CompanionType.entries.forEach { type ->
                CompanionRow(
                    type = type,
                    selected = type == selected,
                    onClick = { onEvent(SettingsUiEvent.SetCompanion(type)) },
                )
            }
        }
    }
}

@Composable
private fun CompanionRow(
    type: CompanionType,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = PomtomTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.amber.copy(alpha = 0.12f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) colors.amber.copy(alpha = 0.6f) else colors.ink3.copy(alpha = 0.20f),
                shape = RoundedCornerShape(14.dp),
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompanionPreviewTile(
            assetPath = type.assetPath(),
            widthDp = 76.dp,
            heightDp = 52.dp,
            content = if (type == CompanionType.TOMATO) ({ ProgressMark(1f, if (colors.sky) 34.dp else 44.dp) }) else null,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (type == CompanionType.TOMATO && colors.sky) "Sunset" else type.title(),
                style = PomtomTheme.typography.bodyEmphasis,
                color = colors.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (type == CompanionType.TOMATO && colors.sky) "The sun goes down as you focus." else type.subtitle(),
                style = PomtomTheme.typography.caption,
                color = colors.ink3,
            )
        }
        if (selected) {
            Spacer(Modifier.width(10.dp))
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun CompanionType.assetPath(): String? = when (this) {
    CompanionType.OFF, CompanionType.TOMATO -> null
    CompanionType.MEDITATING_FOX -> CompanionAssets.MEDITATING_FOX
    CompanionType.MOON_CAT -> CompanionAssets.MOON_CAT
    CompanionType.PLAYFUL_CAT -> CompanionAssets.PLAYFUL_CAT
}

private fun CompanionType.title(): String = when (this) {
    CompanionType.OFF -> "Just the timer"
    CompanionType.TOMATO -> "Tomato"
    CompanionType.MEDITATING_FOX -> "Meditating fox"
    CompanionType.MOON_CAT -> "Moonlit cat"
    CompanionType.PLAYFUL_CAT -> "Playful cat"
}

private fun CompanionType.subtitle(): String = when (this) {
    CompanionType.OFF -> "Big numbers, nothing else."
    CompanionType.TOMATO -> "Ripens as you focus."
    CompanionType.MEDITATING_FOX -> "Sits calmly beside you."
    CompanionType.MOON_CAT -> "Fishes from the moon."
    CompanionType.PLAYFUL_CAT -> "Bounces while you work."
}

@Composable
private fun AestheticSection(selected: AppTheme, onEvent: (SettingsUiEvent) -> Unit) {
    Section(title = "Look") {
        ThemeGrid(
            selected = selected,
            onSelect = { onEvent(SettingsUiEvent.SetTheme(it)) },
        )
    }
}

@Composable
private fun WallpaperSection(
    wallpapers: List<Wallpaper>,
    activeId: String?,
    isImporting: Boolean,
    errorMessage: String?,
    onLaunchPicker: () -> Unit,
    onEvent: (SettingsUiEvent) -> Unit,
) {
    // Bundled wallpapers come first (the repository pre-pends them), then user-imported.
    // Both use the same WallpaperTile composable; bundled tiles just suppress the delete
    // affordance because their existence is compile-time, not user data.
    Section(title = "Wallpaper") {
        Column(modifier = Modifier.padding(12.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    NoneTile(
                        selected = activeId == null,
                        onClick = { onEvent(SettingsUiEvent.SelectWallpaper(null)) },
                    )
                }
                items(wallpapers, key = { it.id }) { wallpaper ->
                    WallpaperTile(
                        wallpaper = wallpaper,
                        selected = wallpaper.id == activeId,
                        onSelect = { onEvent(SettingsUiEvent.SelectWallpaper(wallpaper.id)) },
                        onDelete = { onEvent(SettingsUiEvent.DeleteWallpaper(wallpaper.id)) },
                    )
                }
                item {
                    AddTile(
                        isImporting = isImporting,
                        onClick = onLaunchPicker,
                    )
                }
            }
            if (errorMessage != null) {
                Spacer(Modifier.height(10.dp))
                ErrorStrip(errorMessage) { onEvent(SettingsUiEvent.DismissWallpaperError) }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Shown behind the app, dimmed so text stays easy to read. It replaces the sunset in Sundown.",
                style = PomtomTheme.typography.caption,
                color = PomtomTheme.colors.ink3,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun NoneTile(selected: Boolean, onClick: () -> Unit) {
    val colors = PomtomTheme.colors
    val borderColor = if (selected) colors.ink else colors.ink3.copy(alpha = 0.30f)
    val borderWidth by animateDpAsState(targetValue = if (selected) 2.dp else 1.dp, label = "wallpaper-none-border")
    Box(
        modifier = Modifier
            .size(width = 88.dp, height = 116.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(colors.bg2, colors.bg3)))
            .border(width = borderWidth, color = borderColor, shape = RoundedCornerShape(14.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "No wallpaper" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.HideImage,
            contentDescription = null,
            tint = colors.ink2,
            modifier = Modifier.size(26.dp),
        )
        if (selected) SelectedBadge(modifier = Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun WallpaperTile(
    wallpaper: Wallpaper,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = PomtomTheme.colors
    val borderColor = if (selected) colors.ink else colors.ink3.copy(alpha = 0.30f)
    val borderWidth by animateDpAsState(targetValue = if (selected) 2.dp else 1.dp, label = "wallpaper-tile-border")
    val isBundled = wallpaper.source == WallpaperSource.BUNDLED
    Box(
        modifier = Modifier
            .size(width = 88.dp, height = 116.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.bg2)
            .border(width = borderWidth, color = borderColor, shape = RoundedCornerShape(14.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = wallpaper.displayName },
    ) {
        AsyncImage(
            model = wallpaper.localPath.asWallpaperModel(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop,
        )
        when {
            selected -> SelectedBadge(modifier = Modifier.align(Alignment.TopEnd))
            // Bundled wallpapers can't be deleted (they live in the binary), so we omit
            // the delete affordance entirely. The repo also defends against deletion at
            // the call site as belt-and-braces.
            isBundled -> Unit
            else -> DeleteBadge(
                onClick = onDelete,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
    }
}

@Composable
private fun AddTile(isImporting: Boolean, onClick: () -> Unit) {
    val colors = PomtomTheme.colors
    Box(
        modifier = Modifier
            .size(width = 88.dp, height = 116.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cream)
            .border(
                width = 1.dp,
                color = colors.ink3.copy(alpha = 0.30f),
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(role = Role.Button, enabled = !isImporting, onClick = onClick)
            .semantics { contentDescription = "Add wallpaper" },
        contentAlignment = Alignment.Center,
    ) {
        if (isImporting) {
            CircularProgressIndicator(
                color = colors.ink2,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = colors.ink2,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Add",
                    style = PomtomTheme.typography.label,
                    color = colors.ink3,
                )
            }
        }
    }
}

@Composable
private fun SelectedBadge(modifier: Modifier = Modifier) {
    val colors = PomtomTheme.colors
    Box(
        modifier = modifier
            .padding(6.dp)
            .size(22.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(colors.ink),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = colors.surface,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun DeleteBadge(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PomtomTheme.colors
    Box(
        modifier = modifier
            .padding(6.dp)
            .size(28.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(colors.bg0.copy(alpha = 0.9f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Delete wallpaper" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * Resolves a [Wallpaper.localPath] to a URL Coil can load. Mirrors the helper in
 * `AuroraBackground` — kept local rather than shared to avoid coupling Settings to a
 * designsystem private. The three shapes:
 *  - Already-qualified URI (`file:`, `content:`, `http`) → as-is (user-imported file
 *    paths and content URIs).
 *  - Relative compose-resource path (`files/...`) → `Res.getUri(...)` (bundled).
 *  - Bare absolute path → prepend `file://` (legacy fallback).
 */
@OptIn(ExperimentalResourceApi::class)
private fun String.asWallpaperModel(): String = when {
    startsWith("file:") || startsWith("content:") || startsWith("http") -> this
    startsWith("files/") -> Res.getUri(this)
    else -> "file://$this"
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = PomtomTheme.colors
    Column {
        Text(
            text = title,
            style = PomtomTheme.typography.titleSans,
            color = colors.ink,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp).semantics { heading() },
        )
        Column(
            modifier = Modifier.fillMaxWidth().softCard(),
            content = content,
        )
    }
}

@Composable
private fun Divider() {
    val colors = PomtomTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.ink3.copy(alpha = 0.20f)),
    )
}

@Composable
private fun DurationRow(label: String, value: String, onClick: () -> Unit) {
    val colors = PomtomTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = PomtomTheme.typography.bodyEmphasis,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = PomtomTheme.typography.label,
            color = colors.ink3,
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.ink3,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = PomtomTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = PomtomTheme.typography.bodyEmphasis,
                color = colors.ink,
            )
            if (description != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = PomtomTheme.typography.caption,
                    color = colors.ink3,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Toggle(checked)
    }
}

@Composable
private fun ThemeGrid(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppTheme.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { theme ->
                    ThemeCard(
                        theme = theme,
                        selected = theme == selected,
                        onClick = { onSelect(theme) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Text(
            text = "Auto is Ripe by day and Sundown when your phone is in dark mode.",
            style = PomtomTheme.typography.caption,
            color = PomtomTheme.colors.ink3,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun ThemeCard(
    theme: AppTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val parent = PomtomTheme.colors
    val swatch = theme.palette(systemDark = false)
    val borderColor = if (selected) parent.ink else parent.ink3.copy(alpha = 0.30f)
    val borderWidth by animateDpAsState(targetValue = if (selected) 2.dp else 1.dp, label = "theme-border")
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    if (theme == AppTheme.AUTO) listOf(RipePalette.bg0, RipePalette.bg0, SundownPalette.bg0)
                    else swatch.backdrop.ifEmpty { listOf(swatch.bg0, swatch.bg2) },
                ),
            )
            .border(width = borderWidth, color = borderColor, shape = RoundedCornerShape(14.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "${theme.label} theme" }
            .padding(14.dp),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(swatch.amber),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = theme.label,
                style = PomtomTheme.typography.titleSans,
                color = swatch.ink,
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(parent.ink),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = parent.surface,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DurationEditorSheet(
    field: DurationField,
    sessionConfig: SessionConfig,
    onDismiss: () -> Unit,
    onEvent: (SettingsUiEvent) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = PomtomTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.ink,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = field.title(),
                style = PomtomTheme.typography.titleSans,
                color = colors.ink,
            )
            Spacer(Modifier.height(16.dp))
            when (field) {
                DurationField.FOCUS -> SettingsViewModel.FocusOptions.forEach { d ->
                    OptionRow("${d.inWholeMinutes} min", d == sessionConfig.focus) {
                        onEvent(SettingsUiEvent.SetFocus(d))
                    }
                }
                DurationField.SHORT_BREAK -> SettingsViewModel.ShortBreakOptions.forEach { d ->
                    OptionRow("${d.inWholeMinutes} min", d == sessionConfig.shortBreak) {
                        onEvent(SettingsUiEvent.SetShortBreak(d))
                    }
                }
                DurationField.LONG_BREAK -> SettingsViewModel.LongBreakOptions.forEach { d ->
                    OptionRow("${d.inWholeMinutes} min", d == sessionConfig.longBreak) {
                        onEvent(SettingsUiEvent.SetLongBreak(d))
                    }
                }
                DurationField.CYCLES_BEFORE_LONG -> SettingsViewModel.CycleOptions.forEach { c ->
                    OptionRow("$c rounds", c == sessionConfig.cyclesBeforeLong) {
                        onEvent(SettingsUiEvent.SetCyclesBeforeLong(c))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Google Play requires the policy inside the app too. Keep it in step with privacy-policy.html. */
private const val PRIVACY_POLICY = """PomTom does not collect or share any personal data. It has no account, no ads, no analytics and no crash reporting, and it does not ask for internet access.

Your sessions, goals, stats, settings and any audio or wallpaper images you add are stored on your device. We cannot see them.

They stay there until you delete them, clear the app's data or uninstall it. If you have turned on your phone's own backup, it may include PomTom's data. That backup belongs to your account and is controlled in your phone's settings, not by us.

PomTom uses notifications to show the timer, exact alarms to alert you on time, and background audio to keep your focus sound playing.

PomTom is intended for users aged 13 and above.

Questions: kapilsharma130519@gmail.com

Last updated: December 23, 2026"""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivacySheet(onDismiss: () -> Unit) {
    val colors = PomtomTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.ink,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        ) {
            Text(
                text = "Privacy policy",
                style = PomtomTheme.typography.titleSans,
                color = colors.ink,
            )
            Spacer(Modifier.height(16.dp))
            Text(text = PRIVACY_POLICY, style = PomtomTheme.typography.body, color = colors.ink)
        }
    }
}

private fun DurationField.title(): String = when (this) {
    DurationField.FOCUS -> "Focus"
    DurationField.SHORT_BREAK -> "Short break"
    DurationField.LONG_BREAK -> "Long break"
    DurationField.CYCLES_BEFORE_LONG -> "Long break every"
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = PomtomTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) colors.amber.copy(alpha = 0.12f) else Color.Transparent,
            )
            .border(
                width = 1.dp,
                color = if (selected) colors.amber.copy(alpha = 0.6f) else colors.ink3.copy(alpha = 0.20f),
                shape = RoundedCornerShape(14.dp),
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = PomtomTheme.typography.bodyEmphasis,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.accentText,
                modifier = Modifier.size(18.dp),
            )
        }
    }
    Spacer(Modifier.height(8.dp))
}
