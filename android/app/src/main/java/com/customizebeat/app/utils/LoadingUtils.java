package com.customizebeat.app.utils;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.AnimationDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.customizebeat.app.R;


/**
 * Created by admin on 2017/12/25.
 */

public class LoadingUtils extends Dialog {
    private Context mContext;
    private ImageView loadImg;
    private AnimationDrawable mDrawable;
    private TextView loadingTv;
    private Boolean isCancelDialog = true;

    public LoadingUtils(Context context) {
        this(context, R.style.progress_dialog);
    }

    public LoadingUtils(Context context, Boolean isCancel) {
        this(context, R.style.progress_dialog);
        isCancelDialog = isCancel;
    }

    public LoadingUtils(Context context, int themeResId) {
        super(context, themeResId);
        this.mContext = context;
        initView();
    }

    private void initView() {
        View view = LayoutInflater.from(mContext).inflate(R.layout.loading_view, null);
        loadingTv = view.findViewById(R.id.loadingTv);
        setContentView(view);
        getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        setCanceledOnTouchOutside(isCancelDialog);
        loadImg = view.findViewById(R.id.load_img);
        loadImg.setImageResource(R.drawable.loading_dialog);
        mDrawable = ((AnimationDrawable) loadImg.getDrawable());
        mDrawable.start();
    }

    public void loading() {
        if (mDrawable != null) {
            mDrawable.start();
        }
        loadingTv.setVisibility(View.GONE);
        show();
    }

    public void showLoading(String title) {
        if (mDrawable != null) {
            mDrawable.start();
        }
        loadingTv.setVisibility(View.VISIBLE);
        loadingTv.setText(title);
        show();
    }

    @Override
    public void dismiss() {
        if (mDrawable != null) {
            mDrawable.stop();
        }
        super.dismiss();
    }
}
