package com.customizebeat.app.adapter

import android.content.Context
import android.view.ViewGroup
import com.blankj.utilcode.util.ConvertUtils
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.chad.library.adapter4.BaseQuickAdapter
import com.chad.library.adapter4.viewholder.QuickViewHolder
import com.customizebeat.app.R


class DetailPageVpAdapter(photoList: MutableList<String>) :
    BaseQuickAdapter<String, QuickViewHolder>(photoList) {

    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int
    ): QuickViewHolder {
        return QuickViewHolder(R.layout.detail_page_vp_layout, parent)
    }

    override fun onBindViewHolder(holder: QuickViewHolder, position: Int, item: String?) {
        item?.let {
            Glide.with(context)
                .load(it)
                .transform(
                    CenterCrop(),
                    RoundedCorners(ConvertUtils.dp2px(4f))
                )
                .error(R.mipmap.item_default_img)
                .placeholder(R.mipmap.item_default_img)
                .into(holder.getView(R.id.pageImage))
        }
    }

}
