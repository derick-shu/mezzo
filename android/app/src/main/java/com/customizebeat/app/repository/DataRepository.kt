package com.customizebeat.app.repository

import android.os.Build
import com.customizebeat.app.entity.BaseListResponse
import com.customizebeat.app.entity.BaseResponse
import com.customizebeat.app.entity.BeatPage
import com.customizebeat.app.entity.DetailEntity
import com.customizebeat.app.entity.LoginEntity
import com.customizebeat.app.entity.MusicScoreListEntity
import com.customizebeat.app.entity.UpLoadImgEntity
import com.customizebeat.app.entity.UserInfoEntity
import com.customizebeat.app.network.RetrofitManager
import com.customizebeat.app.network.ktx.httpCall
import com.customizebeat.app.network.service.ApiService
import com.customizebeat.app.utils.DeviceIdGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.ResponseBody


class DataRepository {
    private val apiService by lazy {
        RetrofitManager.createService(ApiService::class.java)
    }

    suspend fun login(): BaseResponse<LoginEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.login(
                    hashMapOf(
                        "deviceName" to Build.MODEL,
                        "code" to DeviceIdGenerator.generatePersistentId()
                    )
                )
            }
        }

    suspend fun musicPage(pageNum: Int): BaseListResponse<MusicScoreListEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.musicPage(
                    hashMapOf(
                        "pageNum" to pageNum,
                        "pageSize" to 20,
                        "type" to 0
                    )
                )
            }
        }

    suspend fun uploadImages(part: MutableList<MultipartBody.Part>): BaseResponse<UpLoadImgEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.uploadImages(
                    images = part
                )
            }
        }

    suspend fun uploadPdf(part: MutableList<MultipartBody.Part>): BaseResponse<UpLoadImgEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.uploadPdf(
                    images = part
                )
            }
        }

    suspend fun addMusic(
        name: String,
        musicList: MutableList<String>,
        accessType: Int,
        type: Int
    ): BaseResponse<Long>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.addMusic(
                    hashMapOf(
                        "name" to name,
                        "pageList" to musicList,
                        "accessType" to accessType,
                        "type" to type
                    )
                )
            }
        }

    suspend fun worksPage(pageNum: Int): BaseListResponse<MusicScoreListEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.worksPage(
                    hashMapOf(
                        "pageNum" to pageNum,
                        "pageSize" to 20
                    )
                )
            }
        }

    suspend fun addCollect(id: Long): BaseResponse<String>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.addCollect(id)
            }
        }

    suspend fun cancelCollect(id: Long): BaseResponse<String>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.cancelCollect(id)
            }
        }

    suspend fun userProfile(): BaseResponse<UserInfoEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.userProfile()
            }
        }

    suspend fun setNickname(name: String): BaseResponse<String>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.setNickname(
                    hashMapOf(
                        "nickname" to name
                    )
                )
            }
        }

    suspend fun collectPage(pageNum: Int): BaseListResponse<MusicScoreListEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.collectPage(
                    hashMapOf(
                        "pageNum" to pageNum,
                        "pageSize" to 20
                    )
                )
            }
        }

    suspend fun reworksPage(pageNum: Int): BaseListResponse<MusicScoreListEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.reworksPage(
                    hashMapOf(
                        "pageNum" to pageNum,
                        "pageSize" to 20
                    )
                )
            }
        }

    suspend fun getDetail(detail: Long): BaseResponse<DetailEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.detail(detail)
            }
        }

    suspend fun modifyDetail(
        detail: Long,
        name: String,
        beatPage: MutableList<BeatPage>
    ): BaseResponse<String>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.modifyDetail(
                    hashMapOf(
                        "id" to detail,
                        "name" to name,
                        "beatPage" to beatPage
                    )
                )
            }
        }

    suspend fun rework(detail: Long): BaseResponse<String>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.rework(detail)
            }
        }

    suspend fun reparse(detail: Long): BaseResponse<String>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.reparse(detail)
            }
        }

    suspend fun searchMusicPage(
        pageNum: Int,
        type: Int,
        keywork: String
    ): BaseListResponse<MusicScoreListEntity>? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.musicPage(
                    hashMapOf(
                        "pageNum" to pageNum,
                        "pageSize" to 20,
                        "type" to type,
                        "keywork" to keywork
                    )
                )
            }
        }

    suspend fun downloadImage(url: String): ResponseBody? =
        withContext(Dispatchers.IO) {
            httpCall {
                apiService.downloadImage(url)
            }
        }
}
