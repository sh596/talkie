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

public class MicView extends View {

    public enum StateEnum {
        WAIT, REQUEST, TALKING, HEARING
    }

    Context ctx;

    int pWidth = 0, pHeight = 0;

    StateEnum _State = StateEnum.WAIT;
    Drawable drWait, drRequest, drTalking, drHearing;
    Drawable drTalker;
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
                drTalker.setBounds(imgBounds);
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
        if (draw != null) {
            draw.setBounds(rcBounds);
        }
        if (draw != null) {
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
        drTalking = getResources().getDrawable(R.drawable.mike_talking);
        drHearing = getResources().getDrawable(R.drawable.mike_hearing);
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
