package com.customizebeat.app.network.service

import com.customizebeat.app.entity.BaseListResponse
import com.customizebeat.app.entity.BaseResponse
import com.customizebeat.app.entity.DetailEntity
import com.customizebeat.app.entity.LoginEntity
import com.customizebeat.app.entity.MusicScoreListEntity
import com.customizebeat.app.entity.UpLoadImgEntity
import com.customizebeat.app.entity.UserInfoEntity
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.QueryMap
import retrofit2.http.Streaming
import retrofit2.http.Url


interface ApiService {

    /**
     * Login
     */
    @POST("login/device/code")
    suspend fun login(
        @Body map: HashMap<String, String>
    ): BaseResponse<LoginEntity>

    /**
     * Scores
     */
    @GET("music/page")
    suspend fun musicPage(
        @QueryMap map: HashMap<String, Any>
    ): BaseListResponse<MusicScoreListEntity>

    @Multipart
    @POST("upload/image/files")
    suspend fun uploadImages(
        @Part images: MutableList<MultipartBody.Part>
    ): BaseResponse<UpLoadImgEntity>

    @Multipart
    @POST("upload/pdf/file")
    suspend fun uploadPdf(
        @Part images: MutableList<MultipartBody.Part>
    ): BaseResponse<UpLoadImgEntity>

    @POST("music")
    suspend fun addMusic(
        @Body map: HashMap<String, Any>
    ): BaseResponse<Long>

    /**
     * Paginated uploaded works
     */
    @GET("user/works/page")
    suspend fun worksPage(
        @QueryMap map: HashMap<String, Int>
    ): BaseListResponse<MusicScoreListEntity>

    /**
     * Favorite
     */
    @POST("music/collect/{id}")
    suspend fun addCollect(
        @Path("id") userId: Long
    ): BaseResponse<String>

    /**
     * Unfavorite
     */
    @DELETE("music/collect/{id}")
    suspend fun cancelCollect(
        @Path("id") userId: Long
    ): BaseResponse<String>

    @GET("user/profile")
    suspend fun userProfile(): BaseResponse<UserInfoEntity>

    @PUT("user/nickname")
    suspend fun setNickname(
        @Body map: HashMap<String, String>
    ): BaseResponse<String>

    @GET("user/collect/page")
    suspend fun collectPage(
        @QueryMap map: HashMap<String, Int>
    ): BaseListResponse<MusicScoreListEntity>

    @GET("user/reworks/page")
    suspend fun reworksPage(
        @QueryMap map: HashMap<String, Int>
    ): BaseListResponse<MusicScoreListEntity>

    @GET("music/{id}")
    suspend fun detail(
        @Path("id") userId: Long
    ): BaseResponse<DetailEntity>

    @PUT("music")
    suspend fun modifyDetail(
        @Body map: HashMap<String, Any>
    ): BaseResponse<String>

    @POST("music/rework/{id}")
    suspend fun rework(
        @Path("id") userId: Long
    ): BaseResponse<String>

    @PUT("music/reparse/{id}")
    suspend fun reparse(
        @Path("id") userId: Long
    ): BaseResponse<String>

    @GET("music/page")
    suspend fun searchMusicPage(
        @QueryMap map: HashMap<String, Any>
    ): BaseListResponse<MusicScoreListEntity>

    @Streaming
    @GET
    suspend fun downloadImage(@Url fileUrl: String): ResponseBody
}