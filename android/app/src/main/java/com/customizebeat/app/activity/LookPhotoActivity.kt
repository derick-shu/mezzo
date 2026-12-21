package com.customizebeat.app.activity

import androidx.viewpager2.widget.ViewPager2
import com.blankj.utilcode.util.GsonUtils
import com.customizebeat.app.R
import com.customizebeat.app.adapter.LookPhotoVpAdapter
import com.customizebeat.app.base.BaseActivity
import com.customizebeat.app.base.BaseViewModel
import com.customizebeat.app.databinding.ActivityLookPhotoMainBinding
import com.customizebeat.app.utils.FileLoadUtil
import com.customizebeat.app.utils.FileUtils
import com.customizebeat.app.utils.click
import com.google.gson.reflect.TypeToken
import com.gyf.immersionbar.ImmersionBar


class LookPhotoActivity : BaseActivity<ActivityLookPhotoMainBinding, BaseViewModel>() {
    private lateinit var vpAdapter: LookPhotoVpAdapter
    private val photoList: MutableList<String> = mutableListOf()
    private var currentPosition = 0
    override fun initViewBinding(): ActivityLookPhotoMainBinding {
        return ActivityLookPhotoMainBinding.inflate(layoutInflater)
    }

    override fun initView() {
        ImmersionBar.with(this).apply {
            statusBarColor(R.color.transparent)
            navigationBarColor("#000000")
            statusBarDarkFont(false)
            autoDarkModeEnable(true)
        }.init()
        binding.topViewSpace.apply {
            layoutParams = layoutParams.apply {
                height = ImmersionBar.getStatusBarHeight(this@LookPhotoActivity)
            }
        }
        vpAdapter = LookPhotoVpAdapter(photoList)
        binding.imageVp.adapter = vpAdapter

        binding.imageVp.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                binding.currentImg.text = "${position + 1}"
            }
        })
    }

    override fun initLiveData() {

    }

    override fun initData() {
        currentPosition = intent.getIntExtra("currentPosition", 0)
        val dataList = intent.getStringExtra("photoList") ?: ""
        if (dataList.isNotEmpty()) {
            val list = GsonUtils.fromJson<List<String>>(
                dataList,
                object : TypeToken<List<String>>() {}.type
            ).toMutableList()
            if (list.isNotEmpty()) {
                photoList.clear()
                photoList.addAll(list)
                vpAdapter.notifyDataSetChanged()
                binding.imageVp.currentItem = currentPosition
                binding.currentImg.text = "${currentPosition + 1}"
                binding.allImg.text = "/${photoList.size}"
            }
        }
    }

    override fun initViewModel() {
    }

    override fun initListener() {
        binding.apply {
            backAction.click {
                finish()
            }
            downLoad.click {
                FileLoadUtil.downloadImages(photoList)
            }
        }
    }
}