package com.customizebeat.app.adapter

import android.net.Uri
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.chad.library.adapter4.dragswipe.QuickDragAndSwipe

class PhotoDragQuick(val imageList: MutableList<Uri>): QuickDragAndSwipe() {

    override fun getMovementFlags(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder
    ): Int {
        return if (imageList[viewHolder.absoluteAdapterPosition].toString().isEmpty()){
            makeMovementFlags(0, 0)
        } else {
            super.getMovementFlags(recyclerView, viewHolder)
        }
    }
}