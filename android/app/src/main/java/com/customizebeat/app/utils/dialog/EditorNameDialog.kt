package com.customizebeat.app.utils.dialog

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import com.blankj.utilcode.util.KeyboardUtils
import com.blankj.utilcode.util.ScreenUtils
import com.customizebeat.app.base.BaseVBDialogFragment
import com.customizebeat.app.databinding.EidtorNameDialogBinding
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.click

class EditorNameDialog(
    private val positiveOnClick: (String) -> Unit = {}
) : BaseVBDialogFragment<EidtorNameDialogBinding>() {
    override fun initView() {
        binding.apply {
            tvPositive.click {
                if (tvContent.text.trim().toString().isNullOrEmpty()) {
                    AppToast.showToast("Please enter a nickname")
                    return@click
                }
                KeyboardUtils.hideSoftInput(binding.tvContent)
                positiveOnClick(tvContent.text.trim().toString())
                dismiss()
            }
            tvNegative.click {
                KeyboardUtils.hideSoftInput(binding.tvContent)
                dismiss()
            }
        }
        Handler(Looper.getMainLooper()).postDelayed({
            KeyboardUtils.showSoftInput(binding.tvContent)
        }, 300)
    }

    override fun initViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = EidtorNameDialogBinding.inflate(inflater, container, false)

    override fun getWidth() = (ScreenUtils.getScreenWidth() / 1.5).toInt()

    override fun getGravity(): Int {
        return Gravity.CENTER
    }

    override fun getCancelable() = false

    override fun onDestroy() {
        super.onDestroy()
    }
}