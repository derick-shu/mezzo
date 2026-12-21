package com.customizebeat.app.repository.viewModel

import androidx.lifecycle.viewModelScope
import com.customizebeat.app.base.BaseViewModel
import com.customizebeat.app.entity.MusicScoreListEntity
import com.customizebeat.app.entity.UserInfoEntity
import com.customizebeat.app.repository.DataRepository
import com.kunminx.architecture.ui.callback.UnPeekLiveData
import kotlinx.coroutines.launch

class MineViewModel : BaseViewModel() {
    private val repo by lazy { DataRepository() }
    val myUploadLiveData = UnPeekLiveData<MusicScoreListEntity>()
    val myCollectionLiveData = UnPeekLiveData<MusicScoreListEntity>()
    val myReworkLiveData = UnPeekLiveData<MusicScoreListEntity>()
    val userProfileLiveData = UnPeekLiveData<UserInfoEntity?>()
    val modifyNickNameLiveData = UnPeekLiveData<String>()
    val reparseLiveData = UnPeekLiveData<String>()

    fun collectedList(pageNum: Int) {
        viewModelScope.launch {
            val result = repo.collectPage(pageNum)
            result?.rows?.let {
                myCollectionLiveData.postValue(it)
            }?: run {
                val emptyList = MusicScoreListEntity()
                myCollectionLiveData.postValue(emptyList)
            }
        }
    }

    fun worksPage(pageNum: Int) {
        viewModelScope.launch {
            val result = repo.worksPage(pageNum)
            result?.rows?.let {
                myUploadLiveData.postValue(it)
            }?: run {
                val emptyList = MusicScoreListEntity()
                myUploadLiveData.postValue(emptyList)
            }
        }
    }

    fun reworksPage(pageNum: Int) {
        viewModelScope.launch {
            val result = repo.reworksPage(pageNum)
            result?.rows?.let {
                myReworkLiveData.postValue(it)
            }?: run {
                val emptyList = MusicScoreListEntity()
                myReworkLiveData.postValue(emptyList)
            }
        }
    }

    fun userProfile() {
        viewModelScope.launch {
            val result = repo.userProfile()
            if (result?.code == 200 && result.data != null){
                userProfileLiveData.postValue(result.data)
            }
        }
    }

    fun setNickname(name:String) {
        viewModelScope.launch {
            val result = repo.setNickname(name)
            if (result?.code == 200 && result.data != null){
                modifyNickNameLiveData.postValue(result.data?:"1")
            } else {
                modifyNickNameLiveData.postValue("")
            }
        }
    }

    fun reparse(id:Long) {
        viewModelScope.launch {
            val result = repo.reparse(id)
            if (result?.code == 200 && result.data != null){
                reparseLiveData.postValue(result.data?:"1")
            } else {
                reparseLiveData.postValue("")
            }
        }
    }
}