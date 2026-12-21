package com.customizebeat.app.utils.dialog

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.blankj.utilcode.util.ConvertUtils
import com.blankj.utilcode.util.ScreenUtils
import com.customizebeat.app.R
import com.customizebeat.app.base.BaseVBDialogFragment
import com.customizebeat.app.databinding.DialogBeatEditorLayoutBinding
import com.customizebeat.app.entity.BeatPage
import com.customizebeat.app.utils.click
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BeatEditorDialog(
    val list: MutableList<BeatPage>,
    private val negativeOnClick: (MutableList<BeatPage>) -> Unit = {},
) : BaseVBDialogFragment<DialogBeatEditorLayoutBinding>() {
    private val zhongList: MutableList<Int> = mutableListOf()
    private val selectItemIndexList: MutableList<Int> = mutableListOf()
    private var beatNum: Int = 0
    private var bpmNum: Int = 0
    private var noteDivNum: Int = 0
    private var loopNum: Int = 0
    private var bpmJob: Job? = null
    private var isInternalUpdate = false
    override fun initView() {
        list.forEachIndexed { index, beatPage ->
            beatPage.beatList.forEachIndexed { childIndex, item ->
                if (item.select) {
                    selectItemIndexList.add(item.sort)
                }
            }
        }
        list[0].beatList[0].beatAccents.forEachIndexed { index, i ->
            if (i == 1) {
                zhongList.add(index)
            }
        }
        createSelectNum(selectItemIndexList)
        beatNum = list[0].beatList[0].beat
        bpmNum = list[0].beatList[0].bpm
        noteDivNum = list[0].beatList[0].note
        loopNum = list[0].beatList[0].loops
        list.forEach {
            it.beatList.forEach { item ->
                item.beat = beatNum
                item.bpm = bpmNum
                item.note = noteDivNum
                item.loops = loopNum
            }
        }
        binding.bpmNumEdit.setText(bpmNum.toString())
        binding.beatNum.setText(beatNum.toString())
        binding.noteNumEidtor.setText(noteDivNum.toString())
        binding.loopEidtor.setText(loopNum.toString())

        createBeatIndicators(beatNum)
        judgeBeatStatus()
        judgeBpmBtnStatus()
        judgeDivStatus()
        judgeLoopStatus()

        binding.closeImg.click {
            dismiss()
        }
        binding.closeTv.click {
            dismiss()
        }
        binding.saveContent.click {
            list.forEach { listData ->
                listData.beatList.forEach { beat ->
                    val beatAccentsList: MutableList<Int> = mutableListOf()
                    repeat(beatNum) { index ->
                        if (zhongList.contains(index)) {
                            beatAccentsList.add(1)
                        } else {
                            beatAccentsList.add(0)
                        }
                    }
                    beat.beatAccents = beatAccentsList
                }
            }
            negativeOnClick.invoke(list)
            dismiss()
        }
        binding.bpmJian.setOnClickListener {
            bpmNum--
            judgeBpmBtnStatus()
            binding.bpmNumEdit.setText(bpmNum.toString())
            list.forEach { listData ->
                listData.beatList.forEach { item ->
                    item.bpm = bpmNum
                }
            }
        }
        binding.bpmAdd.setOnClickListener {
            bpmNum++
            judgeBpmBtnStatus()
            binding.bpmNumEdit.setText(bpmNum.toString())
            list.forEach { listData ->
                listData.beatList.forEach { item ->
                    item.bpm = bpmNum
                }
            }
        }
        binding.beatAdd.setOnClickListener {
            beatNum++
            judgeBeatStatus()
            binding.beatNum.setText(beatNum.toString())
            list.forEach { listData ->
                listData.beatList.forEach { item ->
                    item.beat = beatNum
                }
            }
            createBeatIndicators(beatNum)
        }
        binding.beatJian.setOnClickListener {
            beatNum--
            judgeBeatStatus()
            binding.beatNum.setText(beatNum.toString())
            list.forEach { listData ->
                listData.beatList.forEach { item ->
                    item.beat = beatNum
                }
            }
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
            list.forEach { listData ->
                listData.beatList.forEach { item ->
                    item.note = noteDivNum
                }
            }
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
            list.forEach { listData ->
                listData.beatList.forEach { item ->
                    item.note = noteDivNum
                }
            }
        }
        binding.loopJian.setOnClickListener {
            loopNum--
            judgeLoopStatus()
            binding.loopEidtor.setText(loopNum.toString())
            list.forEach { listData ->
                listData.beatList.forEach { item ->
                    item.loops = loopNum
                }
            }
        }
        binding.loopAdd.setOnClickListener {
            loopNum++
            judgeLoopStatus()
            binding.loopEidtor.setText(loopNum.toString())
            list.forEach { listData ->
                listData.beatList.forEach { item ->
                    item.loops = loopNum
                }
            }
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
                            list.forEach { listData ->
                                listData.beatList.forEach { item ->
                                    item.bpm = bpmNum
                                }
                            }
                            binding.bpmNumEdit.setSelection(bpmNum.toString().length)
                            isInternalUpdate = false
                        }
                    }
                }
            }
        })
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
    ): DialogBeatEditorLayoutBinding =
        DialogBeatEditorLayoutBinding.inflate(inflater, container, false)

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

    private fun createSelectNum(selectItem: MutableList<Int>) {
        binding.numContentLl.removeAllViews()
        selectItem.forEach { index ->
            val textIndex = TextView(context).apply {
                layoutParams =
                    LinearLayout.LayoutParams(ConvertUtils.dp2px(27f), ConvertUtils.dp2px(20f))
                        .apply {
                            setMargins(ConvertUtils.dp2px(4f), 0, 0, 0)
                        }
                setBackgroundResource(R.drawable.select_beat_bg_shape)
                text = index.toString()
                setTextColor(Color.parseColor("#754AF0"))
                gravity = Gravity.CENTER
            }
            binding.numContentLl.addView(textIndex)
        }
    }
}