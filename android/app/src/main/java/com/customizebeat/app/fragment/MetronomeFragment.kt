package com.customizebeat.app.fragment

import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import com.blankj.utilcode.util.ConvertUtils
import com.customizebeat.app.R
import com.customizebeat.app.base.BaseFragment
import com.customizebeat.app.base.BaseViewModel
import com.customizebeat.app.databinding.ActivityMetronomeBinding
import com.customizebeat.app.utils.click
import com.gyf.immersionbar.ImmersionBar
import java.util.LinkedList

class MetronomeFragment : BaseFragment<ActivityMetronomeBinding, BaseViewModel>() {
    private var playTime: Long = 0L
    private var hasPlayNum = 0
    private var jiePaiNum: Int = 4
    private var bpmNum: Int = 60
    private var currentRuningBeat = 0
    private var isPlaying = false
    private lateinit var soundPool: SoundPool
    private var soundIdZhong: Int = 0
    private var soundIdNormal: Int = 0
    private val handler = Handler(Looper.getMainLooper())
    private var timeHandler = Handler(Looper.getMainLooper())
    private val beatViews = mutableListOf<ImageView>()
    private val tapTimes = LinkedList<Long>()
    private val maxTapSamples = 4
    private var zhongList: MutableList<Int> = mutableListOf()
    private var nextTickAt = 0L // uptime (ms) of the next click; 0 = start a new timeline

    private val runnable = object : Runnable {
        override fun run() {
            if (isPlaying) {
                hasPlayNum += 1
                soundPool.play(
                    if (zhongList.contains(currentRuningBeat)) soundIdZhong else soundIdNormal,
                    1f,
                    1f,
                    0,
                    0,
                    1f
                )
                updateBeatIndicator()
                // Drift-free: book each click at an absolute time (start + n x interval), so small delays don't add up
                val interval = calculateInterval()
                val now = SystemClock.uptimeMillis()
                if (nextTickAt == 0L || now - nextTickAt > interval) nextTickAt = now
                nextTickAt += interval
                handler.postAtTime(this, nextTickAt)
                binding.playNumTv.text = hasPlayNum.toString()
                getLoopNum()
            }
        }
    }

    override fun initView() {
        binding.topViewSpace.apply {
            layoutParams = layoutParams.apply {
                height = ImmersionBar.getStatusBarHeight(requireContext())
            }
        }
        zhongList.add(0)
        initSoundPool()
        createBeatIndicators()
    }

    private fun initSoundPool() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        soundPool = SoundPool.Builder()
            .setAudioAttributes(audioAttributes)
            .setMaxStreams(1)
            .build()

