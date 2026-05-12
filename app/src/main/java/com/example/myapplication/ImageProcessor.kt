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
        withContext(Dispatchers.IO) {
            for (uri in uris) {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val originalBitmap = BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()

                    if (originalBitmap != null) {
                        val croppedBitmap = cropBlackBars(originalBitmap)
                        // 如果检测到黑边，则保存裁切后的图片
                        if (croppedBitmap != originalBitmap) {
                            saveBitmapToGallery(context, croppedBitmap, "Cropped_${System.currentTimeMillis()}.png")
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

        // 容错值，避免视频截图中黑边由于压缩导致的噪点(非绝对纯黑)
        val threshold = 15 

        // 从上往下扫描，找到第一行非黑色的行
        for (y in 0 until height) {
            if (!isRowBlack(bitmap, y, width, threshold)) {
                top = y
                break
            }
        }

        // 从下往上扫描，找到最后一行非黑色的行
        for (y in height - 1 downTo top) {
            if (!isRowBlack(bitmap, y, width, threshold)) {
                bottom = y
                break
            }
        }

        // 如果没有找到需要裁切的黑边，直接返回原图
        if (top == 0 && bottom == height - 1) return bitmap 

        val newHeight = bottom - top + 1
        return Bitmap.createBitmap(bitmap, 0, top, width, newHeight)
    }

    // 判断某一行是否全是黑色
    private fun isRowBlack(bitmap: Bitmap, y: Int, width: Int, threshold: Int): Boolean {
        // 使用步长为20进行抽样检查，极大提高裁切计算速度
        for (x in 0 until width step 20) {
            val pixel = bitmap.getPixel(x, y)
            val r = android.graphics.Color.red(pixel)
            val g = android.graphics.Color.green(pixel)
            val b = android.graphics.Color.blue(pixel)
            // 如果RGB任意一个通道大于容错值，说明这一行包含内容，不是黑边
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
