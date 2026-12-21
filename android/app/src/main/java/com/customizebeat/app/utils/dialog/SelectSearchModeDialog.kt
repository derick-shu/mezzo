package com.customizebeat.app.utils.dialog

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import com.customizebeat.app.base.BaseVBDialogFragment
import com.customizebeat.app.databinding.SelectSearchModeDialogBinding
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.invisible
import com.customizebeat.app.utils.visible

class SelectSearchModeDialog(
    var selectPosition: Int = 0,
    private val positiveOnClick: (position: Int) -> Unit = {}
) : BaseBottomDialogFragment<SelectSearchModeDialogBinding>() {
    override fun initView() {
        showUi(selectPosition)
        binding.apply {
            firstLl.click {
                showUi(0)
                positiveOnClick(0)
                dismiss()
            }
            secondLl.click {
                showUi(1)
                positiveOnClick(1)
                dismiss()
            }
            cancel.click {
                dismiss()
            }
            cancelImage.click {
                dismiss()
            }
        }
    }

    private fun showUi(selectPosition: Int) {
        when (selectPosition) {
            0 -> {
                binding.firstLl.setBackgroundColor(Color.parseColor("#F6EBFF"))
                binding.firstTv.setTextColor(Color.parseColor("#754AF0"))
                binding.firstImg.visible()

                binding.secondLl.setBackgroundColor(Color.parseColor("#FFFFFF"))
                binding.secondTv.setTextColor(Color.parseColor("#333333"))
                binding.secondImg.invisible()
            }

            1 -> {
                binding.secondLl.setBackgroundColor(Color.parseColor("#F6EBFF"))
                binding.secondTv.setTextColor(Color.parseColor("#754AF0"))
                binding.secondImg.visible()

                binding.firstLl.setBackgroundColor(Color.parseColor("#FFFFFF"))
                binding.firstTv.setTextColor(Color.parseColor("#333333"))
                binding.firstImg.invisible()
            }
        }
    }

    override fun initViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = SelectSearchModeDialogBinding.inflate(inflater, container, false)

    override fun initData() {

    }

    override fun getCancelable() = true
}