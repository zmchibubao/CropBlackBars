package com.example.myapplication

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.myapplication.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AutoCropTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen()
                }
            }
        }
    }
}

// 根据触摸坐标找到网格中对应的 item index
fun resolveItemIndex(
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    position: Offset
): Int? {
    for (item in gridState.layoutInfo.visibleItemsInfo) {
        val left = item.offset.x.toFloat()
        val top = item.offset.y.toFloat()
        val right = left + item.size.width
        val bottom = top + item.size.height
        if (position.x in left..right && position.y in top..bottom) {
            return item.index
        }
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var allImages by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var selectedImageUris by remember { mutableStateOf<List<android.net.Uri>>(emptyList()) }
    var isProcessing by remember { mutableStateOf(false) }
    var showGallery by remember { mutableStateOf(false) }
    var deleteOriginal by remember { mutableStateOf(true) }

    // 拖拽选择相关状态
    val gridState = rememberLazyGridState()
    var isDragSelecting by remember { mutableStateOf(false) }
    var dragStartIdx by remember { mutableIntStateOf(-1) }
    var dragEndIdx by remember { mutableIntStateOf(-1) }
    var autoScrollSpeed by remember { mutableFloatStateOf(0f) }

    // 拖拽过程中实时计算被框选的 index 范围
    val dragSelectedIndices by remember {
        derivedStateOf {
            if (dragStartIdx >= 0 && dragEndIdx >= 0) {
                val min = minOf(dragStartIdx, dragEndIdx)
                val max = maxOf(dragStartIdx, dragEndIdx)
                (min..max).toSet()
            } else emptySet()
        }
    }

    // 判断某个 uri 当前是否处于选中状态（包含点击选中 + 拖拽选中）
    fun isItemSelected(uri: android.net.Uri, index: Int): Boolean {
        return selectedImageUris.contains(uri) ||
                (isDragSelecting && dragSelectedIndices.contains(index))
    }

    // 自动滚动：手指拖到网格上下边缘时持续滚动
    LaunchedEffect(autoScrollSpeed) {
        if (autoScrollSpeed != 0f) {
            while (true) {
                gridState.scrollBy(autoScrollSpeed)
                delay(10)
            }
        }
    }

    // 权限请求 Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.entries.all { it.value }
        if (granted) {
            coroutineScope.launch {
                allImages = fetchAllImages(context)
                showGallery = true
            }
        } else {
            Toast.makeText(context, "需要存储权限才能读取照片哦", Toast.LENGTH_SHORT).show()
        }
    }

    // 删除请求 Launcher (Android 11+)
    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            Toast.makeText(context, "🎉 原图已删除！", Toast.LENGTH_SHORT).show()
            coroutineScope.launch {
                allImages = fetchAllImages(context)
                selectedImageUris = emptyList()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "✨ 再见黑边",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AnimePink
                    )
                },
                actions = {
                    IconButton(onClick = {
                        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES)
                        } else {
                            arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        permissionLauncher.launch(permissions)
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = AnimePink)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                ),
                modifier = Modifier.shadow(4.dp)
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = selectedImageUris.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .shadow(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    tonalElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "已选 ${selectedImageUris.size} 张",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = deleteOriginal,
                                    onCheckedChange = { deleteOriginal = it },
                                    colors = CheckboxDefaults.colors(checkedColor = AnimeBlue),
                                    modifier = Modifier.size(24.dp)
                                )
                                Text("完成后删除", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    isProcessing = true
                                    // 确保处理顺序是选中的顺序
                                    val urisToProcess = selectedImageUris.toList()
                                    val processedUris = ImageProcessor.processImages(context, urisToProcess)
                                    isProcessing = false

                                    if (deleteOriginal && processedUris.isNotEmpty()) {
                                        try {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                                val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, processedUris)
                                                deleteLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                                            } else {
                                                for (uri in processedUris) {
                                                    context.contentResolver.delete(uri, null, null)
                                                }
                                                Toast.makeText(context, "🎉 处理并删除完成！", Toast.LENGTH_SHORT).show()
                                                allImages = fetchAllImages(context)
                                                selectedImageUris = emptyList()
                                            }
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                            Toast.makeText(context, "删除原图失败", Toast.LENGTH_SHORT).show()
                                            selectedImageUris = emptyList()
                                        }
                                    } else {
                                        Toast.makeText(context, "🎉 处理完成！", Toast.LENGTH_SHORT).show()
                                        selectedImageUris = emptyList()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AnimeBlue),
                            modifier = Modifier.height(48.dp),
                            enabled = !isProcessing
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                            } else {
                                Text("开始处理", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.8f)
                        )
                    )
                )
        ) {
            if (showGallery && allImages.isNotEmpty()) {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(4), // 减少列数，让图片更大一点，更有质感
                    userScrollEnabled = !isDragSelecting,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp)
                        .pointerInput(allImages) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    val idx = resolveItemIndex(gridState, offset)
                                    if (idx != null && idx < allImages.size) {
                                        isDragSelecting = true
                                        dragStartIdx = idx
                                        dragEndIdx = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val idx = resolveItemIndex(gridState, change.position)
                                    if (idx != null && idx < allImages.size && idx != dragEndIdx) {
                                        dragEndIdx = idx
                                    }
                                    val viewportH = gridState.layoutInfo.viewportSize.height
                                    val y = change.position.y
                                    val edgeZone = 120f
                                    autoScrollSpeed = when {
                                        y < edgeZone -> -((edgeZone - y) / edgeZone * 20f)
                                        y > viewportH - edgeZone -> ((y - (viewportH - edgeZone)) / edgeZone * 20f)
                                        else -> 0f
                                    }
                                },
                                onDragEnd = {
                                    val newUris = dragSelectedIndices
                                        .mapNotNull { allImages.getOrNull(it) }
                                        .filter { it !in selectedImageUris }
                                    selectedImageUris = selectedImageUris + newUris
                                    isDragSelecting = false
                                    autoScrollSpeed = 0f
                                    dragStartIdx = -1
                                    dragEndIdx = -1
                                },
                                onDragCancel = {
                                    isDragSelecting = false
                                    autoScrollSpeed = 0f
                                    dragStartIdx = -1
                                    dragEndIdx = -1
                                }
                            )
                        },
                    contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp), // 底部留白，防止被操作栏挡住
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allImages.size) { index ->
                        val uri = allImages[index]
                        val isSelected = isItemSelected(uri, index)
                        val scale by animateFloatAsState(if (isSelected) 0.92f else 1f)

                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .scale(scale)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.LightGray.copy(alpha = 0.3f))
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) AnimeBlue else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (!isDragSelecting) {
                                        selectedImageUris = if (selectedImageUris.contains(uri)) {
                                            selectedImageUris - uri
                                        } else {
                                            selectedImageUris + uri
                                        }
                                    }
                                }
                        ) {
                            Image(
                                painter = rememberAsyncImagePainter(uri),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut() + scaleOut(),
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(20.dp)
                                        .background(AnimeBlue, CircleShape)
                                        .padding(3.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        modifier = Modifier.size(80.dp),
                        tint = Color.LightGray
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (!showGallery) "点击上方刷新按钮获取图片" else "相册空空如也~\n请确认手机里有图片哦",
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        lineHeight = 24.sp,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

// 扫描本机所有图片的工具方法
suspend fun fetchAllImages(context: android.content.Context): List<android.net.Uri> {
    return withContext(Dispatchers.IO) {
        val uris = mutableListOf<android.net.Uri>()
        val projection = arrayOf(
            android.provider.MediaStore.Images.Media._ID,
            android.provider.MediaStore.Images.Media.DATE_ADDED
        )
        // 按时间倒序排序
        val sortOrder = "${android.provider.MediaStore.Images.Media.DATE_ADDED} DESC"

        context.contentResolver.query(
            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Images.Media._ID)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val uri = android.content.ContentUris.withAppendedId(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                uris.add(uri)
            }
        }
        uris
    }
}