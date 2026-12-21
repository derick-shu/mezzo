package com.customizebeat.app.activity

import android.content.ClipData
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.view.animation.BounceInterpolator
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.customizebeat.app.R
import com.customizebeat.app.adapter.TakePhotoListAdapter
import com.customizebeat.app.base.BaseActivity
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.constant.FileConstant
import com.customizebeat.app.databinding.ActivityTakePhotoBinding
import com.customizebeat.app.repository.viewModel.MainViewModel
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.dialog.AppAlertDialog
import com.gyf.immersionbar.ImmersionBar
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale


class TakePhotoActivity : BaseActivity<ActivityTakePhotoBinding, MainViewModel>() {
    private var imageCapture: ImageCapture? = null
    private lateinit var outputDirectory: File
    private lateinit var photoAdapter: TakePhotoListAdapter
    private var photoList: MutableList<Uri> = mutableListOf()
    private var fromFlg: String = ""
    private var limitNum: Int = Constant.UP_LOAD_IMAGE_NUM
    override fun initView() {
        ImmersionBar.with(this).apply {
            statusBarColor(R.color.transparent)
            navigationBarColor("#000000")
            statusBarDarkFont(false)
            autoDarkModeEnable(true)
        }.init()
        binding.topViewSpace.apply {
            layoutParams = layoutParams.apply {
                height = ImmersionBar.getStatusBarHeight(this@TakePhotoActivity)
            }
        }
        outputDirectory = getOutputDirectory()
        photoAdapter = TakePhotoListAdapter(photoList)
        binding.photoRv.apply {
            layoutManager = LinearLayoutManager(this@TakePhotoActivity).apply {
                orientation = LinearLayoutManager.HORIZONTAL
            }
            adapter = photoAdapter
        }
        photoAdapter.addOnItemChildClickListener(
            R.id.photoDelete
        ) { adapter, view, position ->
            photoList.removeAt(position)
            photoAdapter.notifyItemRemoved(position)
            pictureSize(false)
        }
        FileConstant.clearPhotoList()
    }

    private fun getOutputDirectory(): File {
        val mediaDir =
            getExternalFilesDir(Environment.DIRECTORY_PICTURES)?.let {
                File(it, "jiepai").apply { mkdirs() }
            }
        return if (mediaDir != null && mediaDir.exists())
            mediaDir else filesDir
    }

    override fun initLiveData() {

    }

    override fun initData() {
        fromFlg = intent.getStringExtra("fromFlg") ?: ""
        limitNum = intent.getIntExtra("limitNum", Constant.UP_LOAD_IMAGE_NUM)
        startCamera()
    }

    override fun initViewModel() {

    }

