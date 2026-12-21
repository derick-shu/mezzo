package com.customizebeat.app.fragment

import android.annotation.SuppressLint
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager.widget.ViewPager
import com.customizebeat.app.adapter.ViewPagerAdapter
import com.customizebeat.app.base.BaseFragment
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.FragemntMineLayoutBinding
import com.customizebeat.app.repository.viewModel.MineViewModel
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.dialog.EditorNameDialog
import com.gyf.immersionbar.ImmersionBar

class MineFragment : BaseFragment<FragemntMineLayoutBinding, MineViewModel>() {
    override fun initView() {
        binding.mineTopView.apply {
            layoutParams = layoutParams.apply {
                height = ImmersionBar.getStatusBarHeight(requireActivity())
            }
        }
        selectPage(0)
        binding.mineVp.adapter = ViewPagerAdapter(childFragmentManager)
        binding.mineVp.offscreenPageLimit = 3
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
        viewModel = ViewModelProvider(this)[MineViewModel::class.java]
    }

    override fun initData() {
        showTabByCode(Constant.mineTabLiveData.value ?: 0)
        viewModel?.userProfile()
    }

    override fun setUserVisibleHint(isVisibleToUser: Boolean) {
        super.setUserVisibleHint(isVisibleToUser)
        if (isVisibleToUser) {
            viewModel?.userProfile()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel?.userProfile()
    }

    override fun initListener() {
        super.initListener()
        binding.favoriteLl.click {
            selectPage(0)
            binding.mineVp.setCurrentItem(0, true)
        }
        binding.upLoadLl.click {
            selectPage(1)
            binding.mineVp.setCurrentItem(1, true)
        }
        binding.reworksLl.click {
            selectPage(2)
            binding.mineVp.setCurrentItem(2, true)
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

    @SuppressLint("SetTextI18n")
    override fun initLiveData() {
        super.initLiveData()
        Constant.mineTabLiveData.observe(viewLifecycleOwner) {
            showTabByCode(it)
        }
        viewModel?.userProfileLiveData?.observe(viewLifecycleOwner) {
            it?.let { info ->
                if (info.nickname.length > 26) {
                    binding.userName.text = info.nickname.substring(0, 25) + "..."
                } else {
                    binding.userName.text = info.nickname
                }
                binding.favoriteNum.text = info.collectCount.toString()
                binding.upLoadNum.text = info.worksCount.toString()
                binding.reworksNum.text = info.reworksCount.toString()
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

    private fun showTabByCode(it: Int) {
        if (it > 0) {
            selectPage(it)
            binding.mineVp.setCurrentItem(1, true)
        }
    }

    private fun selectPage(position: Int) {
        when (position) {
            1 -> {
                binding.favoriteNum.isSelected = false
                binding.favoriteTv.isSelected = false
                binding.favoriteLine.visibility = View.INVISIBLE
                binding.upLoadNum.isSelected = true
                binding.upLoadTv.isSelected = true
                binding.upLoadLine.visibility = View.VISIBLE
                binding.reworksNum.isSelected = false
                binding.reworksTv.isSelected = false
                binding.reworksLine.visibility = View.INVISIBLE
            }

            2 -> {
                binding.favoriteNum.isSelected = false
                binding.favoriteTv.isSelected = false
                binding.favoriteLine.visibility = View.INVISIBLE
                binding.upLoadNum.isSelected = false
                binding.upLoadTv.isSelected = false
                binding.upLoadLine.visibility = View.INVISIBLE
                binding.reworksNum.isSelected = true
                binding.reworksTv.isSelected = true
                binding.reworksLine.visibility = View.VISIBLE
            }

            else -> {
                binding.favoriteNum.isSelected = true
                binding.favoriteTv.isSelected = true
                binding.favoriteLine.visibility = View.VISIBLE
                binding.upLoadNum.isSelected = false
                binding.upLoadTv.isSelected = false
                binding.upLoadLine.visibility = View.INVISIBLE
                binding.reworksNum.isSelected = false
                binding.reworksTv.isSelected = false
                binding.reworksLine.visibility = View.INVISIBLE
            }
        }
    }

    override fun initViewBinding(): FragemntMineLayoutBinding {
        return FragemntMineLayoutBinding.inflate(layoutInflater)
    }
}