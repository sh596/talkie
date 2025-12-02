package com.windnsoft.smartwalkietalkie.Units;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.R;

public class MicViewInFloating extends MicView {

    public MicViewInFloating(Context context) {
        super(context);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();

        int side = Math.min(w, h);
        int left = (w - side) / 2;
        int top  = (h - side) / 2;
        rcBounds.set(left, top, left + side, top + side);

        if (_State == StateEnum.HEARING) {
            if (drTalker != null) {
                drTalker.setBounds(rcBounds);
                drTalker.draw(canvas);
            } else {
                drNoImage.setBounds(rcBounds);
                drNoImage.draw(canvas);
            }
            if (emergency) {
                drEmergency.setBounds(rcBounds);
                drEmergency.draw(canvas);
            }
        }

        Drawable draw = null;
        if (_State == StateEnum.WAIT)
            draw = drWait;
        else if (_State == StateEnum.REQUEST)
            draw = drRequest;
        else if (_State == StateEnum.TALKING)
            draw = drTalking;
        else if (_State == StateEnum.HEARING)
            draw = drHearing;
        draw.setBounds(rcBounds);
        draw.draw(canvas);


        if (showCountdown) {
            WsLog.w("width:"+pWidth+" height:"+pHeight);
            Paint paint = new Paint();
            paint.setTextSize(pWidth/10*6);
            paint.setColor(Color.RED);
            paint.setAntiAlias(false);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.create((String)null, Typeface.BOLD));
            canvas.drawText(countdownNumber, pWidth/2, pHeight/10*7, paint);
        }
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
        drWait = getResources().getDrawable(R.drawable.mike_wait_floating);
        drRequest = getResources().getDrawable(R.drawable.mike_request_floating);
        drTalking = getResources().getDrawable(R.drawable.mike_talking_floating);
        drHearing = getResources().getDrawable(R.drawable.mike_hearing_floating);
        drEmergency = getResources().getDrawable(R.drawable.img_emergency);

        drTalker = null;
        drNoImage = getResources().getDrawable(R.drawable.img_empty_myphoto);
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

    public MicViewInFloating setState(StateEnum state, boolean forceUpdateUi) {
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

    public MicViewInFloating setTalkerPicture(Drawable talker) {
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
