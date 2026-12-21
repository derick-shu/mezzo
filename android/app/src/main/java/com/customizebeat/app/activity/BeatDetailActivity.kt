package com.customizebeat.app.activity

import android.content.Intent
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.widget.ViewPager2
import com.blankj.utilcode.util.ConvertUtils
import com.blankj.utilcode.util.GsonUtils
import com.customizebeat.app.R
import com.customizebeat.app.adapter.BeatDetailRvAdapter
import com.customizebeat.app.adapter.DetailPageVpAdapter
import com.customizebeat.app.base.BaseActivity
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.ActivityBeatDeatilBinding
import com.customizebeat.app.entity.Beat
import com.customizebeat.app.entity.BeatPage
import com.customizebeat.app.entity.DetailEntity
import com.customizebeat.app.repository.viewModel.MajorBeatViewModel
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.CommonUtil
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.dialog.AppAlertDialog
import com.customizebeat.app.utils.dialog.BeatEditorAddNewDialog
import com.customizebeat.app.utils.dialog.BeatEditorBpmAllDialog
import com.customizebeat.app.utils.dialog.BeatEditorDialog
import com.customizebeat.app.utils.dialog.SelectMoreActionDialog
import com.customizebeat.app.utils.gone
import com.customizebeat.app.utils.visible
import com.gyf.immersionbar.ImmersionBar

