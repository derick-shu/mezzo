package com.customizebeat.app.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.BaseQuickAdapter
import com.customizebeat.app.R
import com.customizebeat.app.databinding.RvBeatDetailItemLayoutBinding
import com.customizebeat.app.entity.Beat

class BeatDetailRvItemAdapter(val dataList: List<Beat>) :
    BaseQuickAdapter<Beat, BeatDetailRvItemAdapter.BeatDetailItemVH>(dataList) {

    class BeatDetailItemVH(
        parent: ViewGroup,
        val binding: RvBeatDetailItemLayoutBinding = RvBeatDetailItemLayoutBinding.inflate(
            LayoutInflater.from(
                parent.context
            ), parent, false
        )
    ) : RecyclerView.ViewHolder(binding.root)


    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int
    ): BeatDetailItemVH {
        return BeatDetailItemVH(parent)
    }

    override fun onBindViewHolder(holder: BeatDetailItemVH, position: Int, item: Beat?) {
        item?.let {
            holder.binding.beatNum.text = "${it.sort}"
            if (item.canEditor) {
                holder.binding.selectImg.visibility = ViewGroup.VISIBLE
            } else {
                holder.binding.selectImg.visibility = ViewGroup.GONE
            }
            if (item.select) {
                holder.binding.selectImg.setImageResource(R.mipmap.selected)
            } else {
                holder.binding.selectImg.setImageResource(R.mipmap.normal)
            }
            holder.binding.beatPaiNum.text="${it.beat}/${it.note}"
            holder.binding.beatBpm.text="BPM=${it.bpm}"
            holder.binding.beatLoopTv.text="${it.loops}"
            if (it.isPlaying){
                holder.binding.contentLl.setBackgroundResource(R.drawable.beat_detail_item_bg_play_shape)
            } else {
                holder.binding.contentLl.setBackgroundResource(R.drawable.beat_detail_item_bg_shape)
            }
        }
    }
}