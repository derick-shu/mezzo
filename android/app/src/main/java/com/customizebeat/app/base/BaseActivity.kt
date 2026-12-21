package com.customizebeat.app.base

import android.os.Bundle
import android.view.Gravity
import androidx.appcompat.app.AppCompatActivity
import androidx.viewbinding.ViewBinding
import com.blankj.utilcode.util.ToastUtils
import com.customizebeat.app.R
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.BaseActivityLayoutBinding
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.LoadingUtils
import com.gyf.immersionbar.ImmersionBar
import com.scwang.smart.refresh.footer.ClassicsFooter
import com.scwang.smart.refresh.header.ClassicsHeader


abstract class BaseActivity<VB : ViewBinding, VM : BaseViewModel> : AppCompatActivity(),
    IBaseInitialize {
    protected lateinit var binding: VB
    protected lateinit var loadingUtils: LoadingUtils
    protected var viewModel: VM? = null
    private lateinit var rootBinding: BaseActivityLayoutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        rootBinding = BaseActivityLayoutBinding.inflate(layoutInflater)
        binding = initViewBinding()
        rootBinding.flMain.addView(binding.root, 0)
        setContentView(rootBinding.root)
        loadingUtils = LoadingUtils(this)
        initViewModel()
        initStatusBar()
        initView()
        initListener()
        initData()
        initLiveData()
        requestHappenError()
        showRefreshTv()
    }

    private fun requestHappenError() {
        Constant.requestHappenErrorLiveData.observe(this) {
            if (it) {
                dismissLoading()
                requestFail()
            }
        }
    }

    open fun requestFail() {

    }

    /**
     * Initialize the status bar
     */
    open fun initStatusBar() {
        ImmersionBar.with(this).apply {
            statusBarColor(R.color.transparent)
            navigationBarColor("#FFFFFF")
            statusBarDarkFont(showDarkFont())
            autoDarkModeEnable(true)
        }.init()
    }

    open fun showDarkFont(): Boolean =  true

    fun showToast(msg: String = "") {
        ToastUtils.cancel()
        ToastUtils.make().setGravity(Gravity.CENTER, 0, 0).show(msg)
    }

    fun showToastLong(msg: String = "") {
        ToastUtils.cancel()
        ToastUtils.make().setGravity(Gravity.CENTER, 0, 0).setDurationIsLong(true).show(msg)
    }

    fun showSuccessToast(msg: String = "") {
        AppToast.showToast(msg)
    }

    protected fun showLoading(title: String = "") {
        if (!loadingUtils.isShowing) {
            if (title.isNotEmpty()) {
                loadingUtils.showLoading(title)
            } else {
                loadingUtils.loading()
            }
        }

    }

    protected fun dismissLoading() {
        if (loadingUtils.isShowing) {
            loadingUtils.dismiss()
        }
    }

    abstract fun initViewBinding(): VB

    private fun showRefreshTv() {
        ClassicsHeader.REFRESH_HEADER_PULLING = "Pulling down can refresh"
        ClassicsHeader.REFRESH_HEADER_REFRESHING = "Refreshing..."
        ClassicsHeader.REFRESH_HEADER_LOADING = "Loading..."
        ClassicsHeader.REFRESH_HEADER_RELEASE = "Release to refresh immediately"
        ClassicsHeader.REFRESH_HEADER_FINISH = "Refresh completed"
        ClassicsHeader.REFRESH_HEADER_FAILED = "Refresh failed"
        ClassicsHeader.REFRESH_HEADER_UPDATE = "'Last update' M-d HH:mm"

        ClassicsFooter.REFRESH_FOOTER_PULLING = "Pull up to load more"
        ClassicsFooter.REFRESH_FOOTER_RELEASE = "Release immediate load"
        ClassicsFooter.REFRESH_FOOTER_REFRESHING = "Refreshing..."
        ClassicsFooter.REFRESH_FOOTER_LOADING = "Loading..."
        ClassicsFooter.REFRESH_FOOTER_FINISH = "Loading completed"
        ClassicsFooter.REFRESH_FOOTER_FAILED = "Loading failed"
        ClassicsFooter.REFRESH_FOOTER_NOTHING = "There is no more data"
    }
}