class BeatDetailActivity : BaseActivity<ActivityBeatDeatilBinding, MajorBeatViewModel>(),
    BeatDetailRvAdapter.ClickMoreListener {
    private val handler = Handler(Looper.getMainLooper())
    private val nextHandler = Handler(Looper.getMainLooper())
    private lateinit var soundPool: SoundPool
    private var soundIdZhong: Int = 0
    private var soundIdNormal: Int = 0
    private val photoList: MutableList<String> = mutableListOf()
    private val beatPageList: MutableList<BeatPage> = mutableListOf()
    private var detailBean: DetailEntity? = null
    private lateinit var rvAdapter: BeatDetailRvAdapter
    private lateinit var vpAdapter: DetailPageVpAdapter
    private val beatViews = mutableListOf<ImageView>()
    private val zhongList: MutableList<Int> = mutableListOf()
    private var currentRunningBeat = 0
    private var isPlaying = false
    private var itemBeatNum: Int = 0
    private var bpmNum: Int = 0
    private var noteNum: Int = 0
    private var baseNoteNum: Int = 4
    private var playNum: Int = 0
    private var playAllNum: Int = 0
    private var nextTickAt = 0L // uptime (ms) of the next click; 0 = start a new timeline
    private var currentPlayParentIndex: Int = 0
    private var currentPlayChildIndex: Int = 0
    private var fromSource: String = Constant.DETAIL_FROM_MY
    private var detailId: Long = 0L
    private var isModify = false
    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (isModify) {
                showExitConfirmDialog()
            } else {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    override fun initViewBinding(): ActivityBeatDeatilBinding {
        return ActivityBeatDeatilBinding.inflate(layoutInflater)
    }

    override fun initView() {
        binding.topViewSpace.apply {
            layoutParams = layoutParams.apply {
                height = ImmersionBar.getStatusBarHeight(this@BeatDetailActivity)
            }
        }
        onBackPressedDispatcher.addCallback(this, backCallback)
        ImmersionBar.with(this).apply {
            statusBarColor(R.color.transparent)
            navigationBarColor("#000000")
            statusBarDarkFont(true)
            autoDarkModeEnable(true)
        }.init()
        binding.headerBar.headerTitle.text = ""

        vpAdapter = DetailPageVpAdapter(photoList)
        binding.detailVp.adapter = vpAdapter
        binding.detailVp.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                binding.vpPageNum.text = "${position + 1}/${photoList.size}"
            }
        })
        vpAdapter.setOnItemClickListener { _, _, position ->
            val intent = Intent(this@BeatDetailActivity, LookPhotoActivity::class.java)
            intent.putExtra("currentPosition", position)
            intent.putExtra("photoList", GsonUtils.toJson(photoList))
            startActivity(intent)
        }
        rvAdapter = BeatDetailRvAdapter(beatPageList, this)
        binding.detailRv.apply {
            layoutManager = LinearLayoutManager(this@BeatDetailActivity).apply {
                orientation = LinearLayoutManager.VERTICAL
            }
            adapter = rvAdapter
        }
        rvAdapter.setOnItemClickListener { _, _, childPosition ->
            Log.i("testDemo", "childPosition: ${GsonUtils.toJson(beatPageList[childPosition])}")
        }
        initSoundPool()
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

        soundIdZhong = soundPool.load(this, R.raw.qingpai, 1)
        soundIdNormal = soundPool.load(this, R.raw.zhongpai, 1)
    }

    override fun initLiveData() {
        viewModel?.detailLiveData?.observe(this) {
            it?.let { info ->
                if (info.beatPage.isNotEmpty()) {
                    isModify = false
                    binding.detailContent.visible()
                    detailBean = info
                    currentPlayChildIndex = 0
                    currentPlayParentIndex = 0
                    binding.deleteBtn.gone()
                    binding.editorBtn.gone()
                    binding.startActionBtn.setBackgroundResource(R.drawable.detail_editor_bg)
                    if (fromSource == Constant.DETAIL_FROM_OTHER) {
                        binding.startActionBtn.text = "Rework"
                    } else {
                        binding.startActionBtn.text = "Select"
                    }
                    beatPageList.clear()
                    beatPageList.addAll(info.beatPage)
                    rvAdapter.notifyDataSetChanged()
                    createBeatIndicators(beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex])
                    setNoteNum()
                    binding.pageNum.text =
                        "Page ${beatPageList[currentPlayParentIndex].page} / ${beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex].sort}"
                    loadingUtils.dismiss()
                } else {
                    loadingUtils.dismiss()
                    AppToast.showToast("The beat data is empty")
                }
                if (info.pagePath.isNotEmpty()) {
                    photoList.clear()
                    info.pagePath.forEach { image ->
                        photoList.add(CommonUtil.getImageUrl(image))
                    }
                    if (photoList.isNotEmpty()) {
                        binding.vpPageNum.text = "1/${photoList.size}"
                        vpAdapter.notifyDataSetChanged()
                    }
                    binding.descTv.text = info.name
                    binding.topContent.visible()
                }

            } ?: run {
                loadingUtils.dismiss()
                AppToast.showToast("The beat data is empty")
            }
        }
        viewModel?.modifyResultLiveData?.observe(this) {
            loadingUtils.dismiss()
            it?.let { msg ->
                if (it.isNotEmpty()) {
                    AppToast.showToastSuccess("Modify success")
                    viewModel?.getDetail(detailId)
                } else {
                    AppToast.showToast(msg)
                }
            } ?: kotlin.run {
                AppToast.showToast("Modify failed")
            }
        }
        viewModel?.reworkResultLiveData?.observe(this) {
            loadingUtils.dismiss()
            it?.let {
                AppToast.showToastSuccess("Rework success")
                detailId = it.toLong()
                fromSource = Constant.DETAIL_FROM_MY
                currentPlayParentIndex = 0
                currentPlayChildIndex = 0
                viewModel?.getDetail(detailId)
                binding.startActionBtn.text = "Select"
            } ?: kotlin.run {
                AppToast.showToast("Rework failed")
            }
        }
        Constant.requestHappenErrorLiveData.observe(this) {
            if (it) {
                loadingUtils.dismiss()
            }
        }
    }

    private fun setNoteNum() {
        try {
            if (beatPageList[0].beatList.isNotEmpty()) {
                baseNoteNum = beatPageList[0].beatList[0].note
            }
        } catch (e: Exception) {
        }
    }

    override fun initData() {
        fromSource = intent.getStringExtra("fromSource") ?: Constant.DETAIL_FROM_MY
        detailId = intent.getLongExtra("detailId", 0L)
        if (detailId == 0L) {
            AppToast.showToast("Invalid data")
        } else {
            if (fromSource == Constant.DETAIL_FROM_OTHER) {
                binding.startActionBtn.text = "Rework"
            } else {
                binding.startActionBtn.text = "Select"
            }
            loadingUtils.showLoading("In request")
            viewModel?.getDetail(detailId)
        }
    }

    override fun initViewModel() {
        viewModel = ViewModelProvider(this)[MajorBeatViewModel::class.java]
    }

    override fun initListener() {
        binding.apply {
            headerBar.backAction.click {
                if (isModify) {
                    showExitConfirmDialog()
                } else {
                    finish()
                }
            }
            startActionBtn.setOnClickListener {
                stopPlay()
                if (binding.startActionBtn.text.toString() == "Save") {
                    // Save
                    startSave()
                } else {
                    if (fromSource == Constant.DETAIL_FROM_OTHER) {
                        // Someone else's detail
                        showReworkNotice()
                    } else {
                        // Own detail, editable
                        beatPageList.forEach {
                            it.beatList.forEach { beat ->
                                beat.canEditor = true
                            }
                        }
                        rvAdapter.notifyDataSetChanged()
                        binding.deleteBtn.visible()
                        binding.editorBtn.visible()
                        binding.startActionBtn.setBackgroundResource(R.drawable.detail_editor_save_bg)
                        binding.startActionBtn.text = "Save"
                    }
                }
            }
            editorBtn.click {
                stopPlay()
                showEditorDialog()
            }
            deleteBtn.click {
                stopPlay()
                val copyData = GsonUtils.fromJson<DetailEntity>(
                    GsonUtils.toJson(detailBean),
                    DetailEntity::class.java
                )
                var hasSelectDelete = false
                var canActionDelete = false
                copyData.beatPage.forEach { obj ->
                    val yuanList = obj.beatList.size
                    obj.beatList = obj.beatList.filter {
                        it.select
                    }.toMutableList()
                    if (obj.beatList.isNotEmpty()) {
                        hasSelectDelete = true
                    }
                    if (yuanList == obj.beatList.size) {
                        canActionDelete = true
                    }
                }
                if (!hasSelectDelete) {
                    AppToast.showToast("Please select the deleted beat")
                    return@click
                }
                if (canActionDelete) {
                    AppToast.showToast("Each page must have no less than one beat. Please reselect and delete")
                    return@click
                }
                var noticeContent = "Delete "
                beatPageList.forEachIndexed { parentIndex, beatPage ->
                    var childContent = ""
                    var parent = ""
                    val deleteList: MutableList<Int> = mutableListOf()
                    beatPage.beatList.forEachIndexed { childIndex, beat ->
                        if (beat.select) {
                            parent = "Page${beatPage.page}-No."
                            childContent += "${beat.sort},"
                            deleteList.add(childIndex)
                        }
                    }
                    if (parent.isNotEmpty() && childContent.isNotEmpty()) {
                        noticeContent = noticeContent + parent + childContent
                    }

                }
                if (noticeContent.endsWith(",")) {
                    noticeContent = noticeContent.substring(0, noticeContent.length - 1)
                }
                deleteDialog(noticeContent)
            }
            detailPlay.setOnClickListener {
                if (isPlaying) {
                    isPlaying = false
                    detailPlay.setImageResource(R.mipmap.play)
                    handler.removeCallbacks(runnable)
                    changePlayItemStatus()
                } else {
                    if (currentPlayParentIndex >= beatPageList.size) {
                        currentPlayParentIndex = 0
                        currentPlayChildIndex = 0
                        createBeatIndicators(beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex])
                    }
                    isPlaying = true
                    detailPlay.setImageResource(R.mipmap.detail_pause)
                    nextTickAt = 0L
                    handler.post(runnable)
                    changePlayItemStatus()
                }
            }

        }
    }

    private fun startSave() {
        detailBean?.let {
            loadingUtils.showLoading("Saving...")
            viewModel?.modifyDetail(detailId, it.name, beatPageList)
        }
    }

    private fun showReworkNotice() {
        AppAlertDialog(
            title = "Tips",
            content = getString(R.string.beat_detail_save_rework),
            positiveText = "Save",
            negativeText = "Cancel",
            positiveOnClick = {
                // Save rework
                loadingUtils.showLoading("rework...")
                viewModel?.rework(detailId)
            }).show(supportFragmentManager, "detail_delete_dialog")
    }

    private fun showEditorDialog() {
        val originallyData =
            GsonUtils.fromJson(GsonUtils.toJson(detailBean), DetailEntity::class.java)
        val selectList = originallyData.beatPage.map { obj ->
            obj.copy(
                beatList = obj.beatList.filter { beat ->
                    beat.select
                }.toMutableList()
            )
        }.filter {
            it.beatList.isNotEmpty()
        }
        if (selectList.isEmpty() || selectList[0].beatList.isEmpty()) {
            AppToast.showToast("Please select the beat you need to edit")
            return
        }
        BeatEditorDialog(list = selectList.toMutableList(),
            negativeOnClick = {
                isModify = true
                againSetValue(it)
            }).show(supportFragmentManager, "beat_editor_dialog")
    }

    private fun againSetValue(modifyList: MutableList<BeatPage>) {
        modifyList.forEachIndexed { index, beat ->
            var parentIndex = -1
            for (beatPageIndex in beatPageList.indices) {
                if (beatPageList[beatPageIndex].page == beat.page) {
                    parentIndex = beatPageIndex
                }
            }
            if (parentIndex != -1) {
                val modifyPage = beatPageList.filter { obj -> obj.page == beat.page }
                beat.beatList.forEachIndexed { childIndex, childBeat ->
                    modifyPage[0].beatList.forEachIndexed { modifyIndex, modifyBeat ->
                        if (modifyBeat.sort == childBeat.sort) {
                            // Same
                            beatPageList[parentIndex].beatList[modifyIndex] = childBeat
                        }
                    }
                }
            }
        }
        isModify = true
        rvAdapter.notifyDataSetChanged()
        initPlayItem()
        setNoteNum()
    }

    private fun deleteDialog(
        noticeContent: String
    ) {
        AppAlertDialog(
            title = "Delete",
            content = noticeContent,
            positiveText = "Delete",
            negativeText = "Cancel",
            positiveOnClick = {
                beatPageList.forEach {
                    it.beatList = it.beatList.filter { child ->
                        !child.select
                    }.toMutableList()
                }
                var firstBeatNum = 1
                beatPageList.forEach {
                    it.beatList.forEach { beat ->
                        beat.sort = firstBeatNum
                        firstBeatNum++
                    }
                }
                isModify = true
                rvAdapter.notifyDataSetChanged()
                initPlayItem()
                setNoteNum()
            }).show(supportFragmentManager, "detail_delete_dialog")
    }

    override fun clickMore(parentPosition: Int, childPosition: Int) {
        stopPlay()
        SelectMoreActionDialog(
            positiveOnClick = {
                if (it == 0) {
                    // Add
                    addNewItem(parentPosition, childPosition)
                } else {
                    // Delete
                    if (beatPageList[parentPosition].beatList.size == 1) {
                        AppToast.showToast("Each page must have no less than one beat. Please reselect and delete")
                        return@SelectMoreActionDialog
                    }
                    var noticeContent =
                        "Delete Page${beatPageList[parentPosition].page}-No.${beatPageList[parentPosition].beatList[childPosition].sort}"
                    deleteDialogOne(noticeContent, parentPosition, childPosition)
                }
            }).show(supportFragmentManager, "detail_more_dialog")
    }

    private fun addNewItem(parentPosition: Int, childPosition: Int) {
        val currentBeat = GsonUtils.fromJson(
            GsonUtils.toJson(beatPageList[parentPosition].beatList[childPosition]),
            Beat::class.java
        )
        BeatEditorAddNewDialog(
            beatValue = currentBeat,
            positiveOnClick = { beat: Beat, isAbove: Boolean ->
                val beatLength = beatPageList[parentPosition].beatList.size
                if (isAbove) {
                    // Insert one above
                    if (childPosition > 0) {
                        beatPageList[parentPosition].beatList.add(childPosition - 1, beat)
                    } else {
                        beatPageList[parentPosition].beatList.add(0, beat)
                    }
                } else {
                    if (childPosition < beatLength) {
                        beatPageList[parentPosition].beatList.add(childPosition + 1, beat)
                    } else {
                        // Append at the end
                        beatPageList[parentPosition].beatList.add(beat)
                    }
                }
                var firstBeatNum = 1
                beatPageList.forEach {
                    it.beatList.forEach { beat ->
                        beat.sort = firstBeatNum
                        beat.select = false
                        firstBeatNum++
                    }
                }
                isModify = true
                rvAdapter.notifyDataSetChanged()
                createBeatIndicators(beatPageList[0].beatList[0])
                setNoteNum()
            }).show(supportFragmentManager, "detail_more_dialog")
    }

    override fun itemClick(parentPosition: Int, childPosition: Int) {
        handler.removeCallbacks(runnable)
        nextHandler.removeCallbacksAndMessages(null)
        isPlaying = true
        currentPlayParentIndex = parentPosition
        currentPlayChildIndex = childPosition
        binding.detailPlay.setImageResource(R.mipmap.detail_pause)
        createBeatIndicators(beatPageList[parentPosition].beatList[childPosition])
        nextTickAt = 0L
        handler.postDelayed(runnable, 500)
        changePlayItemStatus()
    }

    private fun createBeatIndicators(beatContent: Beat) {
        binding.detailBeatLl.removeAllViews()
        itemBeatNum = beatContent.beat
        bpmNum = beatContent.bpm
        noteNum = beatContent.note
        playNum = 1
        playAllNum = beatContent.loops * itemBeatNum
        zhongList.clear()
        beatContent.beatAccents.forEachIndexed { index, i ->
            if (i == 1) {
                zhongList.add(index)
            }
        }
        beatViews.clear()
        currentRunningBeat = 0
        var currentRow: LinearLayout? = null

        repeat(beatContent.beat) { index ->
            if (index == 0 || index == 8) {
                // Create a new row
                currentRow = LinearLayout(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    orientation = LinearLayout.HORIZONTAL
                }
                binding.detailBeatLl.addView(currentRow)
            }

            val imageView = ImageView(this).apply {
                layoutParams =
                    LinearLayout.LayoutParams(ConvertUtils.dp2px(18f), ConvertUtils.dp2px(18f))
                        .apply {
                            setMargins(ConvertUtils.dp2px(12f), 0, 0, ConvertUtils.dp2px(12f))
                        }
                setBackgroundResource(
                    if (zhongList.contains(index)) {
                        R.drawable.metronome_zhong_bg_shape
                    } else if (index == currentRunningBeat) {
                        if (isPlaying) {
                            R.drawable.metronome_running_bg_shape
                        } else {
                            R.drawable.metronome_normal_bg_shape
                        }
                    } else {
                        R.drawable.metronome_normal_bg_shape
                    }
                )
            }
            currentRow?.addView(imageView)
            beatViews.add(imageView)
        }
    }

    private fun updateBeatIndicator() {
        beatViews.forEachIndexed { index, imageView ->
            imageView.setBackgroundResource(
                when {
                    zhongList.contains(index) && index != currentRunningBeat -> R.drawable.metronome_zhong_bg_shape
                    (index == currentRunningBeat && isPlaying) -> R.drawable.metronome_running_bg_shape
                    else -> R.drawable.metronome_normal_bg_shape
                }
            )
        }
    }

    private val runnable = object : Runnable {
        override fun run() {
            if (isPlaying) {
                soundPool.play(
                    if (zhongList.contains(currentRunningBeat)) soundIdZhong else soundIdNormal,
                    1f,
                    1f,
                    0,
                    0,
                    1f
                )
                updateBeatIndicator()
                currentRunningBeat += 1
                // Drift-free: book each click at an absolute time (start + n x interval), so small delays don't add up
                val interval = calculateInterval()
                val now = SystemClock.uptimeMillis()
                if (nextTickAt == 0L || now - nextTickAt > interval) nextTickAt = now
                nextTickAt += interval
                if (playNum < playAllNum) {
                    handler.postAtTime(this, nextTickAt)
                    if (playNum % itemBeatNum == 0) {
                        currentRunningBeat = 0
                    }
                    playNum++
                } else {
                    // Current section finished; continue with the next section
                    playNext()
                }
            }
        }
    }

    private fun playNext() {
        nextHandler.postAtTime({
            currentPlayChildIndex++
            if (currentPlayChildIndex < beatPageList[currentPlayParentIndex].beatList.size) {
                createBeatIndicators(beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex])
                handler.post(runnable)
                changePlayItemStatus()
            } else {
                currentPlayParentIndex++
                if (currentPlayParentIndex < beatPageList.size) {
                    currentPlayChildIndex = 0
                    createBeatIndicators(beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex])
                    handler.post(runnable)
                    changePlayItemStatus()
                } else {
                    // Playback finished
                    handler.removeCallbacks(runnable)
                    isPlaying = false
                    binding.detailPlay.setImageResource(R.mipmap.play)
                    currentPlayParentIndex = 0
                    currentPlayChildIndex = 0
                    changePlayItemStatus()
                    createBeatIndicators(beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex])
                }
            }
        }, nextTickAt) // the next section starts exactly one beat after this section's last click
    }

    private fun calculateInterval(): Long {
        return (60000 / (bpmNum * (noteNum.toDouble() / baseNoteNum.toDouble()))).toLong()
    }

    private fun changePlayItemStatus() {
        try {
            for (item in beatPageList) {
                for (beat in item.beatList) {
                    beat.isPlaying = false
                }
            }
            if (isPlaying) {
                beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex].isPlaying =
                    true
            }
            binding.pageNum.text =
                "Page ${beatPageList[currentPlayParentIndex].page} / ${beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex].sort}"
            rvAdapter.notifyDataSetChanged()
            if (currentPlayParentIndex < photoList.size) {
                binding.detailVp.currentItem = currentPlayParentIndex
            }
        } catch (e: Exception) {

        }
    }

    private fun deleteDialogOne(noticeContent: String, parentPosition: Int, childPosition: Int) {
        AppAlertDialog(
            title = "Delete",
            content = noticeContent,
            positiveText = "Delete",
            negativeText = "Cancel",
            positiveOnClick = {
                beatPageList[parentPosition].beatList.removeAt(childPosition)
                var firstBeatNum = 1
                beatPageList.forEach {
                    it.beatList.forEach { beat ->
                        beat.sort = firstBeatNum
                        firstBeatNum++
                    }
                }
                isModify = true
                rvAdapter.notifyDataSetChanged()
                initPlayItem()
                setNoteNum()
            }).show(supportFragmentManager, "detail_delete_dialog")
    }

    /**
     * After each edit, reset the playback position and the beat-dot count
     */
    private fun initPlayItem() {
        currentPlayParentIndex = 0
        currentPlayChildIndex = 0
        createBeatIndicators(beatPageList[currentPlayParentIndex].beatList[currentPlayChildIndex])
    }

    private fun stopPlay() {
        isPlaying = false
        binding.detailPlay.setImageResource(R.mipmap.play)
        handler.removeCallbacks(runnable)
        changePlayItemStatus()
    }

    private fun modifyAllBpm() {
        BeatEditorBpmAllDialog(bpmValue = 60, negativeOnClick = { bpm ->
            beatPageList.forEach {
                it.beatList.forEach { beat ->
                    beat.bpm = bpm
                }
            }
        }).show(supportFragmentManager, "all_bpm_dialog")
    }

    override fun onDestroy() {
        handler.removeCallbacks(runnable)
        handler.removeCallbacksAndMessages(null)
        nextHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun showExitConfirmDialog() {
        AppAlertDialog(
            title = "Tips",
            content = "Confirm whether to return. After returning, the edited content will not be saved!",
            positiveText = "Sure",
            negativeText = "Cancel",
            positiveOnClick = {
                finish()
            }).show(supportFragmentManager, "notice_dialog")
    }

    override fun onPause() {
        super.onPause()
        stopPlay()
    }
}
