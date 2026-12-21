package com.customizebeat.app.utils.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import com.customizebeat.app.databinding.SelectMoreActionDialogBinding
import com.customizebeat.app.utils.click

class SelectMoreActionDialog(
    private val positiveOnClick: (position: Int) -> Unit = {}
) : BaseBottomDialogFragment<SelectMoreActionDialogBinding>() {
    override fun initView() {
        binding.apply {
            addNewLl.click {
                positiveOnClick(0)
                dismiss()
            }
            deleteLl.click {
                positiveOnClick(1)
                dismiss()
            }
            cancel.click {
                dismiss()
            }
        }
    }

    override fun initViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = SelectMoreActionDialogBinding.inflate(inflater, container, false)

    override fun initData() {

    }

    override fun getCancelable() = true
}