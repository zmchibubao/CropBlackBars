package com.example.myapplication

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageProcessor {

    // 返回成功处理且原图不是纯黑的 uri 列表
    suspend fun processImages(context: Context, uris: List<Uri>): List<Uri> {
        val processedUris = mutableListOf<Uri>()
        // 核心修复：为了让照片在相册（通常按时间倒序排列）中顺序跟勾选顺序一致，
        // 我们需要让【先勾选】的照片拥有【更晚】的时间戳。
        // 所以我们【倒着】遍历用户勾选的列表，每处理一张，时间戳稍微增加一点。
        val baseTimestamp = System.currentTimeMillis()
        
        withContext(Dispatchers.IO) {
            // uris 顺序是：[选的第一张, 选的第二张, ...]
            // 我们希望相册显示顺序也是：选的第一张 (最上), 选的第二张 (次之), ...
            // 因为相册一般是 DATE_ADDED DESC，所以“选的第一张”需要最大的时间戳。
            
            for (i in uris.indices.reversed()) {
                val uri = uris[i]
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val originalBitmap = BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()

                    if (originalBitmap != null) {
                        val croppedBitmap = cropBlackBars(originalBitmap)
                        if (croppedBitmap != originalBitmap) {
                            // 给先选的图分配更大的 index 偏移，使其时间戳更晚，从而在相册排在前面
                            val fileName = "Cropped_${baseTimestamp + i}.png"
                            saveBitmapToGallery(context, croppedBitmap, fileName)
                            processedUris.add(uri)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
        // 返回的 list 顺序不影响删除逻辑，只要包含所有需要删除的 uri 即可
        return processedUris
    }

    private fun cropBlackBars(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        var top = 0
        var bottom = height - 1

        // 提高容错和检测精度
        // threshold 略微调高，应对视频压缩产生的脏色
        val threshold = 20 
        
        // 核心优化：不再只抽样检查一行，而是检查整行的中段，避免边缘 UI 干扰
        // 同时减小步长，提高检测精度

        // 从上往下扫描
        for (y in 0 until height / 2) {
            if (!isRowBlack(bitmap, y, width, threshold)) {
                top = y
                break
            }
        }

        // 从下往上扫描
        for (y in height - 1 downTo height / 2) {
            if (!isRowBlack(bitmap, y, width, threshold)) {
                bottom = y
                break
            }
        }

        // 如果裁切范围过小（小于 5 像素），可能只是噪点，不处理
        if (top <= 5 && bottom >= height - 6) return bitmap 

        val newHeight = bottom - top + 1
        if (newHeight <= 0 || newHeight >= height) return bitmap

        return Bitmap.createBitmap(bitmap, 0, top, width, newHeight)
    }

    // 判断某一行是否全是黑色
    private fun isRowBlack(bitmap: Bitmap, y: Int, width: Int, threshold: Int): Boolean {
        // 优化：主要检查中间 80% 的区域，忽略左右两侧可能存在的微小干扰（如全面屏手势条提示）
        val startX = (width * 0.1).toInt()
        val endX = (width * 0.9).toInt()
        
        // 步长缩小到 5，提高精度
        for (x in startX until endX step 5) {
            val pixel = bitmap.getPixel(x, y)
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            
            // 只要有一个像素超过阈值，就认为这一行不是黑边
            if (r > threshold || g > threshold || b > threshold) {
                return false
            }
        }
        return true
    }

    // 保存到系统相册的 AutoCrop 文件夹
    private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/AutoCrop")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)

        uri?.let {
            context.contentResolver.openOutputStream(it).use { out ->
                if (out != null) {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
        }
    }
}
