package com.music.thrynx.ui.tv.screens

import android.Manifest
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.thrynx.data.LocalVideo
import com.music.thrynx.data.LocalVideoRepository
import com.music.thrynx.ui.tv.components.TvActivityIndicator
import com.music.thrynx.ui.tv.components.TvButton
import com.music.thrynx.ui.tv.components.TvChromePinned
import com.music.thrynx.ui.tv.components.TvEmptyState
import com.music.thrynx.ui.tv.components.TvListRow
import com.music.thrynx.ui.tv.components.tvClick
import com.music.thrynx.ui.tv.components.tvLift
import com.music.thrynx.ui.tv.theme.TvDimensions
import com.music.thrynx.ui.tv.theme.TvGlass
import com.music.thrynx.ui.tv.theme.TvType
import kotlinx.coroutines.launch

/**
 * Android TV Local Videos browser: supports device storage and mounted USB drives,
 * organized by All Videos and Folders, and launches the fullscreen video player.
 */
@Composable
fun TvVideosScreen(
    onPlayVideo: (List<LocalVideo>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    TvChromePinned()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember { mutableStateOf(LocalVideoRepository.hasVideoPermission(context)) }
    var videos by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }
    var folders by remember { mutableStateOf<Map<String, List<LocalVideo>>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var selectedFolder by rememberSaveable { mutableStateOf<String?>(null) }

    val permissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { perms ->
        val granted = perms.values.any { it } || LocalVideoRepository.hasVideoPermission(context)
        hasPermission = granted
        if (granted) {
            refreshTrigger++
        }
    }

    LaunchedEffect(hasPermission, refreshTrigger) {
        if (hasPermission) {
            isLoading = true
            val loaded = LocalVideoRepository.queryVideos(context)
            videos = loaded
            folders = loaded.groupBy { it.folderName }
            if (selectedFolder != null && selectedFolder !in folders) {
                selectedFolder = null
            }
            isLoading = false
        } else {
            isLoading = false
        }
    }

    val displayedVideos = if (selectedFolder == null) {
        videos
    } else {
        folders[selectedFolder].orEmpty()
    }
    val folderNames = remember(folders) { folders.keys.sorted() }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(top = TvDimensions.ContentTop),
    ) {
        LazyColumn(
            modifier = Modifier
                .width(240.dp)
                .fillMaxHeight(),
            contentPadding = PaddingValues(
                start = TvDimensions.SafeMarginHorizontal - 10.dp,
                end = 6.dp,
                bottom = 32.dp,
                top = 5.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            item(key = "all_videos") {
                TvListRow(
                    title = "All Videos",
                    value = if (videos.isNotEmpty()) "${videos.size}" else null,
                    leadingIcon = Icons.Rounded.VideoLibrary,
                    resting = if (selectedFolder == null) Color.White.copy(alpha = 0.12f) else Color.Transparent,
                    onFocused = { selectedFolder = null },
                    onClick = { selectedFolder = null },
                )
            }

            items(folderNames, key = { "folder:$it" }) { folder ->
                val count = folders[folder]?.size ?: 0
                TvListRow(
                    title = folder,
                    value = "$count",
                    leadingIcon = Icons.Rounded.Folder,
                    resting = if (selectedFolder == folder) Color.White.copy(alpha = 0.12f) else Color.Transparent,
                    onFocused = { selectedFolder = folder },
                    onClick = { selectedFolder = folder },
                )
            }

            item(key = "rescan") {
                TvListRow(
                    title = "Rescan Storage",
                    leadingIcon = Icons.Rounded.Refresh,
                    resting = Color.Transparent,
                    onClick = {
                        if (!hasPermission) {
                            permissionLauncher.launch(permissions)
                        } else {
                            scope.launch { refreshTrigger++ }
                        }
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            TvVideosGridPane(
                hasPermission = hasPermission,
                isLoading = isLoading,
                videos = displayedVideos,
                onRequestPermission = { permissionLauncher.launch(permissions) },
                onRescan = { refreshTrigger++ },
                onPlayVideo = onPlayVideo,
            )
        }
    }
}

@Composable
fun TvLocalVideosPane(
    onPlayVideo: (List<LocalVideo>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(LocalVideoRepository.hasVideoPermission(context)) }
    var videos by remember { mutableStateOf<List<LocalVideo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    val permissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { perms ->
        val granted = perms.values.any { it } || LocalVideoRepository.hasVideoPermission(context)
        hasPermission = granted
        if (granted) refreshTrigger++
    }

    LaunchedEffect(hasPermission, refreshTrigger) {
        if (hasPermission) {
            isLoading = true
            videos = LocalVideoRepository.queryVideos(context)
            isLoading = false
        } else {
            isLoading = false
        }
    }

    TvVideosGridPane(
        hasPermission = hasPermission,
        isLoading = isLoading,
        videos = videos,
        onRequestPermission = { permissionLauncher.launch(permissions) },
        onRescan = { refreshTrigger++ },
        onPlayVideo = onPlayVideo,
        modifier = modifier,
    )
}

@Composable
private fun TvVideosGridPane(
    hasPermission: Boolean,
    isLoading: Boolean,
    videos: List<LocalVideo>,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onPlayVideo: (List<LocalVideo>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        !hasPermission -> {
            TvEmptyState(
                title = "Allow Access to Videos",
                message = "Thrynx needs permission to read video files on this TV and connected USB drives.",
                action = { TvButton(text = "Allow Access", isPrimary = true, onClick = onRequestPermission) },
                modifier = modifier,
            )
        }
        isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TvActivityIndicator()
            }
        }
        videos.isEmpty() -> {
            TvEmptyState(
                title = "No Videos Found",
                message = "No videos were found on internal storage or connected USB drives.",
                action = { TvButton(text = "Rescan", onClick = onRescan) },
                modifier = modifier,
            )
        }
        else -> {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(210.dp),
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = TvDimensions.SafeMarginHorizontal,
                    top = 10.dp,
                    bottom = 38.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(TvDimensions.CardSpacing),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                itemsIndexed(videos, key = { idx, video -> "${video.id}:${video.path}#$idx" }) { index, video ->
                    TvVideoCard(
                        video = video,
                        onClick = { onPlayVideo(videos, index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TvVideoCard(
    video: LocalVideo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var thumbnail by remember(video.id) {
        mutableStateOf<Bitmap?>(LocalVideoRepository.getCachedThumbnail(video.id))
    }

    LaunchedEffect(video.id) {
        if (thumbnail == null) {
            thumbnail = LocalVideoRepository.loadThumbnail(context, video)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .tvLift(interaction, RoundedCornerShape(12.dp), focusedScale = 1.06f, elevation = 14.dp)
                .tvClick(interaction, onClick = onClick)
                .background(Color(0xFF1E1F24)),
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail!!.asImageBitmap(),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF282A32), Color(0xFF17181C)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(38.dp),
                    )
                }
            }

            if (focused) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            if (video.resolutionLabel.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = video.resolutionLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (video.durationMs > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = video.formattedDuration,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = video.title,
            style = TvType.CardTitle,
            color = if (focused) TvGlass.TextPrimary else TvGlass.TextPrimary.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${video.folderName} • ${video.formattedSize}",
            style = TvType.Caption,
            color = TvGlass.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
