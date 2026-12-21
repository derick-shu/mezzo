package com.customizebeat.app.utils.dialog

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.blankj.utilcode.util.ScreenUtils
import com.customizebeat.app.R
import com.customizebeat.app.base.BaseVBDialogFragment
import com.customizebeat.app.databinding.DialogBeatEditorBpmAllLayoutBinding
import com.customizebeat.app.utils.click
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BeatEditorBpmAllDialog(
    val bpmValue: Int? = null,
    private val negativeOnClick: (Int) -> Unit = {},
) : BaseVBDialogFragment<DialogBeatEditorBpmAllLayoutBinding>() {
    private var bpmNum: Int = 0
    private var bpmJob: Job? = null
    private var isInternalUpdate = false

    override fun initView() {
        if (bpmValue != null) {
            bpmNum = bpmValue
            binding.bpmNumEdit.setText(bpmValue.toString())
        }
        judgeBpmBtnStatus()
        binding.closeImg.click {
            dismiss()
        }
        binding.closeTv.click {
            dismiss()
        }
        binding.saveContent.click {
            negativeOnClick.invoke(bpmNum)
            dismiss()
        }
        binding.bpmJian.setOnClickListener {
            bpmNum--
            judgeBpmBtnStatus()
            binding.bpmNumEdit.setText(bpmNum.toString())
        }
        binding.bpmAdd.setOnClickListener {
            bpmNum++
            judgeBpmBtnStatus()
            binding.bpmNumEdit.setText(bpmNum.toString())
        }

        binding.bpmNumEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(input: Editable?) {
                if (isInternalUpdate) return
                bpmJob?.cancel()
                bpmJob = lifecycleScope.launch {
                    delay(800)
                    withContext(Dispatchers.Main) {
                        input?.let {
                            bpmNum = if (it.isNotEmpty()) {
                                it.trim().toString().toInt()
                            } else {
                                10
                            }
                            judgeBpmBtnStatus()
                            isInternalUpdate = true
                            binding.bpmNumEdit.setText(bpmNum.toString())
                            binding.bpmNumEdit.setSelection(bpmNum.toString().length)
                            isInternalUpdate = false
                        }
                    }
                }
            }
        })
    }

    private fun judgeBpmBtnStatus() {
        if (bpmNum >= 300) {
            bpmNum = 300
            binding.bpmAdd.setImageResource(R.mipmap.add_lose)
        } else {
            binding.bpmAdd.setImageResource(R.mipmap.add)
        }
        if (bpmNum <= 10) {
            bpmNum = 10
            binding.bpmJian.setImageResource(R.mipmap.minus_lose)
        } else {
            binding.bpmJian.setImageResource(R.mipmap.minus)
        }
        if (bpmNum in 11..299) {
            binding.bpmJian.setImageResource(R.mipmap.add)
            binding.bpmJian.setImageResource(R.mipmap.minus)
        }
    }

    override fun initViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): DialogBeatEditorBpmAllLayoutBinding =
        DialogBeatEditorBpmAllLayoutBinding.inflate(inflater, container, false)

    override fun getWidth() = (ScreenUtils.getScreenWidth() * 0.9).toInt()

    override fun getCancelable() = true

    override fun getGravity(): Int = Gravity.CENTER
}