package com.customizebeat.app.constant

import com.kunminx.architecture.ui.callback.UnPeekLiveData

object Constant {
    val requestHappenErrorLiveData:UnPeekLiveData<Boolean> = UnPeekLiveData()
    val switchTabLiveData:UnPeekLiveData<Int> = UnPeekLiveData()
    val mineTabLiveData:UnPeekLiveData<Int> = UnPeekLiveData()
    val mineUpLoadRefresh:UnPeekLiveData<Boolean> = UnPeekLiveData()
    val loginAgainLiveData:UnPeekLiveData<Boolean> = UnPeekLiveData()
    val refreshUserInfoLiveData:UnPeekLiveData<Boolean> = UnPeekLiveData()
    const val UP_LOAD_IMAGE_NUM = 30
    const val DETAIL_FROM_MY = "fromMySelf"
    const val DETAIL_FROM_OTHER = "fromOther"
    const val mockData= "{\"name\":\"name\",\"status\":0,\"sourceId\":0,\"sourceModified\":false,\"createTime\":\"2025-06-20 19:50:14\",\"updateTime\":\"2025-06-20 19:50:14\",\"beatPage\":[{\"page\":1,\"beatList\":[{\"sort\":1,\"bpm\":300,\"beat\":16,\"note\":4,\"loops\":3,\"beatAccents\":[0,1,1,1],\"createTime\":\"2025-06-20 19:50:34\",\"updateTime\":\"2025-06-20 19:50:34\"},{\"sort\":2,\"bpm\":60,\"beat\":8,\"note\":4,\"loops\":2,\"beatAccents\":[0,1,1,1,0,1],\"createTime\":\"2025-06-20 19:50:34\",\"updateTime\":\"2025-06-20 19:50:34\"}]},{\"page\":2,\"beatList\":[{\"sort\":3,\"bpm\":30,\"beat\":7,\"note\":4,\"loops\":1,\"beatAccents\":[0,1,1,1],\"createTime\":\"2025-06-20 19:50:34\",\"updateTime\":\"2025-06-20 19:50:34\"},{\"sort\":4,\"bpm\":120,\"beat\":16,\"note\":4,\"loops\":6,\"beatAccents\":[0,1,1,1],\"createTime\":\"2025-06-20 19:50:34\",\"updateTime\":\"2025-06-20 19:50:34\"},{\"sort\":5,\"bpm\":60,\"beat\":6,\"note\":4,\"loops\":2,\"beatAccents\":[0,1,1,1,0,1],\"createTime\":\"2025-06-20 19:50:34\",\"updateTime\":\"2025-06-20 19:50:34\"}]}]}"

}