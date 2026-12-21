package com.customizebeat.app.utils.dialog

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentTransaction
import androidx.viewbinding.ViewBinding
import com.customizebeat.app.R
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

abstract class BaseBottomDialogFragment<VB : ViewBinding> : BottomSheetDialogFragment() {

    lateinit var binding: VB

    override fun onCreate(savedInstanceState: Bundle?) {
        setStyle(
            STYLE_NORMAL,
            getStyle()
        )
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = initViewBinding(inflater, container, savedInstanceState)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initData()
        initView()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return super.onCreateDialog(savedInstanceState).apply {
            setOnKeyListener { _, keyCode, _ ->
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    return@setOnKeyListener getCancelable().not()
                }
                false
            }
            setCanceledOnTouchOutside(getCancelable())
            setCancelable(getCancelable())
            this@BaseBottomDialogFragment.isCancelable = getCancelable()
        }
    }

    override fun onStart() {
        val params = dialog?.window?.attributes.apply {
            this?.height = getHeight()
        }
        dialog?.window?.attributes = params as WindowManager.LayoutParams
        dialog?.window?.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            ?.apply {
                background = ColorDrawable(Color.WHITE)
            }
        super.onStart()
    }


    override fun show(manager: FragmentManager, tag: String?) {
        try {
            val transaction: FragmentTransaction = manager.beginTransaction()
            val fragment: Fragment? = manager.findFragmentByTag(tag)
            fragment?.let {
                if (fragment is DialogFragment) {
                    fragment.dismiss()
                }
                transaction.remove(fragment)
            }
            transaction.commitAllowingStateLoss()
            super.show(manager, tag)
        } catch (e: Exception) {
        }
    }

    abstract fun initViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): VB

    abstract fun initData()

    abstract fun initView()

    open fun getStyle(): Int = R.style.BaseBottomDialog

    open fun getCancelable(): Boolean = true

    open fun getHeight(): Int = ViewGroup.LayoutParams.WRAP_CONTENT
}