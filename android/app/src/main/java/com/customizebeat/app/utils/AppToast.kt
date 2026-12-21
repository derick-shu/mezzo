package com.customizebeat.app.utils

import android.app.Activity
import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import com.blankj.utilcode.util.ActivityUtils
import com.blankj.utilcode.util.ToastUtils
import com.blankj.utilcode.util.Utils
import com.customizebeat.app.databinding.ViewAppToastBinding

object AppToast {

    fun showToastSuccess(
        msg: String? = null,
        xOffset: Int = 0,
        yOffset: Int = 0
    ) {
        val activity: Activity? = ActivityUtils.getTopActivity()
        val inflate = activity?.layoutInflater ?: Utils.getApp()
            .getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val binding: ViewAppToastBinding = ViewAppToastBinding.inflate(inflate)
        binding.tvMessage.text = msg
        ToastUtils.cancel()
        ToastUtils.make()
            .setDurationIsLong(false)
            .setGravity(Gravity.CENTER, xOffset, yOffset)
            .show(binding.root)
    }

    fun showToast(msg: String) {
        ToastUtils.cancel()
        ToastUtils.make().setGravity(Gravity.CENTER, 0, 40).show(msg)
    }

    fun showToastLong(msg: String) {
        ToastUtils.cancel()
        ToastUtils.make().setGravity(Gravity.CENTER, 0, 0)
            .setDurationIsLong(true)
            .show(msg)
    }

}