package com.customizebeat.app.fragment

import android.content.Intent
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager.widget.ViewPager
import com.customizebeat.app.R
import com.customizebeat.app.activity.SearchActivity
import com.customizebeat.app.adapter.ViewPagerAdapter
import com.customizebeat.app.base.BaseFragment
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.FragemntHomeLayoutBinding
import com.customizebeat.app.repository.viewModel.MainViewModel
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.CacheUtils
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.dialog.EditorNameDialog
import com.gyf.immersionbar.ImmersionBar

class HomeFragment : BaseFragment<FragemntHomeLayoutBinding, MainViewModel>() {

    override fun initView() {
        binding.topView.apply {
            layoutParams = layoutParams.apply {
                height = ImmersionBar.getStatusBarHeight(requireActivity())
            }
        }
        selectPage(0)
        binding.mineVp.adapter = ViewPagerAdapter(childFragmentManager)
        binding.mineVp.offscreenPageLimit = 4
        binding.mineVp.addOnPageChangeListener(object : ViewPager.OnPageChangeListener {
            override fun onPageScrolled(
                position: Int,
                positionOffset: Float,
                positionOffsetPixels: Int
            ) {

            }

            override fun onPageSelected(position: Int) {
                selectPage(position)
            }

            override fun onPageScrollStateChanged(state: Int) {

            }

        })
    }

    override fun initViewModel() {
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]
    }

    override fun initData() {
        if (CacheUtils.isLogin()) {
            viewModel?.userProfile()
        }
    }

    override fun initLiveData() {
        super.initLiveData()
        Constant.mineTabLiveData.observe(viewLifecycleOwner) {
            selectPage(2)
            binding.mineVp.setCurrentItem(2, true)
        }
        viewModel?.loginLiveData?.observe(viewLifecycleOwner) {
            viewModel?.userProfile()
        }
        Constant.refreshUserInfoLiveData.observe(viewLifecycleOwner) {
            if (CacheUtils.isLogin()) {
                viewModel?.userProfile()
            }
        }
        viewModel?.userProfileLiveData?.observe(viewLifecycleOwner) {
            it?.let { info ->
                if (info.nickname.length > 26) {
                    binding.userName.text = info.nickname.substring(0, 25) + "..."
                } else {
                    binding.userName.text = info.nickname
                }
            }
        }
        viewModel?.modifyNickNameLiveData?.observe(viewLifecycleOwner) {
            loadingUtils.dismiss()
            if (it.isNotEmpty()) {
                AppToast.showToastSuccess("Modification successful")
                viewModel?.userProfile()
            } else {
                AppToast.showToast("Modification failed")
            }
        }
    }

    override fun initListener() {
        super.initListener()
        binding.apply {
            searchLl.click {
                startActivity(Intent(requireContext(), SearchActivity::class.java))
            }
        }
        binding.homeListLl.click {
            selectPage(0)
            binding.mineVp.setCurrentItem(0, true)
        }
        binding.favoriteLl.click {
            selectPage(1)
            binding.mineVp.setCurrentItem(1, true)
        }
        binding.upLoadLl.click {
            selectPage(2)
            binding.mineVp.setCurrentItem(2, true)
        }
        binding.reworksLl.click {
            selectPage(3)
            binding.mineVp.setCurrentItem(3, true)
        }
        binding.nameLl.click {
            showEditorDialog()
        }
    }

    private fun showEditorDialog() {
        EditorNameDialog(
            positiveOnClick = {
                loadingUtils.loading()
                viewModel?.setNickname(it)
            }).show(parentFragmentManager, "notice_dialog")
    }

    private fun selectPage(position: Int) {
        when (position) {
            1 -> {
                binding.homeListTv.isSelected = false
                binding.homeListTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.homeListLine.visibility = View.INVISIBLE

                binding.favoriteTv.isSelected = true
                binding.favoriteTv.setTextAppearance(R.style.SelectedTextStyle)
                binding.favoriteLine.visibility = View.VISIBLE

                binding.upLoadTv.isSelected = false
                binding.upLoadTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.upLoadLine.visibility = View.INVISIBLE

                binding.reworksTv.isSelected = false
                binding.reworksTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.reworksLine.visibility = View.INVISIBLE
            }

            2 -> {
                binding.homeListTv.isSelected = false
                binding.homeListTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.homeListLine.visibility = View.INVISIBLE

                binding.favoriteTv.isSelected = false
                binding.favoriteTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.favoriteLine.visibility = View.INVISIBLE

                binding.upLoadTv.isSelected = true
                binding.upLoadTv.setTextAppearance(R.style.SelectedTextStyle)
                binding.upLoadLine.visibility = View.VISIBLE

                binding.reworksTv.isSelected = false
                binding.reworksTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.reworksLine.visibility = View.INVISIBLE
            }

            3 -> {
                binding.homeListTv.isSelected = false
                binding.homeListTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.homeListLine.visibility = View.INVISIBLE

                binding.favoriteTv.isSelected = false
                binding.favoriteTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.favoriteLine.visibility = View.INVISIBLE

                binding.upLoadTv.isSelected = false
                binding.upLoadTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.upLoadLine.visibility = View.INVISIBLE

                binding.reworksTv.isSelected = true
                binding.reworksTv.setTextAppearance(R.style.SelectedTextStyle)
                binding.reworksLine.visibility = View.VISIBLE
            }

            else -> {
                binding.homeListTv.isSelected = true
                binding.homeListTv.setTextAppearance(R.style.SelectedTextStyle)
                binding.homeListLine.visibility = View.VISIBLE

                binding.favoriteTv.isSelected = false
                binding.favoriteTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.favoriteLine.visibility = View.INVISIBLE

                binding.upLoadTv.isSelected = false
                binding.upLoadTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.upLoadLine.visibility = View.INVISIBLE

                binding.reworksTv.isSelected = false
                binding.reworksTv.setTextAppearance(R.style.DefaultTextStyle)
                binding.reworksLine.visibility = View.INVISIBLE
            }
        }
    }

    override fun initViewBinding(): FragemntHomeLayoutBinding {
        return FragemntHomeLayoutBinding.inflate(layoutInflater)
    }

    override fun onResume() {
        super.onResume()
        if (CacheUtils.isLogin()) {
            viewModel?.userProfile()
        }
    }
}