package com.customizebeat.app.utils.dialog

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.lifecycle.lifecycleScope
import com.blankj.utilcode.util.ConvertUtils
import com.blankj.utilcode.util.ScreenUtils
import com.customizebeat.app.R
import com.customizebeat.app.base.BaseVBDialogFragment
import com.customizebeat.app.databinding.DialogBeatAddNewLayoutBinding
import com.customizebeat.app.entity.Beat
import com.customizebeat.app.utils.click
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BeatEditorAddNewDialog(
    private val beatValue: Beat? = null,
    private val positiveOnClick: (Beat, Boolean) -> Unit = { _: Beat, _: Boolean -> },
) : BaseVBDialogFragment<DialogBeatAddNewLayoutBinding>() {
    private val zhongList: MutableList<Int> = mutableListOf()
    private var beatNum: Int = 0
    private var bpmNum: Int = 0
    private var noteDivNum: Int = 0
    private var loopNum: Int = 0
    private var bpmJob: Job? = null
    private var isInternalUpdate = false
    private var isAbove: Boolean = true
    override fun initView() {
        beatValue?.let {
            binding.beatLieNumTv.text = beatValue.sort.toString()

            beatNum = beatValue.beat
            bpmNum = beatValue.bpm
            noteDivNum = beatValue.note
            loopNum = beatValue.loops
            binding.bpmNumEdit.setText(bpmNum.toString())
            binding.beatNum.setText(beatNum.toString())
            binding.noteNumEidtor.setText(noteDivNum.toString())
            binding.loopEidtor.setText(loopNum.toString())
            it.beatAccents.forEachIndexed { index, i ->
                if (i == 1) {
                    zhongList.add(index)
                }
            }
        }

        createBeatIndicators(beatNum)
        judgeBeatStatus()
        judgeBpmBtnStatus()
        judgeDivStatus()
        judgeLoopStatus()
        isAbove = true
        binding.aboveImage.setImageResource(R.mipmap.radio_selected)
        binding.belowImage.setImageResource(R.mipmap.radio_normal)

        binding.closeImg.click {
            dismiss()
        }
        binding.closeTv.click {
            dismiss()
        }
        binding.saveContent.click {
            if (beatValue != null) {
                if (isAbove) {
                    if ((beatValue.sort - 1) <= 0) {
                        beatValue.sort = 1
                    } else {
                        beatValue.sort = beatValue.sort - 1
                    }
                } else {
                    beatValue.sort = beatValue.sort + 1
                }
                val beatAccentsList: MutableList<Int> = mutableListOf()
                repeat(beatNum) { index ->
                    if (zhongList.contains(index)) {
                        beatAccentsList.add(1)
                    } else {
                        beatAccentsList.add(0)
                    }
                }
                beatValue.beatAccents = beatAccentsList
                positiveOnClick.invoke(beatValue, isAbove)
                dismiss()
            }
        }
        binding.bpmJian.setOnClickListener {
            bpmNum--
            judgeBpmBtnStatus()
            binding.bpmNumEdit.setText(bpmNum.toString())
            beatValue?.bpm = bpmNum
        }
        binding.bpmAdd.setOnClickListener {
            bpmNum++
            judgeBpmBtnStatus()
            binding.bpmNumEdit.setText(bpmNum.toString())
            beatValue?.bpm = bpmNum
        }
        binding.beatAdd.setOnClickListener {
            beatNum++
            judgeBeatStatus()
            binding.beatNum.setText(beatNum.toString())
            beatValue?.beat = beatNum
            createBeatIndicators(beatNum)
        }
        binding.beatJian.setOnClickListener {
            beatNum--
            judgeBeatStatus()
            binding.beatNum.setText(beatNum.toString())
            beatValue?.beat = beatNum
            createBeatIndicators(beatNum)
        }
        binding.divJian.setOnClickListener {
            when (noteDivNum) {
                16 -> {
                    noteDivNum = 8
                }

                8 -> {
                    noteDivNum = 4
                }

                4 -> {
                    noteDivNum = 2
                }
            }
            judgeDivStatus()
            binding.noteNumEidtor.setText(noteDivNum.toString())
            beatValue?.note = noteDivNum
        }
        binding.divAdd.setOnClickListener {
            when (noteDivNum) {
                2 -> {
                    noteDivNum = 4
                }

                4 -> {
                    noteDivNum = 8
                }

                8 -> {
                    noteDivNum = 16
                }
            }
            judgeDivStatus()
            binding.noteNumEidtor.setText(noteDivNum.toString())
            beatValue?.note = noteDivNum
        }
        binding.loopJian.setOnClickListener {
            loopNum--
            judgeLoopStatus()
            binding.loopEidtor.setText(loopNum.toString())
            beatValue?.loops = loopNum
        }
        binding.loopAdd.setOnClickListener {
            loopNum++
            judgeLoopStatus()
            binding.loopEidtor.setText(loopNum.toString())
            beatValue?.loops = loopNum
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
                            beatValue?.bpm = bpmNum
                            binding.bpmNumEdit.setSelection(bpmNum.toString().length)
                            isInternalUpdate = false
                        }
                    }
                }
            }
        })
        binding.aboveLl.setOnClickListener {
            isAbove = true
            binding.aboveImage.setImageResource(R.mipmap.radio_selected)
            binding.belowImage.setImageResource(R.mipmap.radio_normal)
        }
        binding.belowLl.setOnClickListener {
            isAbove = false
            binding.aboveImage.setImageResource(R.mipmap.radio_normal)
            binding.belowImage.setImageResource(R.mipmap.radio_selected)
        }
    }

    private fun judgeLoopStatus() {
        if (loopNum >= 30) {
            loopNum = 30
            binding.loopAdd.setImageResource(R.mipmap.add_lose)
        } else {
            binding.loopAdd.setImageResource(R.mipmap.add)
        }
        if (loopNum <= 1) {
            loopNum = 1
            binding.loopJian.setImageResource(R.mipmap.minus_lose)
        } else {
            binding.loopJian.setImageResource(R.mipmap.minus)
        }
        if (loopNum in 2..29) {
            binding.loopAdd.setImageResource(R.mipmap.add)
            binding.loopJian.setImageResource(R.mipmap.minus)
        }
    }

    private fun judgeDivStatus() {
        if (noteDivNum >= 16) {
            noteDivNum = 16
            binding.divAdd.setImageResource(R.mipmap.add_lose)
        } else {
            binding.divAdd.setImageResource(R.mipmap.add)
        }
        if (noteDivNum <= 2) {
            noteDivNum = 2
            binding.divJian.setImageResource(R.mipmap.minus_lose)
        } else {
            binding.divJian.setImageResource(R.mipmap.minus)
        }
        if (noteDivNum in 3..15) {
            binding.divAdd.setImageResource(R.mipmap.add)
            binding.divJian.setImageResource(R.mipmap.minus)
        }
    }

    private fun judgeBeatStatus() {
        if (beatNum >= 16) {
            beatNum = 16
            binding.beatAdd.setImageResource(R.mipmap.add_lose)
        } else {
            binding.beatAdd.setImageResource(R.mipmap.add)
        }
        if (beatNum <= 1) {
            beatNum = 1
            binding.beatJian.setImageResource(R.mipmap.minus_lose)
        } else {
            binding.beatJian.setImageResource(R.mipmap.minus)
        }
        if (beatNum in 1..15) {
            binding.beatAdd.setImageResource(R.mipmap.add)
            binding.beatJian.setImageResource(R.mipmap.minus)
        }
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
    ): DialogBeatAddNewLayoutBinding =
        DialogBeatAddNewLayoutBinding.inflate(inflater, container, false)

    override fun getWidth() = (ScreenUtils.getScreenWidth() * 0.9).toInt()

    override fun getCancelable() = true

    override fun getGravity(): Int = Gravity.CENTER

    private fun createBeatIndicators(beatNum: Int) {
        binding.beatNumLl.removeAllViews()
        var currentRow: LinearLayout? = null
        if (beatNum < 8) {
            binding.beatNumLl.gravity = Gravity.CENTER
        } else {
            binding.beatNumLl.gravity = Gravity.START
        }
        repeat(beatNum) { index ->
            if (index == 0 || index == 8) {
                // Create a new row
                currentRow = LinearLayout(context).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    orientation = LinearLayout.HORIZONTAL
                }
                binding.beatNumLl.addView(currentRow)
            }

            val imageView = ImageView(context).apply {
                layoutParams =
                    LinearLayout.LayoutParams(ConvertUtils.dp2px(22f), ConvertUtils.dp2px(22f))
                        .apply {
                            setMargins(ConvertUtils.dp2px(12f), 0, 0, ConvertUtils.dp2px(18f))
                        }
                setBackgroundResource(
                    if (zhongList.contains(index)) {
                        R.drawable.metronome_zhong_bg_shape
                    } else {
                        R.drawable.metronome_normal_bg_shape
                    }
                )
                setOnClickListener {
                    if (zhongList.contains(index)) {
                        zhongList.remove(index)
                    } else {
                        zhongList.add(index)
                    }
                    createBeatIndicators(beatNum)
                }
            }
            currentRow?.addView(imageView)
        }
    }
}