    override fun initListener() {
        binding.apply {
            backAction.click {
                finish()
            }
            takePicture.click {
                if (photoList.size >= limitNum) {
                    AppToast.showToast("Up to $limitNum photos can be uploaded")
                    return@click
                }
                it.animate()
                    .scaleX(0.8f)
                    .scaleY(0.8f)
                    .setDuration(100)
                    .withEndAction {
                        it.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(100)
                            .interpolator = BounceInterpolator()
                    }
                takePhoto()
            }
            pickPicture.click {
                if (photoList.size >= limitNum) {
                    AppToast.showToast("Up to $limitNum photos can be uploaded")
                    return@click
                }
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*"))
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    addCategory(Intent.CATEGORY_OPENABLE)
                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                }
                fileLauncher.launch(intent)
            }
            takePictureNext.click {
                if (photoList.size == 0) {
                    showToast("Please select an image")
                    return@click
                }
                if (fromFlg.isNotEmpty()) {
                    val resultData = Intent()
                    FileConstant.setPhotoList(photoList)
                    setResult(RESULT_OK, resultData)
                    finish()
                } else {
                    val intent = Intent(this@TakePhotoActivity, PublishActivity::class.java)
                    FileConstant.setPhotoList(photoList)
                    startActivity(intent)
                    finish()
                }
            }
            choosePdf.click {
                if (photoList.isNotEmpty()) {
                    showNoticeDialog()
                } else {
                    selectPdf()
                }
            }
        }
    }

    private fun showNoticeDialog() {
        AppAlertDialog(
            title = "Tips",
            content = "PDF and images cannot coexist!!! You have already selected images. If you choose PDF, all images will be deleted. Please confirm if you want to continue selecting PDF?",
            positiveText = "Sure",
            negativeText = "Cancel",
            positiveOnClick = {
                selectPdf()
            }).show(supportFragmentManager, "notice_dialog")

    }

    private fun selectPdf() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf"))
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        fileLauncher.launch(intent)
    }

    override fun initViewBinding(): ActivityTakePhotoBinding {
        return ActivityTakePhotoBinding.inflate(layoutInflater)
    }

    private fun pictureSize(scroll: Boolean = true) {
        binding.takePictureNum.text = "Next(${photoList.size})"
        if (scroll) {
            binding.photoRv.scrollToPosition(photoList.size - 1)
        }
    }

    private fun startCamera() {
        val viewFinder = binding.viewFinder
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this@TakePhotoActivity)
        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
            // Preview class
            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(viewFinder.surfaceProvider)
                }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .build()
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )
            } catch (e: Exception) {

            }
        }, ContextCompat.getMainExecutor(this@TakePhotoActivity))
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return
        val photoFile = File(
            outputDirectory,
            SimpleDateFormat(
                "yyyy_MM_dd_HH_mm_ss_SSS", Locale.US
            ).format(System.currentTimeMillis()) + ".jpg"
        )
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {

                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val uri =
                        FileProvider.getUriForFile(
                            this@TakePhotoActivity,
                            "com.customizebeat.app.fileprovider",
                            photoFile
                        )
                    photoList.add(uri)
                    photoAdapter.notifyItemInserted(photoList.size - 1)
                    pictureSize()
                    val values = ContentValues()
                    values.put(
                        MediaStore.Images.Media.DISPLAY_NAME,
                        "${System.currentTimeMillis()}.jpg"
                    )
                    values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    values.put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES
                    )
                    val saveUri =
                        contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    saveUri?.let {
                        try {
                            val inputStream = contentResolver.openInputStream(uri)
                            if (inputStream != null) {
                                val bitmap = BitmapFactory.decodeStream(inputStream)
                                val os = contentResolver.openOutputStream(saveUri)
                                if (os != null) {
                                    bitmap.compress(
                                        Bitmap.CompressFormat.JPEG,
                                        100,
                                        os
                                    ); // Compression quality 90%
                                    os.flush()
                                }
                            }

                        } catch (e: java.lang.Exception) {
                            e.printStackTrace()
                        }
                    }

                }
            })
    }

    private val fileLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val selectUri = when {
                    result.data?.clipData != null -> {
                        (0 until result.data?.clipData!!.itemCount).map {
                            result.data?.clipData!!.getItemAt(
                                it
                            ).uri
                        }
                    }

                    result.data?.data != null -> listOf(result.data?.data!!)
                    else -> emptyList()
                }
                if (selectUri.size == 1){
                    selectUri[0].let { uri ->
                        when (contentResolver.getType(uri)) {
                            "image/jpeg", "image/png" -> {
                                contentResolver.takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                )
                                photoList.add(uri)
                                photoAdapter.notifyItemInserted(photoList.size - 1)
                                pictureSize()
                            }

                            "application/pdf" -> {
                                val intent = Intent(this@TakePhotoActivity, PublishActivity::class.java)
                                contentResolver.takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                )
                                photoList.add(uri)
                                FileConstant.setPhotoList(photoList)
                                intent.putExtra("documentType", "pdf")
                                startActivity(intent)
                                finish()
                            }

                            else -> {
                                AppToast.showToast("Please select an image")
                            }
                        }
                    }
                } else if (selectUri.size > 1) {
                    selectUri.forEach {uri ->
                        when (contentResolver.getType(uri)) {
                            "image/jpeg", "image/png" -> {
                                contentResolver.takePersistableUriPermission(
                                    uri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                )
                                photoList.add(uri)
                            }
                        }
                    }
                    photoAdapter.notifyItemRangeChanged(photoList.size - 1,selectUri.size)
                    pictureSize()
                }

            }
        }

    private fun setListUriExtra(intent: Intent, data: List<Uri>) {
        if (data.isNotEmpty()) {
            if (data.size == 1) {
                intent.data = data[0]
            } else {
                val clipData = ClipData.newRawUri("", data[0])
                for (i in 1 until data.size) {
                    clipData.addItem(ClipData.Item(data[i]))
                    intent.clipData = clipData
                }
            }
        }
    }
}