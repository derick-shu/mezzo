package com.customizebeat.app.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseQuickAdapter
import com.customizebeat.app.R
import com.customizebeat.app.databinding.RvBeatDetailLayoutBinding
import com.customizebeat.app.entity.BeatPage

class BeatDetailRvAdapter(
    dataList: MutableList<BeatPage>,
    val clickMoreListener: ClickMoreListener
) :
    BaseQuickAdapter<BeatPage, BeatDetailRvAdapter.BeatDetailVH>(dataList) {

    class BeatDetailVH(
        parent: ViewGroup,
        val binding: RvBeatDetailLayoutBinding = RvBeatDetailLayoutBinding.inflate(
            LayoutInflater.from(
                parent.context
            ), parent, false
        )
    ) : RecyclerView.ViewHolder(binding.root)


    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int
    ): BeatDetailVH {
        return BeatDetailVH(parent)
    }

    override fun onBindViewHolder(holder: BeatDetailVH, position: Int, item: BeatPage?) {
        item?.let {
            holder.binding.apply {
                beatPage.text = "Page ${it.page}"
            }
            val itemAdapter = BeatDetailRvItemAdapter(it.beatList)
            holder.binding.itemRv.apply {
                layoutManager = LinearLayoutManager(context).apply {
                    orientation = LinearLayoutManager.VERTICAL
                }
                adapter = itemAdapter
            }
            itemAdapter.addOnItemChildClickListener(R.id.itemLl) { _, view, childPosition ->
                if (view.findViewById<ImageView>(R.id.selectImg).visibility == View.VISIBLE) {
                    it.beatList[childPosition].select = !it.beatList[childPosition].select
                    itemAdapter.notifyItemChanged(childPosition)
                } else {
                    clickMoreListener.itemClick(position, childPosition)
                }
            }
            itemAdapter.addOnItemChildClickListener(R.id.beatMore) { _, _, childPosition ->
                // Tap more
                clickMoreListener.clickMore(position, childPosition)
            }
        }
    }

    interface ClickMoreListener {
        fun clickMore(parentPosition: Int, childPosition: Int)

        fun itemClick(parentPosition: Int, childPosition: Int)
    }
}