package com.customizebeat.app.activity

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.blankj.utilcode.util.VibrateUtils
import com.chad.library.adapter4.dragswipe.listener.OnItemDragListener
import com.chad.library.adapter4.viewholder.QuickViewHolder
import com.customizebeat.app.R
import com.customizebeat.app.adapter.PhotoDragQuick
import com.customizebeat.app.adapter.PublishImageRvAdapter
import com.customizebeat.app.base.BaseActivity
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.constant.FileConstant
import com.customizebeat.app.databinding.ActivityPublishBinding
import com.customizebeat.app.repository.viewModel.UpLoadViewModel
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.dialog.AppAlertDialog
import com.gyf.immersionbar.ImmersionBar

class PublishActivity : BaseActivity<ActivityPublishBinding, UpLoadViewModel>() {
    private var imageList: MutableList<Uri> = mutableListOf()
    private lateinit var publishImageRvAdapter: PublishImageRvAdapter
    private var agreeContent: Boolean = true
    private var documentType: String = ""
    private var accessType: Int = 1
    private var type: Int = -1

    private val quickDragAndSwipe = PhotoDragQuick(imageList)
        .setDragMoveFlags(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN or
                    ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        )

    override fun initViewBinding(): ActivityPublishBinding {
        return ActivityPublishBinding.inflate(layoutInflater)
    }

    override fun initView() {
        ImmersionBar.with(this).apply {
            statusBarColor(R.color.transparent)
            navigationBarColor("#FFFFFF")
            statusBarDarkFont(true)
            autoDarkModeEnable(true)
        }.init()
        binding.topViewSpace.apply {
            layoutParams = layoutParams.apply {
                height = ImmersionBar.getStatusBarHeight(this@PublishActivity)
            }
        }
        onBackPressedDispatcher.addCallback(this, backCallback)
        publishImageRvAdapter = PublishImageRvAdapter(imageList)
        binding.publishRv.apply {
            layoutManager = GridLayoutManager(this@PublishActivity, 4)
            adapter = publishImageRvAdapter
        }
        publishImageRvAdapter.addOnItemChildClickListener(
            R.id.photoDelete
        ) { _, _, position ->
            imageList.removeAt(position)
            publishImageRvAdapter.notifyItemRemoved(position)
            limitAction()
        }
        publishImageRvAdapter.addOnItemChildClickListener(
            R.id.publishImg
        ) { _, _, position ->
            if (imageList[position].toString().isEmpty()) {
                val intent = Intent(this, TakePhotoActivity::class.java)
                intent.putExtra("fromFlg", "publish")
                intent.putExtra("limitNum", Constant.UP_LOAD_IMAGE_NUM - (imageList.size - 1))
                customResult.launch(intent)
            }
        }
        quickDragAndSwipe.attachToRecyclerView(binding.publishRv)
            .setDataCallback(publishImageRvAdapter)
            .setItemDragListener(listener)

        // Click events
        publishImageRvAdapter.setOnItemClickListener { adapter, view, position ->

        }
    }

    override fun initLiveData() {
        viewModel?.upLoadFileLiveData?.observe(this) {
            if (it.isNotEmpty()) {
                var pageArray: MutableList<String> = mutableListOf()
                it.forEach { item ->
                    pageArray.add(item.fileUrl)
                }
                viewModel?.addMusic(binding.songTitle.text.trim().toString(), pageArray, accessType,type)
            } else {
                dismissLoading()
                AppToast.showToast("Upload failed, please try again")
            }
        }
        viewModel?.addMusicLiveData?.observe(this) {
            dismissLoading()
            if (it == -1L) {
                AppToast.showToast("Upload failed, please try again")
            } else {
                Constant.switchTabLiveData.value = 0
                Constant.mineTabLiveData.value = 2
                Constant.mineUpLoadRefresh.value = true
                AppToast.showToastSuccess("Upload successful")
                finish()
            }
        }
    }

    override fun initData() {
        documentType = intent.getStringExtra("documentType") ?: ""
        getListUriExtra()
        if (documentType == "pdf") {
            binding.publishImgNum.text = "1"
            binding.publishAllNum.text = "/1"
            binding.publishRv.visibility = View.GONE
            binding.pdfLl.visibility = View.VISIBLE
            binding.pdfName.text = getFileNameFromUri(this, imageList[0])
        } else {
            limitAction()
            binding.publishAllNum.text = "/${Constant.UP_LOAD_IMAGE_NUM}"
        }
    }

