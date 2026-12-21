package com.customizebeat.app.fragment

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.customizebeat.app.R
import com.customizebeat.app.activity.BeatDetailActivity
import com.customizebeat.app.activity.MetronomeActivity
import com.customizebeat.app.activity.SearchActivity
import com.customizebeat.app.adapter.HomeListAdapter
import com.customizebeat.app.base.BaseFragment
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.FragemntNewHomeLayoutBinding
import com.customizebeat.app.entity.WorkUploadEntityItem
import com.customizebeat.app.repository.viewModel.MainViewModel
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.CacheUtils
import com.customizebeat.app.utils.click
import com.gyf.immersionbar.ImmersionBar

class HomeNewFragment : BaseFragment<FragemntNewHomeLayoutBinding, MainViewModel>() {
    private lateinit var rvAdapter: HomeListAdapter
    private val list: MutableList<WorkUploadEntityItem> = mutableListOf()
    private var pageNum = 1
    private var clickChildPosition = -1

    companion object {
        // Factory method that wraps argument passing
        fun newInstance(position: Int): HomeNewFragment {
            return HomeNewFragment().apply {
                arguments = Bundle().apply {
                    putInt("position", position)
                }
            }
        }
    }

    override fun initView() {
        rvAdapter = HomeListAdapter(list)
        binding.homeRv.apply {
            layoutManager = LinearLayoutManager(requireActivity()).apply {
                orientation = LinearLayoutManager.VERTICAL
            }
            adapter = rvAdapter
        }
        binding.homeRefresh.setEnableLoadMore(true)
        binding.homeRefresh.setEnableRefresh(true)
        binding.homeRefresh.setOnRefreshListener {
            pageNum = 1
            viewModel?.getHomeList(pageNum)
        }
        binding.homeRefresh.setOnLoadMoreListener {
            pageNum++
            viewModel?.getHomeList(pageNum)
        }
        rvAdapter.setOnItemClickListener { _, _, position ->
            val intent = Intent(requireActivity(), BeatDetailActivity::class.java)
            intent.putExtra("detailId", list[position].id)
            if (list[position].collectible) {
                intent.putExtra("fromSource", Constant.DETAIL_FROM_OTHER)
            }
            startActivity(intent)
        }
        rvAdapter.addOnItemChildClickListener(R.id.favoriteStatus) { _, _, position ->
            clickChildPosition = position
            loadingUtils.loading()
            if (!list[position].collected) {
                viewModel?.addCollect(list[position].id)
            } else {
                viewModel?.cancelCollect(list[position].id)
            }
        }
    }

    override fun initViewModel() {
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]
    }

    override fun initData() {
        if (!CacheUtils.isLogin()) {
            viewModel?.login()
        } else {
            pageNum = 1
            requestListData()
        }
    }

    override fun initLiveData() {
        super.initLiveData()
        viewModel?.loginLiveData?.observe(viewLifecycleOwner) {
            CacheUtils.setLoginToken(it.token)
            requestListData()
        }
        viewModel?.collectOrCancelLiveData?.observe(this) {
            loadingUtils.dismiss()
            if (it == "1") {
                if (clickChildPosition != -1) {
                    list[clickChildPosition].collected = !list[clickChildPosition].collected
                    rvAdapter.notifyItemChanged(clickChildPosition)
                    AppToast.showToastSuccess("Operation successful")
                }
            } else {
                AppToast.showToast("operation failed")
            }

        }
        viewModel?.homeListLiveData?.observe(this) { data ->
            loadingUtils.dismiss()
            if (binding.homeRefresh.isRefreshing) {
                binding.homeRefresh.finishRefresh(true)
            }
            if (binding.homeRefresh.isLoading) {
                if (data != null && data.isEmpty() && pageNum > 1) {
                    binding.homeRefresh.finishLoadMoreWithNoMoreData()
                } else {
                    binding.homeRefresh.finishLoadMore(true)
                }
            }
            if (pageNum == 1) {
                list.clear()
            }
            if (data != null && data.isNotEmpty()) {
                list.addAll(data)
            }
            rvAdapter.notifyDataSetChanged()
            if (list.isEmpty()) {
                binding.emptyView.visibility = View.VISIBLE
            } else {
                binding.emptyView.visibility = View.GONE
            }
        }
    }

    private fun requestListData() {
        loadingUtils.loading()
        viewModel?.getHomeList(pageNum)
    }

    override fun requestHappenError() {
        super.requestHappenError()
        if (binding.homeRefresh.isRefreshing) {
            binding.homeRefresh.finishRefresh(true)
        }
        if (binding.homeRefresh.isLoading) {
            binding.homeRefresh.finishLoadMore(true)
        }
    }

    override fun initListener() {
        super.initListener()
    }

    override fun initViewBinding(): FragemntNewHomeLayoutBinding {
        return FragemntNewHomeLayoutBinding.inflate(layoutInflater)
    }
}