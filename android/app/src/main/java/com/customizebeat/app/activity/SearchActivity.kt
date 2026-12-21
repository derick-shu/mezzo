package com.customizebeat.app.activity

import android.content.Intent
import android.view.View
import android.widget.TextView
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.blankj.utilcode.util.ConvertUtils
import com.blankj.utilcode.util.GsonUtils
import com.blankj.utilcode.util.KeyboardUtils
import com.blankj.utilcode.util.SPUtils
import com.customizebeat.app.R
import com.customizebeat.app.adapter.HomeListAdapter
import com.customizebeat.app.base.BaseActivity
import com.customizebeat.app.constant.Constant
import com.customizebeat.app.databinding.ActivitySearchBinding
import com.customizebeat.app.entity.WorkUploadEntityItem
import com.customizebeat.app.repository.viewModel.MainViewModel
import com.customizebeat.app.utils.AppToast
import com.customizebeat.app.utils.click
import com.customizebeat.app.utils.dialog.SelectSearchModeDialog
import com.customizebeat.app.utils.gone
import com.customizebeat.app.utils.visible
import com.google.gson.reflect.TypeToken
import com.gyf.immersionbar.ImmersionBar
import com.smallmarker.tagflowlayout.TagFlowAdapter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchActivity : BaseActivity<ActivitySearchBinding, MainViewModel>() {
    private lateinit var rvAdapter: HomeListAdapter
    private val list: MutableList<WorkUploadEntityItem> = mutableListOf()
    private lateinit var historyAdapter: TagFlowAdapter<String>
    private var searchModePosition: Int = 0
    private var historyList = mutableListOf<String>()
    private var searchDialog: SelectSearchModeDialog? = null
    private var searchJon: Job? = null
    private var pageNum = 1
    private var clickChildPosition = -1

    override fun initViewBinding(): ActivitySearchBinding {
        return ActivitySearchBinding.inflate(layoutInflater)
    }

    override fun initView() {
        binding.topViewSpace.apply {
            layoutParams = layoutParams.apply {
                height = ImmersionBar.getStatusBarHeight(this@SearchActivity)
            }
        }
        KeyboardUtils.showSoftInput(binding.inputContent)
        binding.headerBar.headerTitle.text = "Search"
        rvAdapter = HomeListAdapter(list)
        binding.searchRv.apply {
            layoutManager = LinearLayoutManager(this@SearchActivity).apply {
                orientation = LinearLayoutManager.VERTICAL
            }
            adapter = rvAdapter
        }
        rvAdapter.addOnItemChildClickListener(R.id.favoriteStatus) { _, _, position ->
            clickChildPosition = position
            KeyboardUtils.hideSoftInput(binding.inputContent)
            loadingUtils.loading()
            if (!list[position].collected) {
                viewModel?.addCollect(list[position].id)
            } else {
                viewModel?.cancelCollect(list[position].id)
            }
        }
        rvAdapter.setOnItemClickListener { _, _, position ->
            KeyboardUtils.hideSoftInput(binding.inputContent)
            val intent = Intent(this@SearchActivity, BeatDetailActivity::class.java)
            intent.putExtra("detailId", list[position].id)
            if (list[position].collectible) {
                intent.putExtra("fromSource", Constant.DETAIL_FROM_OTHER)
            }
            startActivity(intent)
        }
        binding.searchRefresh.setEnableLoadMore(true)
        binding.searchRefresh.setEnableRefresh(true)
        binding.searchRefresh.setOnRefreshListener {
            if (binding.inputContent.text.trim().toString().isNotEmpty()) {
                pageNum = 1
                viewModel?.searchMusicPage(
                    pageNum,
                    if (searchModePosition == 0) 1 else 2,
                    binding.inputContent.text.trim().toString()
                )
            }
        }
        binding.searchRefresh.setOnLoadMoreListener {
            if (binding.inputContent.text.trim().toString().isNotEmpty()) {
                pageNum++
                viewModel?.searchMusicPage(
                    pageNum,
                    if (searchModePosition == 0) 1 else 2,
                    binding.inputContent.text.trim().toString()
                )
            }
        }

        historyAdapter = TagFlowAdapter.create(historyList) {
            setView { parent, position, t ->
                TextView(parent.context).apply {
                    text = t
                    setBackgroundResource(R.drawable.history_item_bg_shape)
                    setPadding(
                        ConvertUtils.dp2px(12f),
                        ConvertUtils.dp2px(4f),
                        ConvertUtils.dp2px(12f),
                        ConvertUtils.dp2px(4f)
                    )
                }
            }
        }
        binding.historyLayout.adapter = historyAdapter
        binding.historyLayout.setOnTagClickListener { _, position, _ ->
            binding.inputContent.setText(historyList[position])
            binding.inputContent.setSelection(historyList[position].length)
            startSearchList(historyList[position])
        }
        binding.inputContent.addTextChangedListener { text ->
            searchJon?.cancel()
            searchJon = lifecycleScope.launch {
                delay(600)
                if (text != null && text.trim().toString().isNotEmpty()) {
                    // Start search
                    binding.historyLl.gone()
                    binding.historyLayout.gone()
                    binding.searchRefresh.visible()
                    startSearchList(text.trim().toString())
                } else {
                    binding.historyLl.visible()
                    binding.historyLayout.visible()
                    binding.searchRefresh.gone()
                }
            }
        }
    }

    private fun startSearchList(text: String) {
        if (text.isEmpty()) {
            showHistory(false)
        } else {
            binding.historyLayout.gone()
            binding.historyLl.gone()
            binding.emptyView.gone()
            if (!historyList.contains(text)){
                historyList.add(text)
            }
            historyAdapter.notifyDataSetChange()
            pageNum = 1
            viewModel?.searchMusicPage(pageNum, if (searchModePosition == 0) 1 else 2, text)
        }
    }

    override fun initLiveData() {
        viewModel?.searchListLiveData?.observe(this) { data ->
            loadingUtils.dismiss()
            if (binding.searchRefresh.isRefreshing) {
                binding.searchRefresh.finishRefresh(true)
            }
            if (binding.searchRefresh.isLoading) {
                if (data != null && data.isEmpty() && pageNum > 1) {
                    binding.searchRefresh.finishLoadMoreWithNoMoreData()
                } else {
                    binding.searchRefresh.finishLoadMore(true)
                }
            }
            if (pageNum == 1) {
                list.clear()
            }
            if (data != null && data.isNotEmpty()) {
                list.addAll(data)
            }
            rvAdapter.notifyDataSetChanged()
            binding.historyLayout.gone()
            binding.historyLl.gone()
            if (list.isEmpty()) {
                binding.emptyView.visibility = View.VISIBLE
            } else {
                binding.emptyView.visibility = View.GONE
            }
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
    }

    override fun initData() {
        showHistory(true)
    }

    private fun showHistory(showCache: Boolean) {
        val historyContent: String = SPUtils.getInstance().getString("searchHistory", "")
        if (historyContent.isEmpty()) {
            binding.historyLl.gone()
            binding.historyLayout.gone()
        } else {
            binding.historyLl.visible()
            binding.historyLayout.visible()
            binding.emptyView.gone()
            if (showCache) {
                historyList.clear()
                historyList.addAll(
                    GsonUtils.fromJson<MutableList<String>>(
                        historyContent,
                        object : TypeToken<MutableList<String>>() {}.type
                    )
                )
            }
            historyAdapter.notifyDataSetChange()
        }
    }

    override fun initViewModel() {
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
    }

    override fun initListener() {
        binding.headerBar.backAction.click {
            finish()
        }
        binding.apply {
            selectMode.click {
                selectSearchMode()
            }
            selectModeIcon.click {
                selectSearchMode()
            }
            deleteHistory.click {
                SPUtils.getInstance().put("searchHistory", "")
                historyList.clear()
                historyAdapter.notifyDataSetChange()
                AppToast.showToast("Deleted")
            }
            searchBtn.click {
                if (binding.inputContent.text.trim().isEmpty()) {
                    AppToast.showToast("Please enter a search keyword")
                    return@click
                }
                startSearchList(binding.inputContent.text.trim().toString())
            }
        }

    }

    private fun selectSearchMode() {
        KeyboardUtils.hideSoftInput(binding.inputContent)
        searchDialog = SelectSearchModeDialog(
            selectPosition = searchModePosition,
            positiveOnClick = {
                searchModePosition = it
                if (searchModePosition == 0) {
                    binding.selectMode.text = "author"
                } else {
                    binding.selectMode.text = "title"
                }
                if (binding.inputContent.text.trim().toString().isNotEmpty()) {
                    pageNum = 1
                    viewModel?.searchMusicPage(
                        pageNum,
                        if (searchModePosition == 0) 1 else 2,
                        binding.inputContent.text.trim().toString()
                    )
                }
            })
        searchDialog?.show(supportFragmentManager, "search_mode_dialog")
    }

    override fun onPause() {
        super.onPause()
        searchDialog?.dismiss()
    }

    override fun onDestroy() {
        SPUtils.getInstance().put("searchHistory", GsonUtils.toJson(historyList))
        KeyboardUtils.hideSoftInput(binding.inputContent)
        super.onDestroy()
    }

}