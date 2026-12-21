package com.customizebeat.app.repository.viewModel

import androidx.lifecycle.viewModelScope
import com.customizebeat.app.base.BaseViewModel
import com.customizebeat.app.entity.LoginEntity
import com.customizebeat.app.entity.MusicScoreListEntity
import com.customizebeat.app.entity.UserInfoEntity
import com.customizebeat.app.repository.DataRepository
import com.kunminx.architecture.ui.callback.UnPeekLiveData
import kotlinx.coroutines.launch

class MainViewModel : BaseViewModel() {
    private val repo by lazy { DataRepository() }
    val loginLiveData = UnPeekLiveData<LoginEntity>()
    val loginAgainLiveData = UnPeekLiveData<LoginEntity>()
    val loginAgainErrorLiveData = UnPeekLiveData<Boolean>()
    val homeListLiveData = UnPeekLiveData<MusicScoreListEntity>()
    val searchListLiveData = UnPeekLiveData<MusicScoreListEntity>()
    val collectOrCancelLiveData = UnPeekLiveData<String>()
    val userProfileLiveData = UnPeekLiveData<UserInfoEntity?>()
    val modifyNickNameLiveData = UnPeekLiveData<String>()
    fun login() {
        viewModelScope.launch {
            val result = repo.login()
            result?.data?.let {
                loginLiveData.postValue(it)
            }
        }
    }
    fun loginAgain() {
        viewModelScope.launch {
            val result = repo.login()
            result?.data?.let {
                loginAgainLiveData.postValue(it)
            }?: run {
                loginAgainErrorLiveData.postValue(true)
            }
        }
    }

    fun getHomeList(pageNum: Int) {
        viewModelScope.launch {
            val result = repo.musicPage(pageNum)
            result?.rows?.let {
                homeListLiveData.postValue(it)
            }?: run {
                homeListLiveData.postValue(MusicScoreListEntity())
            }
        }
    }

    fun addCollect(id: Long) {
        viewModelScope.launch {
            val result = repo.addCollect(id)
            if (result!=null && result.code == 200){
                collectOrCancelLiveData.postValue("1")
            } else {
                collectOrCancelLiveData.postValue("0")
            }
        }
    }

    fun cancelCollect(id: Long) {
        viewModelScope.launch {
            val result = repo.cancelCollect(id)
            if (result!=null && result.code == 200){
                collectOrCancelLiveData.postValue("1")
            } else {
                collectOrCancelLiveData.postValue("0")
            }
        }
    }

    fun searchMusicPage(pageNum: Int,type:Int,keywork:String) {
        viewModelScope.launch {
            val result = repo.searchMusicPage(pageNum,type,keywork)
            result?.rows?.let {
                searchListLiveData.postValue(it)
            }?: run {
                searchListLiveData.postValue(MusicScoreListEntity())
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
}