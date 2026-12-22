package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FileCategory
import com.example.data.ProjectFile
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ConsoleBg
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.HeaderSurface
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFont
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FilesScreen(
    files: List<ProjectFile>,
    searchQuery: String,
    selectedFile: ProjectFile?,
    selectedContent: String,
    isLoadingContent: Boolean,
    formatSize: (Long) -> String,
    onSearchChange: (String) -> Unit,
    onSelectFile: (ProjectFile) -> Unit,
    onCloseFile: () -> Unit,
    onCopyContent: (ProjectFile, String) -> Unit,
    onShareContent: (ProjectFile, String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler {
        if (selectedFile != null) {
            onCloseFile()
        } else {
            onBack()
        }
    }

    var activeCategory by remember { mutableStateOf<FileCategory?>(null) }

    val filtered = remember(files, searchQuery, activeCategory) {
        files.filter { file ->
            val matchCat = activeCategory == null || file.category == activeCategory
            val matchQuery = searchQuery.isBlank() ||
                file.name.contains(searchQuery, ignoreCase = true) ||
                file.summary.contains(searchQuery, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Bar
        Surface(
            color = HeaderSurface,
            border = BorderStroke(
                1.dp,
                Brush.horizontalGradient(listOf(NeonEmerald.copy(0.6f), NeonCyan.copy(0.6f))),
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { if (selectedFile != null) onCloseFile() else onBack() },
                    modifier = Modifier.testTag("files_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = NeonCyan,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedFile?.name ?: stringResource(R.string.files_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = if (selectedFile != null) JetBrainsMonoFont else SpaceGroteskFont,
                            letterSpacing = if (selectedFile != null) 0.2.sp else 1.sp,
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (selectedFile != null) {
                            "${selectedFile.category.label} • ${selectedFile.lineCount} lines • ${formatSize(selectedFile.sizeBytes)}"
                        } else {
                            "${filtered.size} of ${files.size} encrypted vault files"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }

                if (selectedFile != null) {
                    IconButton(
                        onClick = { onCopyContent(selectedFile, selectedContent) },
                        modifier = Modifier.testTag("file_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_file),
                            tint = NeonCyan,
                        )
                    }
                    IconButton(
                        onClick = { onShareContent(selectedFile, selectedContent) },
                        modifier = Modifier.testTag("file_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.cd_share_file),
                            tint = NeonEmerald,
                        )
                    }
                }
            }
        }

        if (selectedFile != null) {
            FileCodeViewer(
                content = selectedContent,
                isLoading = isLoadingContent,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 10.dp)
                    .padding(bottom = 10.dp),
            )
        } else {
            // Search box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, HairlineDivider),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.files_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                            cursorBrush = SolidColor(NeonEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .testTag("files_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Category filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CategoryFilterChip(
                    label = "All",
                    selected = activeCategory == null,
                    accent = NeonCyan,
                    onClick = { activeCategory = null },
                )
                FileCategory.entries.filter { it != FileCategory.ALL }.forEach { cat ->
                    CategoryFilterChip(
                        label = cat.label,
                        selected = activeCategory == cat,
                        accent = categoryColor(cat),
                        onClick = { activeCategory = if (activeCategory == cat) null else cat },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.name }) { file ->
                    FileRowCard(
                        file = file,
                        sizeText = formatSize(file.sizeBytes),
                        onClick = { onSelectFile(file) },
                    )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = CardSurface,
            labelColor = TextSecondary,
            selectedContainerColor = accent.copy(alpha = 0.16f),
            selectedLabelColor = accent,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = HairlineDivider,
            selectedBorderColor = accent.copy(alpha = 0.7f),
        ),
    )
}

@Composable
private fun FileRowCard(
    file: ProjectFile,
    sizeText: String,
    onClick: () -> Unit,
) {
    val accent = categoryColor(file.category)
    val icon = when (file.category) {
        FileCategory.PYTHON -> Icons.Outlined.Code
        FileCategory.PROTO -> Icons.Outlined.Description
        FileCategory.HTML -> Icons.Outlined.Language
        FileCategory.DATA, FileCategory.ALL -> Icons.Outlined.Settings
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, HairlineDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("file_card_${file.name}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = file.summary,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = file.category.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$sizeText",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                    color = TextMuted,
                )
            }
        }
    }
}

@Composable
private fun FileCodeViewer(
    content: String,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val lines = remember(content) { content.lines() }
    val hScroll = rememberScrollState()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ConsoleBg,
        border = BorderStroke(1.dp, HairlineDivider),
        modifier = modifier,
    ) {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonCyan)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(hScroll),
                contentPadding = PaddingValues(12.dp),
            ) {
                items(lines.size) { index ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = String.format("%4d ", index + 1),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 11.sp,
                                lineHeight = 17.sp,
                            ),
                            color = TextMuted,
                        )
                        Text(
                            text = lines[index],
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                            ),
                            color = TextPrimary.copy(alpha = 0.92f),
                        )
                    }
                    if (index == 0 && lines.size > 1) {
                        HorizontalDivider(color = Color.Transparent, modifier = Modifier.height(1.dp))
                    }
                }
            }
        }
    }
}

private fun categoryColor(cat: FileCategory): Color = when (cat) {
    FileCategory.PYTHON -> NeonEmerald
    FileCategory.PROTO -> NeonViolet
    FileCategory.HTML -> NeonCyan
    FileCategory.DATA, FileCategory.ALL -> NeonAmber
}
