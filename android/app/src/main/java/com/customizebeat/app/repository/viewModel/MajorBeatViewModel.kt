package com.customizebeat.app.repository.viewModel

import androidx.lifecycle.viewModelScope
import com.customizebeat.app.base.BaseViewModel
import com.customizebeat.app.entity.BeatPage
import com.customizebeat.app.entity.DetailEntity
import com.customizebeat.app.repository.DataRepository
import com.kunminx.architecture.ui.callback.UnPeekLiveData
import kotlinx.coroutines.launch

class MajorBeatViewModel : BaseViewModel() {
    private val repo by lazy { DataRepository() }
    val detailLiveData = UnPeekLiveData<DetailEntity>()
    val modifyResultLiveData = UnPeekLiveData<String?>()
    val reworkResultLiveData = UnPeekLiveData<String?>()
    fun getDetail(detailId: Long) {
        viewModelScope.launch {
            val result = repo.getDetail(detailId)
            if (result != null && result.code == 200 && result.data != null) {
                result.data.let {
                    detailLiveData.postValue(it)
                }

            } else {
                detailLiveData.postValue(
                    DetailEntity(
                        beatPage = mutableListOf(),
                        createTime = 0,
                        name = "",
                        pagePath = listOf(),
                        sourceId = Any(),
                        sourceModified = false,
                        status = 0,
                        updateTime = 0
                    )
                )
            }
        }
    }

    fun modifyDetail(detailId: Long, name: String, beatPage: MutableList<BeatPage>) {
        viewModelScope.launch {
            val result = repo.modifyDetail(detailId, name, beatPage)
            if (result != null && result.code == 200) {
                modifyResultLiveData.postValue(result.data)
            } else {
                if (result?.msg != null && result.msg.isNotEmpty()){
                    modifyResultLiveData.postValue(result.msg)
                } else {
                    modifyResultLiveData.postValue("")
                }
            }
        }
    }

    fun rework(detailId: Long) {
        viewModelScope.launch {
            val result = repo.rework(detailId)
            if (result != null && result.code == 200) {
                reworkResultLiveData.postValue(result.data)
            } else {
                reworkResultLiveData.postValue(null)
            }
        }
    }
}