package com.customizebeat.app.utils

import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.coroutineScope
import com.blankj.utilcode.util.ActivityUtils
import com.customizebeat.app.repository.DataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object FileLoadUtil {
    private val repo by lazy { DataRepository() }

    fun downloadImages(urls: List<String>) {
        AppToast.showToast("Start downloading...")
        ProcessLifecycleOwner.get().lifecycle.coroutineScope.launch(Dispatchers.IO) {
            val total = urls.size
            urls.forEachIndexed { index, url ->
                try {
                    val response = repo.downloadImage(url)
                    response?.let {
                        response.byteStream().use { stream ->
                            val bytes = stream.readBytes()
                            ImageSaver.saveImageToGallery(
                                ActivityUtils.getTopActivity(),
                                "img_${System.currentTimeMillis()}",
                                bytes
                            )
                        }
                        if ((index + 1) * 100 / total == 100) {
                            AppToast.showToast("The picture has been downloaded successfully")
                        }
                        //_downloadState.postValue(DownloadState.Progress())
                    } ?: kotlin.run {
                        AppToast.showToast("Download failed")
                        //_downloadState.postValue(DownloadState.Error("Unknown error"))
                    }
                } catch (e: Exception) {
                    AppToast.showToast("Download failed")
                    //_downloadState.postValue(DownloadState.Error(e.message ?: "Unknown error"))
                    return@launch
                }
            }
        }
    }

    sealed class DownloadState {
        object Idle : DownloadState()
        data class Progress(val percent: Int) : DownloadState()
        object Success : DownloadState()
        data class Error(val message: String) : DownloadState()
    }
}