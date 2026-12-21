package com.customizebeat.app.adapter

import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import com.blankj.utilcode.util.ConvertUtils
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.chad.library.adapter4.BaseQuickAdapter
import com.chad.library.adapter4.viewholder.QuickViewHolder
import com.customizebeat.app.R


class TakePhotoListAdapter(photoList: MutableList<Uri>) : BaseQuickAdapter<Uri, QuickViewHolder>(photoList) {

    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int
    ): QuickViewHolder {
        return QuickViewHolder(R.layout.rv_take_photo_list_layout, parent)
    }

    override fun onBindViewHolder(holder: QuickViewHolder, position: Int, item: Uri?) {
        item?.let {
            Glide.with(context)
                .load(it)
                .into(holder.getView(R.id.photoImg))
        }
    }

}