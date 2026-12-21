package com.customizebeat.app.base

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.viewbinding.ViewBinding
import com.blankj.utilcode.util.ToastUtils
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.LoadingUtils
import com.gyf.immersionbar.components.ImmersionFragment

abstract class BaseFragment<VB : ViewBinding, VM : BaseViewModel> : ImmersionFragment() {
    protected lateinit var binding: VB
    protected lateinit var loadingUtils: LoadingUtils
    protected var viewModel: VM? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = initViewBinding()
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadingUtils = LoadingUtils(requireContext())
        initViewModel()
        initView()
    }

    abstract fun initView()

    abstract fun initViewModel()

    override fun onLazyAfterView() {
        super.onLazyAfterView()
        initLiveData()
        initListener()
        initData()
    }

    open fun initLiveData() {
        Constant.requestHappenErrorLiveData.observe(this) {
            if (it) {
                dismissLoading()
                requestHappenError()
            }
        }
    }

    open fun requestHappenError() {

    }

    open fun initListener() {

    }

    abstract fun initData()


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

    override fun initImmersionBar() {

    }

    abstract fun initViewBinding(): VB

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
}