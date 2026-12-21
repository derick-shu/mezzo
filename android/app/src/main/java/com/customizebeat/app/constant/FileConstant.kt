package com.customizebeat.app.constant

import android.net.Uri

object FileConstant {
    private var photoList: MutableList<Uri> = mutableListOf()

    fun getPhotoList(): MutableList<Uri> {
        return photoList
    }
    fun setPhotoList(photoList: MutableList<Uri>) {
        FileConstant.photoList = photoList
    }

    fun clearPhotoList() {
        photoList.clear()
    }
}