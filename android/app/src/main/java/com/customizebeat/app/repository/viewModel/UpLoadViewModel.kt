package com.customizebeat.app.repository.viewModel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.customizebeat.app.base.BaseViewModel
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.entity.UpLoadImgEntity
import com.customizebeat.app.repository.DataRepository
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.FileUtils
import com.customizebeat.app.utils.FileUtils.toInputStream
import com.kunminx.architecture.ui.callback.UnPeekLiveData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

class UpLoadViewModel : BaseViewModel() {
    private val repo by lazy { DataRepository() }
    val upLoadFileLiveData = UnPeekLiveData<UpLoadImgEntity>()
    val addMusicLiveData = UnPeekLiveData<Long>()

    fun uploadImages(uris: MutableList<Uri>, context: Context) {
        viewModelScope.launch {
            val fileList: MutableList<File> = mutableListOf()
            uris.forEach { uri ->
                try {
                    val file = File(context.cacheDir, "${System.currentTimeMillis()}.jpg")
                    val realInputStream = withContext(Dispatchers.IO) {
                        val inputStream = context.contentResolver.openInputStream(uri)
                        val bitmap = FileUtils.compressToTargetSize(
                            BitmapFactory.decodeStream(inputStream),
                            2048
                        )
                        bitmap.toInputStream()
                    }
                    realInputStream.use { it.copyTo(file.outputStream()) }
                    fileList.add(file)
                } catch (e: Exception) {

                }
            }
            if (fileList.isEmpty()) {
                AppToast.showToast("The image is incorrect, please try again")
                Constant.requestHappenErrorLiveData.postValue(true)
                return@launch
            }
            val parts = fileList.map {
                it.asRequestBody("image/*".toMediaType()).let { body ->
                    MultipartBody.Part.createFormData("files", it.name, body)
                }
            }
            val result = repo.uploadImages(parts.toMutableList())
            result?.data?.let {
                upLoadFileLiveData.postValue(it)
            }
        }
    }

    fun uploadPdf(uris: MutableList<Uri>, context: Context) {
        viewModelScope.launch {
            val fileList: MutableList<File> = mutableListOf()
            uris.forEach { uri ->
                val inputStream = context.contentResolver.openInputStream(uri)
                val file = File(context.cacheDir, "${System.currentTimeMillis()}.pdf")
                inputStream?.use { it.copyTo(file.outputStream()) }
                fileList.add(file)
            }

            val parts = fileList.map {
                it.asRequestBody("application/pdf".toMediaType()).let { body ->
                    MultipartBody.Part.createFormData("file", it.name, body)
                }
            }
            val result = repo.uploadPdf(parts.toMutableList())
            result?.data?.let {
                upLoadFileLiveData.postValue(it)
            }
        }
    }

    fun addMusic(name: String, musicList: MutableList<String>,accessType:Int,type:Int) {
        viewModelScope.launch {
            val result = repo.addMusic(name, musicList,accessType,type)
            result?.data?.let {
                addMusicLiveData.postValue(it)
            } ?: run {
                addMusicLiveData.postValue(-1L)
            }
        }
    }
}