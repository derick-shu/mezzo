package com.customizebeat.app.utils.dialog

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import com.blankj.utilcode.util.ScreenUtils
import com.customizebeat.app.base.BaseVBDialogFragment
import com.customizebeat.app.databinding.ViewDialogAlertBinding
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.gone
import com.customizebeat.app.utils.visible

class AppAlertDialog(
    private val title: String = "Notice",   // Title
    private val content: String = "",
    private val negativeText: String = "Cancel",
    private val positiveText: String = "OK",
    private val negativeOnClick: () -> Unit = {},                                                       // Negative button click
    private val positiveOnClick: () -> Unit = {},                                                       // Positive button click
    private val cancelable: Boolean = false                                                           // Whether it can be canceled
) : BaseVBDialogFragment<ViewDialogAlertBinding>() {
    override fun initView() {
        binding.apply {
            tvTitle.text = title
            tvContent.text = content
            tvNegative.apply {
                text = negativeText
            }
            if (negativeText.isEmpty()) {
                tvNegative.gone()
                dialogLine.gone()
            } else {
                tvNegative.visible()
                dialogLine.visible()
            }
            tvPositive.text = positiveText
            tvNegative.click {
                negativeOnClick()
                dismiss()
            }
            tvPositive.click {
                positiveOnClick()
                dismiss()
            }
        }
    }

    override fun initViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = ViewDialogAlertBinding.inflate(inflater, container, false)

    override fun getWidth() = (ScreenUtils.getScreenWidth() * 0.8).toInt()


    override fun getCancelable() = cancelable

    override fun getGravity(): Int = Gravity.CENTER
}