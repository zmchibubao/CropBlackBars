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
        // 按照用户选择的顺序，给文件名加上序号前缀，确保相册排序不乱
        val baseTimestamp = System.currentTimeMillis()
        
        withContext(Dispatchers.IO) {
            // 倒序处理，这样保存到相册时，最后处理的（用户最先选的）会在最上面
            for ((index, uri) in uris.withIndex()) {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val originalBitmap = BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()

                    if (originalBitmap != null) {
                        val croppedBitmap = cropBlackBars(originalBitmap)
                        // 如果检测到黑边，则保存裁切后的图片
                        if (croppedBitmap != originalBitmap) {
                            // 使用 baseTimestamp + index 确保时间戳严格递增，防止保存顺序被打乱
                            // 使用 PNG 格式以保证裁剪精度
                            val fileName = "Cropped_${baseTimestamp + index}.png"
                            saveBitmapToGallery(context, croppedBitmap, fileName)
                            processedUris.add(uri)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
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
