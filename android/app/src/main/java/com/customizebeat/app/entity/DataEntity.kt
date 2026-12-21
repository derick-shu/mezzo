package com.customizebeat.app.entity

import androidx.annotation.Keep

@Keep
data class BaseResponse<T>(
    val code: Int,
    val msg: String,
    val traceId: String,
    val data: T?
)

@Keep
data class BaseListResponse<T>(
    val code: Int,
    val total: Int,
    val msg: String,
    val traceId: String,
    val rows: T?
)

@Keep
data class LoginEntity(
    val token: String,
    val loginIp: String
)

class UpLoadImgEntity : ArrayList<UpLoadImgEntityItem>()

data class UpLoadImgEntityItem(
    val filePath: String,
    val fileUrl: String,
    val newFileName: String,
    val originalFilename: String
)
@Keep
class MusicScoreListEntity : ArrayList<WorkUploadEntityItem>()

@Keep
data class WorkUploadEntityItem(
    val cover: String,
    val authorName: String,
    val createTime: Long,
    val id: Long,
    val name: String,
    val owner: Boolean,
    val collectible: Boolean,
    var collected: Boolean,
    val status: Int,
    val accessType: Int
)

@Keep
data class UserInfoEntity(
    val collectCount: Int,
    val createTime: Long,
    val nickname: String,
    val reworksCount: Int,
    val worksCount: Int
)

data class DetailEntity(
    val beatPage: MutableList<BeatPage>,
    val createTime: Long,
    val name: String,
    val pagePath: List<String>,
    val sourceId: Any,
    val sourceModified: Boolean,
    val status: Int,
    val updateTime: Long
)

data class BeatPage(
    var beatList: MutableList<Beat>,
    val page: Int
)

data class Beat(
    var beat: Int,
    var beatAccents: MutableList<Int>,
    var bpm: Int,
    val createTime: Long,
    var loops: Int,
    var note: Int,
    var sort: Int,
    val updateTime: Long,
    var select: Boolean,
    var canEditor: Boolean,
    var isPlaying: Boolean
)