package com.customizebeat.app.adapter

import android.content.Context
import android.view.ViewGroup
import com.blankj.utilcode.util.ConvertUtils
import com.blankj.utilcode.util.SizeUtils
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.chad.library.adapter4.BaseQuickAdapter
import com.chad.library.adapter4.viewholder.QuickViewHolder
import com.customizebeat.app.R
import com.customizebeat.app.entity.WorkUploadEntityItem
import com.customizebeat.app.utils.CommonUtil
import com.customizebeat.app.utils.TimeUtils


class UpLoadListRvAdapter(data: MutableList<WorkUploadEntityItem>) :
    BaseQuickAdapter<WorkUploadEntityItem, QuickViewHolder>(data) {

    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int
    ): QuickViewHolder {
        return QuickViewHolder(R.layout.rv_upload_list_layout, parent)
    }

    override fun onBindViewHolder(
        holder: QuickViewHolder,
        position: Int,
        item: WorkUploadEntityItem?
    ) {
        item?.let {
            Glide.with(context)
                .load(CommonUtil.getImageUrl(it.cover)) // 10% thumbnail
                .thumbnail(0.1f)
                .override(SizeUtils.dp2px(80f), SizeUtils.dp2px(80f)) // Target size
                .transform(
                    RoundedCorners(ConvertUtils.dp2px(10f))
                )
                .placeholder(R.mipmap.item_default_img)
                .error(R.mipmap.item_default_img)
                .into(holder.getView(R.id.itemImage))

            holder.setText(R.id.title, it.name)
                //.setText(R.id.userName, item.authorName)
                .setText(R.id.time, TimeUtils.formatToMonthDay(item.createTime))

            /*if (it.authorName.isNullOrEmpty()) {
                holder.setVisible(R.id.userName, false)
                holder.setVisible(R.id.userIcon, false)
            } else {
                holder.setVisible(R.id.userName, true)
                holder.setVisible(R.id.userIcon, true)
            }*/
            if (item.accessType == 1) {
                holder.setText(R.id.accessType, "Public")
                holder.setVisible(R.id.accessType, true)
            } else if (item.accessType == 2) {
                holder.setText(R.id.accessType, "Private")
                holder.setVisible(R.id.accessType, true)
            }
            when (item.status) {
                0 -> {
                    holder.setGone(R.id.statusLl, false)
                    holder.setGone(R.id.statusTv, false)
                    holder.setGone(R.id.statusFail, true)
                }

                1 -> {
                    holder.setGone(R.id.statusLl, true)
                    holder.setGone(R.id.statusTv, true)
                    holder.setGone(R.id.statusFail, true)
                }

                2 -> {
                    holder.setGone(R.id.statusLl, false)
                    holder.setGone(R.id.statusTv, true)
                    holder.setGone(R.id.statusFail, false)
                }

                else -> {

                }
            }
        }
    }
}
