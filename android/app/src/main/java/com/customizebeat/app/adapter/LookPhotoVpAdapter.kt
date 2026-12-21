package com.customizebeat.app.adapter

import android.content.Context
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.chad.library.adapter4.BaseQuickAdapter
import com.chad.library.adapter4.viewholder.QuickViewHolder
import com.customizebeat.app.R
import com.customizebeat.app.utils.CommonUtil


class LookPhotoVpAdapter(photoList: MutableList<String>) :
    BaseQuickAdapter<String, QuickViewHolder>(photoList) {

    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int
    ): QuickViewHolder {
        return QuickViewHolder(R.layout.look_photo_vp_layout, parent)
    }

    override fun onBindViewHolder(holder: QuickViewHolder, position: Int, item: String?) {
        item?.let {
            Glide.with(context)
                .load(CommonUtil.getImageUrl(it))
                .error(R.mipmap.item_default_img)
                .placeholder(R.mipmap.item_default_img)
                .into(holder.getView(R.id.lookPhotoImg))
        }
    }

}