    @SuppressLint("Range")
    fun getFileNameFromUri(context: Context, uri: Uri): String? {
        var name: String? = null
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                if (it.getColumnIndex(OpenableColumns.DISPLAY_NAME) >= 0) {
                    name = it.getString(it.getColumnIndex(OpenableColumns.DISPLAY_NAME))
                }
            }
        }
        return name
    }

    private fun limitAction() {
        val emptyList = imageList.filter {
            it.toString().isEmpty()
        }
        if (imageList.size < Constant.UP_LOAD_IMAGE_NUM) {
            if (emptyList.isEmpty()) {
                imageList.add(Uri.EMPTY)
                binding.publishImgNum.text = (imageList.size - 1).toString()
            } else {
                binding.publishImgNum.text = imageList.size.toString()
            }
        } else {
            binding.publishImgNum.text = imageList.size.toString()
        }
        publishImageRvAdapter.notifyDataSetChanged()
    }

    private fun getListUriExtra() {
        if (FileConstant.getPhotoList().isNotEmpty()) {
            imageList.addAll(FileConstant.getPhotoList())
            FileConstant.clearPhotoList()
        }
    }

    override fun initViewModel() {
        viewModel = ViewModelProvider(this)[UpLoadViewModel::class.java]
    }

    override fun initListener() {
        binding.backAction.click {
            showBackDialog()
        }
        binding.agreeImg.setOnClickListener {
            if (agreeContent) {
                agreeContent = false
                binding.agreeImg.setImageResource(R.mipmap.normal)
            } else {
                agreeContent = true
                binding.agreeImg.setImageResource(R.mipmap.selected)
            }
        }
        binding.startPublish.click {
            if (!agreeContent) {
                AppToast.showToast("Please agree to upload the agreement")
                return@click
            }
            if (binding.songTitle.text.trim().toString().isEmpty()) {
                AppToast.showToast("Please fill in the song name")
                return@click
            }
            if (imageList.isEmpty()) {
                if (documentType == "pdf") {
                    AppToast.showToast("Please select PDF file")
                } else {
                    AppToast.showToast("Please select an image")
                }
                return@click
            }
            if (type == -1){
                AppToast.showToast("Please select the type of staff notation")
                return@click
            }
            // Start upload
            showLoading("uploading...")
            if (documentType == "pdf") {
                val upLoadImgList = imageList.filter {
                    it.toString().isNotEmpty()
                }
                viewModel?.uploadPdf(upLoadImgList.toMutableList(), this@PublishActivity)
            } else {

                val upLoadImgList = imageList.filter {
                    it.toString().isNotEmpty()
                }
                viewModel?.uploadImages(upLoadImgList.toMutableList(), this@PublishActivity)
            }
        }
        binding.publicTypeLl.setOnClickListener {
            accessType = 1
            binding.publicType.setImageResource(R.mipmap.selected)
            binding.privateType.setImageResource(R.mipmap.normal)
        }
        binding.privateTypeLl.setOnClickListener {
            accessType = 2
            binding.publicType.setImageResource(R.mipmap.normal)
            binding.privateType.setImageResource(R.mipmap.selected)
        }
        binding.singleType.setOnClickListener {
            type = 1
            binding.singleTypeImg.setImageResource(R.mipmap.selected)
            binding.doubleTypeImg.setImageResource(R.mipmap.normal)
        }
        binding.typeDouble.setOnClickListener {
            type = 2
            binding.doubleTypeImg.setImageResource(R.mipmap.selected)
            binding.singleTypeImg.setImageResource(R.mipmap.normal)
        }
    }

    // Drag listener
    private val listener: OnItemDragListener = object : OnItemDragListener {
        override fun onItemDragStart(viewHolder: RecyclerView.ViewHolder?, pos: Int) {
            VibrateUtils.vibrate(100)
            val holder = viewHolder as QuickViewHolder? ?: return
            // On drag start, animate the item background for a smoother transition
            val startColor = Color.WHITE
            val endColor = Color.rgb(245, 245, 245)
            val v = ValueAnimator.ofArgb(startColor, endColor)
            v.addUpdateListener { animation: ValueAnimator ->
                holder.itemView.setBackgroundColor(
                    animation.animatedValue as Int
                )
            }
            v.duration = 300
            v.start()
        }

        override fun onItemDragMoving(
            source: RecyclerView.ViewHolder,
            from: Int,
            target: RecyclerView.ViewHolder,
            to: Int
        ) {

        }

        override fun onItemDragEnd(viewHolder: RecyclerView.ViewHolder, pos: Int) {
            val holder = viewHolder as QuickViewHolder
            // On drag end, animate the item background for a smoother transition
            val startColor = Color.rgb(245, 245, 245)
            val endColor = Color.WHITE
            // Animation
            val v = ValueAnimator.ofArgb(startColor, endColor)
            v.addUpdateListener { animation: ValueAnimator ->
                holder.itemView.setBackgroundColor(
                    animation.animatedValue as Int
                )
            }
            v.duration = 300
            v.start()
        }


    }

    private val customResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        when (result.resultCode) {
            RESULT_OK -> {
                if (FileConstant.getPhotoList().isNotEmpty()) {
                    imageList.removeAt(imageList.size - 1)
                    imageList.addAll(FileConstant.getPhotoList())
                    limitAction()
                }
            }
        }
    }

    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            showBackDialog()
        }
    }

    private fun showBackDialog() {
        AppAlertDialog(
            title = "Tips",
            content = "Confirm whether to return, the edited content will not be saved after returning!",
            positiveText = "Sure",
            negativeText = "Cancel",
            positiveOnClick = {
                finish()
            }).show(supportFragmentManager, "notice_dialog")
    }
}