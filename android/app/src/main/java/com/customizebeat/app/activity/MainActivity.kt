package com.customizebeat.app.activity

import android.content.Intent
import android.view.KeyEvent
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.blankj.utilcode.util.ActivityUtils
import com.customizebeat.app.R
import com.customizebeat.app.base.BaseActivity
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.ActivityMainBinding
import com.customizebeat.app.fragment.HomeFragment
import com.customizebeat.app.fragment.MetronomeFragment
import com.customizebeat.app.repository.viewModel.MainViewModel
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.CacheUtils
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.dialog.AppAlertDialog
import com.hjq.permissions.OnPermissionCallback
import com.hjq.permissions.Permission
import com.hjq.permissions.XXPermissions


class MainActivity : BaseActivity<ActivityMainBinding, MainViewModel>() {
    private val fragmentCache = mutableMapOf<Int, Fragment>()
    private var currentTabId = -1
    private var clickBackTime = 0L
    private var hasShowLoginNotice: Boolean = false

    override fun initView() {
        binding.homeTabImage.isSelected = true
        onTabSelected(R.id.homeTab)
    }

    override fun initLiveData() {
        Constant.switchTabLiveData.observe(this) {
            if (it == 0) {
                binding.homeTabImage.isSelected = true
                binding.mineTabImage.isSelected = false
                onTabSelected(R.id.homeTab)
            }
        }
        viewModel?.loginAgainLiveData?.observe(this) {
            try {
                CacheUtils.setLoginToken(it.token)
                loadingUtils.dismiss()
                AppToast.showToast("Login successful")
                Constant.refreshUserInfoLiveData.value = true
            } catch (e: Exception) {
            }
        }
        viewModel?.loginAgainErrorLiveData?.observe(this) {
            if (it) {
                loadingUtils.dismiss()
            }
        }
        Constant.loginAgainLiveData.observeForever {
            if (it) {
                try {
                    ActivityUtils.finishOtherActivities(MainActivity::class.java)
                    loadingUtils.showLoading("Logged in...")
                    viewModel?.loginAgain()
                }catch (e: Exception){}
                /*if (hasShowLoginNotice) {
                    return@observe
                }
                hasShowLoginNotice = true
                AppAlertDialog(
                    title = "Tips",
                    content = "The login has expired. Please restart the APP to log in.",
                    positiveText = "Agree",
                    negativeText = "Cancel",
                    positiveOnClick = {
                        hasShowLoginNotice = false
                        CacheUtils.setLoginToken("")
                        Handler(Looper.myLooper()!!).postDelayed({ AppUtils.exitApp() }, 200)
                    }, negativeOnClick = {
                        hasShowLoginNotice = false
                    }).show(supportFragmentManager, "permission_notice_dialog")*/
            }
        }
    }

    override fun initData() {

    }

    override fun initViewModel() {
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
    }

    override fun initListener() {
        binding.apply {
            homeTab.click {
                binding.homeTabImage.isSelected = true
                binding.mineTabImage.isSelected = false
                onTabSelected(R.id.homeTab)
            }
            mineTab.click {
                binding.homeTabImage.isSelected = false
                binding.mineTabImage.isSelected = true
                onTabSelected(R.id.mineTab)
            }
            takePhoto.click {
                requestPermission()
            }
        }
    }

    private val permissions = arrayOf(
        Permission.CAMERA,
        Permission.READ_MEDIA_IMAGES
    )

    private fun requestPermission() {
        if (XXPermissions.isGrantedPermissions(this, permissions)) {
            startActivity(Intent(this@MainActivity, TakePhotoActivity::class.java))
        } else {
            XXPermissions.with(this)
                .permission(permissions)
                .request(object : OnPermissionCallback {

                    override fun onGranted(permissions: MutableList<String>, allGranted: Boolean) {
                        if (!allGranted) {
                            openSettingPermission()
                            return
                        }
                        startActivity(Intent(this@MainActivity, TakePhotoActivity::class.java))
                    }

                    override fun onDenied(
                        permissions: MutableList<String>,
                        doNotAskAgain: Boolean
                    ) {
                        //openSettingPermission()
                    }
                })
        }
    }

    private fun openSettingPermission() {
        AppAlertDialog(
            title = "Tips",
            content = "In order to be able to publish sheet music pictures or PDF files, please manually agree to the camera and photo file selection permissions.",
            positiveText = "Agree",
            negativeText = "Cancel",
            positiveOnClick = {
                XXPermissions.startPermissionActivity(this@MainActivity, permissions)
            }).show(supportFragmentManager, "permission_notice_dialog")
    }

    private fun onTabSelected(tabId: Int) {
        if (tabId == currentTabId) {
            return
        }

        val fragment = fragmentCache[tabId] ?: run {
            // Double-check to avoid creating it twice
            synchronized(fragmentCache) {
                fragmentCache[tabId] ?: createFragment(tabId).also {
                    supportFragmentManager.beginTransaction()
                        .add(R.id.tabContent, it, "tab_$tabId")
                        .commit()
                    fragmentCache[tabId] = it
                }
            }
        }

        supportFragmentManager.beginTransaction().apply {
            fragmentCache.values.forEach { hide(it) }
            show(fragment)
        }.commit()
        currentTabId = tabId
    }

    private fun createFragment(tabId: Int): Fragment {
        return when (tabId) {
            R.id.mineTab -> MetronomeFragment()
            else -> {
                HomeFragment()
            }
        }
    }

    override fun initViewBinding(): ActivityMainBinding =
        ActivityMainBinding.inflate(layoutInflater)

    override fun showDarkFont(): Boolean {
        return false
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            return if ((System.currentTimeMillis() - clickBackTime) < 2000) {
                super.onKeyDown(keyCode, event)
            } else {
                clickBackTime = System.currentTimeMillis()
                AppToast.showToast("Press again to exit")
                true
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}