        soundIdZhong = soundPool.load(requireContext(), R.raw.zhongpai, 1)
        soundIdNormal = soundPool.load(requireContext(), R.raw.qingpai, 1)
    }

    override fun initViewModel() {

    }

    override fun initData() {
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    bpmNum = progress
                    binding.bpmTv.text = bpmNum.toString()
                    initBeat()
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {

            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {

            }

        })
    }

    override fun initListener() {
        binding.apply {
            nodeJian.setOnClickListener {
                jiePaiNum--
                if (jiePaiNum <= 1) {
                    jiePaiNum = 1
                }
                nodeNumTv.text = jiePaiNum.toString()
                initBeat()
                createBeatIndicators()
            }
            nodeJia.setOnClickListener {
                jiePaiNum++
                if (jiePaiNum >= 16) {
                    jiePaiNum = 16
                }
                nodeNumTv.text = jiePaiNum.toString()
                initBeat()
            }

            bpmJianFive.setOnClickListener {
                bpmNum -= 5
                if (bpmNum <= 10) {
                    bpmNum = 10
                }
                setProgressBar()
            }
            bpmJian.setOnClickListener {
                bpmNum--
                if (bpmNum <= 10) {
                    bpmNum = 10
                }
                setProgressBar()
            }
            bpmJia.setOnClickListener {
                bpmNum++
                if (bpmNum >= 300) {
                    bpmNum = 300
                }
                setProgressBar()
            }
            bpmFive.setOnClickListener {
                bpmNum += 5
                if (bpmNum >= 300) {
                    bpmNum = 300
                }
                setProgressBar()
            }
            tapImg.setOnClickListener {
                val now = System.currentTimeMillis()
                if (tapTimes.size >= maxTapSamples) {
                    tapTimes.removeFirst()
                }
                tapTimes.add(now)

                if (tapTimes.size > 1) {
                    val averageDiff =
                        (tapTimes.last() - tapTimes.first()).toFloat() / (tapTimes.size - 1)
                    bpmNum = (60000 / averageDiff).toInt().coerceIn(10, 300)

                    setProgressBar()
                }
            }

            pauseOrResume.click {
                if (!isPlaying) {
                    isPlaying = true
                    pauseOrResume.setImageResource(R.mipmap.pause)
                    nextTickAt = 0L
                    handler.post(runnable)
                    timeHandler.post(timeRunnable)
                    starAndStopImg.setImageResource(R.mipmap.stop)
                } else {
                    isPlaying = false
                    handler.removeCallbacks(runnable)
                    timeHandler.removeCallbacks(timeRunnable)
                    pauseOrResume.setImageResource(R.mipmap.play_metro)
                    starAndStopImg.setImageResource(R.mipmap.start_metro)
                }
            }
            starAndStopImg.setOnClickListener {
                if (isPlaying) {
                    isPlaying = false
                    initBeat()
                    currentRuningBeat = 0
                    playTime = 0
                    hasPlayNum = 0
                    binding.playNumTv.text = hasPlayNum.toString()
                    getLoopNum()
                    getTime()
                    timeHandler.removeCallbacks(timeRunnable)
                    handler.removeCallbacks(runnable)
                    starAndStopImg.setImageResource(R.mipmap.start_metro)
                } else {
                    isPlaying = true
                    nextTickAt = 0L
                    handler.post(runnable)
                    timeHandler.post(timeRunnable)
                    starAndStopImg.setImageResource(R.mipmap.stop)
                    pauseOrResume.setImageResource(R.mipmap.pause)
                }
            }
        }
    }

    private fun setProgressBar() {
        initBeat()
        binding.bpmTv.text = bpmNum.toString()
        binding.seekBar.progress = bpmNum
    }

    private fun initBeat() {
        zhongList.clear()
        zhongList.add(0)
        currentRuningBeat = 0
        binding.pauseOrResume.setImageResource(R.mipmap.play_metro)
        binding.starAndStopImg.setImageResource(R.mipmap.start_metro)
        createBeatIndicators()
        handler.removeCallbacks(runnable)
        timeHandler.removeCallbacks(timeRunnable)
        isPlaying = false
    }

    private fun createBeatIndicators() {
        binding.beatLl.removeAllViews()
        beatViews.clear()
        var currentRow: LinearLayout? = null
        if (jiePaiNum < 8) {
            binding.beatLl.gravity = Gravity.CENTER
        } else {
            binding.beatLl.gravity = Gravity.START
        }
        repeat(jiePaiNum) { index ->
            if (index == 0 || index == 8) {
                // Create a new row
                currentRow = LinearLayout(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    orientation = LinearLayout.HORIZONTAL
                }
                binding.beatLl.addView(currentRow)
            }

            val imageView = ImageView(requireContext()).apply {
                layoutParams =
                    LinearLayout.LayoutParams(ConvertUtils.dp2px(26f), ConvertUtils.dp2px(26f))
                        .apply {
                            setMargins(ConvertUtils.dp2px(10f), 0, 0, ConvertUtils.dp2px(20f))
                        }
                setBackgroundResource(
                    if (zhongList.contains(index)) {
                        R.drawable.metronome_zhong_bg_shape
                    } else if (index == currentRuningBeat) {
                        if (isPlaying) {
                            R.drawable.metronome_running_bg_shape
                        } else {
                            R.drawable.metronome_normal_bg_shape
                        }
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
                    createBeatIndicators()
                }
            }
            currentRow?.addView(imageView)
            beatViews.add(imageView)
        }
    }

    private fun updateBeatIndicator() {
        beatViews.forEachIndexed { index, imageView ->
            imageView.setBackgroundResource(
                when {
                    zhongList.contains(index) && index != currentRuningBeat -> R.drawable.metronome_zhong_bg_shape
                    (index == currentRuningBeat && isPlaying) -> R.drawable.metronome_running_bg_shape
                    else -> R.drawable.metronome_normal_bg_shape
                }
            )
        }
        currentRuningBeat = (currentRuningBeat + 1) % jiePaiNum
    }


    private fun calculateInterval(): Long {
        return (60000 / bpmNum).toLong()
    }

    private val timeRunnable = object : Runnable {
        override fun run() {
            playTime += 1000
            getTime()
            timeHandler.postDelayed(this, 1000)
        }
    }

    private fun getTime() {
        val seconds = (playTime / 1000) % 60
        val minutes = (playTime / 1000) / 60
        val hour = (playTime / 1000) / 3600
        if (hour == 0L) {
            binding.timeTv.text = String.format("%02d:%02d", minutes, seconds)
        } else {
            binding.timeTv.text = String.format("%02d:%02d:%02d", hour, minutes, seconds)
        }
    }

    private fun getLoopNum() {
        binding.loopNum.text = ((hasPlayNum / jiePaiNum)).toString()
    }

    override fun initViewBinding(): ActivityMetronomeBinding {
        return ActivityMetronomeBinding.inflate(layoutInflater)
    }

    override fun onPause() {
        super.onPause()
        onStopPlay()
    }

    override fun setUserVisibleHint(isVisibleToUser: Boolean) {
        super.setUserVisibleHint(isVisibleToUser)
        if (!isVisibleToUser) {
            onStopPlay()
        }
    }

    private fun onStopPlay() {
        handler.removeCallbacks(runnable)
        handler.removeCallbacksAndMessages(null)
        isPlaying = false
        timeHandler.removeCallbacks(timeRunnable)
        binding.pauseOrResume.setImageResource(R.mipmap.play_metro)
        binding.starAndStopImg.setImageResource(R.mipmap.start_metro)
    }
}