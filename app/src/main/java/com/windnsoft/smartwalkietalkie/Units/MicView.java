package com.windnsoft.smartwalkietalkie.Units;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.nostra13.universalimageloader.core.ImageLoader;
import com.nostra13.universalimageloader.core.listener.SimpleImageLoadingListener;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.ImageLoaderInit;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.R;

public class MicView extends View {

    public enum StateEnum {
        WAIT, REQUEST, TALKING, HEARING
    }

    Context ctx;

    int pWidth = 0, pHeight = 0;

    StateEnum _State = StateEnum.WAIT;
    Drawable drWait, drRequest, drTalking, drHearing;
    Drawable drTalker;
    Drawable drMy;
    Drawable drNoImage;
    Drawable drEmergency;

    Rect rcBounds = new Rect();
    Rect imgBounds = new Rect();

    boolean emergency = false;
    boolean showCountdown = false;
    String countdownNumber = "";

    public MicView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);

        ctx = context;

        initDrawables();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();

        int side = Math.min(w, h);
        int left = (w - side) / 2;
        int top  = (h - side) / 2;
        rcBounds.set(left, top, left + side, top + side);
        float cmToPx = 0.5f * getResources().getDisplayMetrics().xdpi / 2.54f;
        int value = Math.round(cmToPx);
        imgBounds.set(left+value, top+value, left + side-value, top + side-value);

        if (_State == StateEnum.HEARING) {
            if (drTalker != null) {
                drawCenterCrop(canvas, drTalker, imgBounds);
            } else {
                drawCenterCrop(canvas, drNoImage, imgBounds);
            }
            if (emergency) {
                drEmergency.setBounds(rcBounds);
                drEmergency.draw(canvas);
            }
        } else if (_State == StateEnum.TALKING) {
            if (drMy != null) {
                drawCenterCrop(canvas, drMy, imgBounds);
            } else {
                drawCenterCrop(canvas, drNoImage, imgBounds);
            }
        }

        Drawable draw = null;
        if (_State == StateEnum.WAIT)
            draw = drWait;
        else if (_State == StateEnum.REQUEST)
            draw = drRequest;
        else if (_State == StateEnum.TALKING){
            draw = drTalking;
        } else if (_State == StateEnum.HEARING)
            draw = drHearing;
        if (draw != null) {
            draw.setBounds(rcBounds);
            draw.draw(canvas);
        }


        if (showCountdown) {
            WsLog.w("width:"+pWidth+" height:"+pHeight);
            Paint paint = new Paint();
            paint.setTextSize(pWidth/10*4);
            paint.setColor(Color.RED);
            paint.setAntiAlias(false);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create((String)null, Typeface.BOLD));
            canvas.drawText(countdownNumber, pWidth/2, pHeight/10*7, paint);
        }

        super.onDraw(canvas);
    }

    protected void drawCenterCrop(Canvas canvas, Drawable drawable, Rect bounds) {
        if (drawable == null) return;

        canvas.save();
        canvas.clipRect(bounds);

        int dWidth = drawable.getIntrinsicWidth();
        int dHeight = drawable.getIntrinsicHeight();

        if (dWidth <= 0 || dHeight <= 0) {
            drawable.setBounds(bounds);
            drawable.draw(canvas);
            canvas.restore();
            return;
        }

        int vWidth = bounds.width();
        int vHeight = bounds.height();

        float scale;
        float dx = 0, dy = 0;

        if (dWidth * vHeight > vWidth * dHeight) {
            scale = (float) vHeight / (float) dHeight;
            dx = (vWidth - dWidth * scale) * 0.5f;
        } else {
            scale = (float) vWidth / (float) dWidth;
            dy = (vHeight - dHeight * scale) * 0.5f;
        }

        canvas.translate(bounds.left, bounds.top);
        canvas.translate(dx, dy);
        canvas.scale(scale, scale);

        drawable.setBounds(0, 0, dWidth, dHeight);
        drawable.draw(canvas);

        canvas.restore();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        pWidth = MeasureSpec.getSize(widthMeasureSpec);
        pHeight = MeasureSpec.getSize(heightMeasureSpec);

        if (pWidth != 0 && pHeight != 0) {
            this.setMeasuredDimension(pWidth, pHeight);
        }

        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    void initDrawables() {
        drWait = getResources().getDrawable(R.drawable.mike_wait);
        drRequest = getResources().getDrawable(R.drawable.mike_request);
        drTalking = getResources().getDrawable(R.drawable.mike_hearing_color);
        drHearing = getResources().getDrawable(R.drawable.mike_hearing_color);
        drEmergency = getResources().getDrawable(R.drawable.img_emergency);
        String picUrl = SharedPreferencesCache.getCurrentUser().user_picture;
        ImageLoaderInit.initIfNeeded(getContext());
        if (picUrl != null && !picUrl.isEmpty()) {
            ImageLoader.getInstance().loadImage(GlobalVars.GetUserPictureFullPath(picUrl), new SimpleImageLoadingListener() {
                @Override
                public void onLoadingComplete(String imageUri, View v, Bitmap loadedImage) {
                    super.onLoadingComplete(imageUri, v, loadedImage);
                    drMy = new BitmapDrawable(getResources(), loadedImage);
                }
            });
        }
        drTalker = null;
        drNoImage = getResources().getDrawable(R.drawable.logo);
    }

    void releaseDrawables() {
        drWait = null;
        drRequest = null;
        drTalking = null;
        drHearing = null;

        drTalker = null;
    }

    synchronized public StateEnum getState() {
        synchronized (_State) {
            return _State;
        }
    }

    public MicView setState(StateEnum state, boolean forceUpdateUi) {
//        if (this.State == state)
//            return this;
        synchronized (_State) {
            this._State = state;
        }
        WsLog.d("MicView#State " + state + " /" + Thread.currentThread());
        if (forceUpdateUi)
            invalidate(0, 0, getWidth(), getHeight());
        WsLog.d("MicView#State " + state + " /" + Thread.currentThread() + " END ");
        return this;
    }

    public MicView setTalkerPicture(Drawable talker) {
//        if (this.State != StateEnum.HEARING)
//            return this;

        WsLog.d("MicView#TalkerPicture " + talker + "/ " + Thread.currentThread());
        this.drTalker = talker;
        invalidate();
        WsLog.d("MicView#TalkerPicture " + talker + "/ " + Thread.currentThread() + " END");
        return this;
    }

    public void showEmergency(boolean em) {
        this.emergency = em;
        invalidate();
    }

    public void setCountDown(boolean show, String number) {
        this.showCountdown = show;
        this.countdownNumber = number;
    }
}
