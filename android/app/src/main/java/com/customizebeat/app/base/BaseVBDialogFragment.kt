package com.customizebeat.app.base

import android.app.Dialog
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentTransaction
import androidx.viewbinding.ViewBinding
import com.customizebeat.app.R

abstract class BaseVBDialogFragment<VB : ViewBinding> : DialogFragment() {

    lateinit var binding: VB

    override fun onCreate(savedInstanceState: Bundle?) {
        setStyle(
            STYLE_NORMAL,
            getStyle()
        )
        super.onCreate(savedInstanceState)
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
            this@BaseVBDialogFragment.isCancelable = getCancelable()
        }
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
        initView()
        super.onViewCreated(view, savedInstanceState)
    }

    override fun onStart() {
        val params = dialog?.window?.attributes
        params?.let {
            it.width = getWidth()
            it.height = getHeight()
            it.gravity = getGravity()
        }
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            decorView.setPadding(0, 0, 0, 0)
            attributes = params as WindowManager.LayoutParams
            getAnim()?.let {
                this.setWindowAnimations(it)
            }
        }

        super.onStart()
    }

    // Initialize view events
    abstract fun initView()

    /**
     * ViewBinding constructor
     *
     * @return viewBinding
     */
    abstract fun initViewBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): VB

    // Default style; animation-related styles can be added
    open fun getStyle(): Int = R.style.BaseDialog

    // Animation
    open fun getAnim(): Int? = null

    // Get width
    open fun getWidth(): Int = ViewGroup.LayoutParams.WRAP_CONTENT

    // Get height
    open fun getHeight(): Int = ViewGroup.LayoutParams.WRAP_CONTENT

    // Center or bottom gravity
    open fun getGravity(): Int = Gravity.TOP

    // Whether it can be canceled
    open fun getCancelable(): Boolean = true


    // Override show to avoid a crash from adding the fragment twice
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

    override fun onDestroy() {
        super.onDestroy()
    }
}