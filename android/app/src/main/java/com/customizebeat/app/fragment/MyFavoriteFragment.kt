package com.customizebeat.app.fragment

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.customizebeat.app.activity.BeatDetailActivity
import com.customizebeat.app.adapter.HomeListAdapter
import com.customizebeat.app.base.BaseFragment
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.FragmentMineChildLayoutBinding
import com.customizebeat.app.entity.WorkUploadEntityItem
import com.customizebeat.app.repository.viewModel.MineViewModel

class MyFavoriteFragment : BaseFragment<FragmentMineChildLayoutBinding, MineViewModel>() {
    private var currentPosition: Int = 0
    private lateinit var rvAdapter: HomeListAdapter
    private val list: MutableList<WorkUploadEntityItem> = mutableListOf()
    private var pageNum: Int = 1

    companion object {
        // Factory method that wraps argument passing
        fun newInstance(position: Int): MyFavoriteFragment {
            return MyFavoriteFragment().apply {
                arguments = Bundle().apply {
                    putInt("position", position)
                }
            }
        }
    }

    override fun initView() {
        rvAdapter = HomeListAdapter(list,false)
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
            viewModel?.collectedList(pageNum)
        }
        binding.mineChildRefresh.setOnLoadMoreListener {
            pageNum++
            viewModel?.collectedList(pageNum)
        }
        rvAdapter.setOnItemClickListener { _, _, position ->
            val intent = Intent(requireActivity(), BeatDetailActivity::class.java)
            intent.putExtra("detailId", list[position].id)
            if (!list[position].owner) {
                intent.putExtra("fromSource", Constant.DETAIL_FROM_OTHER)
            }
            startActivity(intent)
        }
    }

    override fun initViewModel() {
        viewModel = ViewModelProvider(this)[MineViewModel::class.java]
    }

    override fun initData() {
        currentPosition = arguments?.getInt("position", 0) ?: 0
        loadingUtils.loading()
        pageNum = 1
        viewModel?.collectedList(pageNum)
    }

    override fun setUserVisibleHint(isVisibleToUser: Boolean) {
        super.setUserVisibleHint(isVisibleToUser)
        if (isVisibleToUser){
            pageNum = 1
            viewModel?.collectedList(pageNum)
        }
    }
    override fun initLiveData() {
        super.initLiveData()
        viewModel?.myCollectionLiveData?.observe(this) {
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
                list.clear()
            }
            if (it.isNotEmpty()) {
                list.addAll(it)
            }

            rvAdapter.notifyDataSetChanged()

            if (list.isEmpty()) {
                binding.emptyView.visibility = View.VISIBLE
            } else {
                binding.emptyView.visibility = View.GONE
            }
        }
    }

    override fun initViewBinding(): FragmentMineChildLayoutBinding {
        return FragmentMineChildLayoutBinding.inflate(layoutInflater)
    }
}