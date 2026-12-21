package com.customizebeat.app.adapter

import android.content.Context
import android.view.ViewGroup
import com.blankj.utilcode.util.ConvertUtils
import com.blankj.utilcode.util.SizeUtils
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.chad.library.adapter4.BaseQuickAdapter
import com.chad.library.adapter4.viewholder.QuickViewHolder
import com.customizebeat.app.R
import com.customizebeat.app.entity.WorkUploadEntityItem
import com.customizebeat.app.utils.CommonUtil
import com.customizebeat.app.utils.TimeUtils


class HomeListAdapter(
    list: MutableList<WorkUploadEntityItem>,
    private val showCollection: Boolean = true
) :
    BaseQuickAdapter<WorkUploadEntityItem, QuickViewHolder>(list) {

    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int
    ): QuickViewHolder {
        return QuickViewHolder(R.layout.rv_home_list_layout, parent)
    }

    override fun onBindViewHolder(
        holder: QuickViewHolder,
        position: Int,
        item: WorkUploadEntityItem?
    ) {

        item?.let {
            Glide.with(context)
                .load(
                    CommonUtil.getImageUrl(it.cover)
                )
                .override(SizeUtils.dp2px(80f), SizeUtils.dp2px(80f)) // Target size
                .placeholder(R.mipmap.item_default_img)
                .error(R.mipmap.item_default_img)
                .transform(
                    CenterCrop(),
                    RoundedCorners(ConvertUtils.dp2px(10f))
                )
                .into(holder.getView(R.id.itemImage))

            holder.setText(R.id.title, it.name)
                .setText(R.id.userName, item.authorName)
                .setText(R.id.time, TimeUtils.formatToMonthDay(item.createTime))
            if (showCollection) {
                if (item.collectible) {
                    holder.setVisible(R.id.favoriteStatus, true)
                    if (item.collected) {
                        holder.setImageResource(R.id.favoriteStatus, R.mipmap.favorites_selected)
                    } else {
                        holder.setImageResource(R.id.favoriteStatus, R.mipmap.favorites_normal)
                    }
                } else {
                    holder.setVisible(R.id.favoriteStatus, false)
                }
            } else {
                holder.setVisible(R.id.favoriteStatus, false)
            }
        }
    }

}
