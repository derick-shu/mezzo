package com.customizebeat.app.adapter

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentStatePagerAdapter
import com.customizebeat.app.fragment.HomeNewFragment
import com.customizebeat.app.fragment.MyFavoriteFragment
import com.customizebeat.app.fragment.MyReworksFragment
import com.customizebeat.app.fragment.MyUpLoadFragment

class ViewPagerAdapter(manager: FragmentManager) :
    FragmentStatePagerAdapter(manager) {

    override fun getCount(): Int {
        return 4
    }

    override fun getItem(position: Int): Fragment {
        return when (position) {
            2 -> {
                MyUpLoadFragment.newInstance(position)

            }

            3 -> {
                MyReworksFragment.newInstance(position)
            }

            1 -> {
                MyFavoriteFragment.newInstance(position)

            }

            else -> {
                HomeNewFragment.newInstance(position)
            }
        }
    }
}