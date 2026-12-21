package com.customizebeat.app.fragment

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.customizebeat.app.R
import com.customizebeat.app.activity.BeatDetailActivity
import com.customizebeat.app.adapter.UpLoadListRvAdapter
import com.customizebeat.app.base.BaseFragment
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.FragmentMineChildLayoutBinding
import com.customizebeat.app.entity.WorkUploadEntityItem
import com.customizebeat.app.repository.viewModel.MineViewModel
import com.customizebeat.app.utils.AppToast

class MyUpLoadFragment : BaseFragment<FragmentMineChildLayoutBinding, MineViewModel>() {
    private var currentPosition: Int = 0
    private lateinit var rvAdapter: UpLoadListRvAdapter
    private var pageNum: Int = 1
    private val listData: MutableList<WorkUploadEntityItem> = mutableListOf()

    companion object {
        fun newInstance(position: Int): MyUpLoadFragment {
            return MyUpLoadFragment().apply {
                arguments = Bundle().apply {
                    putInt("position", position)
                }
            }
        }
    }

    override fun initView() {
        rvAdapter = UpLoadListRvAdapter(listData)
        binding.mineChildRv.apply {
            layoutManager = LinearLayoutManager(requireActivity()).apply {
                orientation = LinearLayoutManager.VERTICAL
            }
            adapter = rvAdapter
        }
        binding.mineChildRefresh.setEnableLoadMore(true)
        binding.mineChildRefresh.setEnableRefresh(true)
        binding.mineChildRefresh.setOnRefreshListener {
            pageNum = 1
            viewModel?.worksPage(pageNum)
        }
        binding.mineChildRefresh.setOnLoadMoreListener {
            pageNum++
            viewModel?.worksPage(pageNum)
        }
        rvAdapter.setOnItemClickListener { _, _, position ->
            if (listData[position].status == 1) {
                val intent = Intent(requireActivity(), BeatDetailActivity::class.java)
                intent.putExtra("detailId", listData[position].id)
                startActivity(intent)
            } else if (listData[position].status == 2) {
                AppToast.showToast("Parsing failed. Please try again")
            } else if (listData[position].status == 0) {
                AppToast.showToast("Parsing is underway. Please wait")
            }
        }
        rvAdapter.addOnItemChildClickListener(R.id.statusFail) { _, view, childPosition ->
            loadingUtils.showLoading("Re-analysis...")
            viewModel?.reparse(listData[childPosition].id)
        }
    }

    override fun initViewModel() {
        viewModel = ViewModelProvider(requireActivity())[MineViewModel::class.java]
    }

    override fun initData() {
        currentPosition = arguments?.getInt("position", 0) ?: 0
        loadingUtils.loading()
        pageNum = 1
        viewModel?.worksPage(pageNum)
    }

    override fun initLiveData() {
        super.initLiveData()
        viewModel?.myUploadLiveData?.observe(viewLifecycleOwner) {
            loadingUtils.dismiss()
            if (binding.mineChildRefresh.isRefreshing) {
                binding.mineChildRefresh.finishRefresh()
            }
            if (binding.mineChildRefresh.isLoading) {
                if (it.isEmpty() && pageNum > 1) {
                    binding.mineChildRefresh.finishLoadMoreWithNoMoreData()
                } else {
                    binding.mineChildRefresh.finishLoadMore()
                }
            }
            if (pageNum == 1) {
                listData.clear()
            }
            if (it.isNotEmpty()) {
                listData.addAll(it)
            }

            rvAdapter.notifyDataSetChanged()

            if (listData.isEmpty()) {
                binding.emptyView.visibility = View.VISIBLE
            } else {
                binding.emptyView.visibility = View.GONE
            }
        }
        Constant.mineUpLoadRefresh.observe(viewLifecycleOwner) {
            if (it) {
                pageNum = 1
                viewModel?.worksPage(pageNum)
            }
        }
        viewModel?.reparseLiveData?.observe(viewLifecycleOwner) {
            loadingUtils.dismiss()
            if (it.isEmpty()) {
                AppToast.showToast("Re-parsing failed")
            } else {
                AppToast.showToastSuccess("Re-analysis successful")
                pageNum = 1
                viewModel?.worksPage(pageNum)
            }
        }
    }

    override fun initViewBinding(): FragmentMineChildLayoutBinding {
        return FragmentMineChildLayoutBinding.inflate(layoutInflater)
    }

    override fun setUserVisibleHint(isVisibleToUser: Boolean) {
        super.setUserVisibleHint(isVisibleToUser)
        if (isVisibleToUser){
            pageNum = 1
            viewModel?.worksPage(pageNum)
        }
    }
}