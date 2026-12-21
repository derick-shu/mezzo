package com.customizebeat.app.adapter

import android.content.Context
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import com.blankj.utilcode.util.ConvertUtils
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.chad.library.adapter4.BaseQuickAdapter
import com.chad.library.adapter4.dragswipe.listener.DragAndSwipeDataCallback
import com.chad.library.adapter4.viewholder.QuickViewHolder
import com.customizebeat.app.R

class PublishImageRvAdapter(val imageList: List<Uri>) :
    BaseQuickAdapter<Uri, QuickViewHolder>(imageList),
    DragAndSwipeDataCallback {
    override fun onBindViewHolder(holder: QuickViewHolder, position: Int, item: Uri?) {
        item?.let {
            if (it.toString().isEmpty()) {
                Glide.with(context)
                    .load(R.mipmap.photo_add)
                    .into(holder.getView(R.id.publishImg))
                holder.getView<ImageView>(R.id.photoDelete).visibility = View.GONE
            } else {
                Glide.with(context)
                    .load(it)
                    .transform(
                        RoundedCorners(ConvertUtils.dp2px(8f))
                    )
                    .into(holder.getView(R.id.publishImg))
                holder.getView<ImageView>(R.id.photoDelete).visibility = View.VISIBLE
            }

        }
    }

    override fun onCreateViewHolder(
        context: Context,
        parent: ViewGroup,
        viewType: Int
    ): QuickViewHolder {
        return QuickViewHolder(R.layout.rv_publish_img_layout, parent)
    }

    override fun dataMove(fromPosition: Int, toPosition: Int) {
        if (imageList[toPosition].toString().isEmpty()) {

        } else {
            move(fromPosition, toPosition)
        }
    }

    override fun dataRemoveAt(position: Int) {
        removeAt(position)
    }
}