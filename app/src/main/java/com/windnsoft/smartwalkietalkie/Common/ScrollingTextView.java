package com.windnsoft.smartwalkietalkie.Common;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.widget.TextView;

import com.windnsoft.smartwalkietalkie.R;

public class ScrollingTextView extends TextView {

    private float textWidth;
    private float viewWidth;
    private float currentX = 0;
    private float speed = 4.0f;
    private boolean isScrolling = false;
    private Paint paint;
    private String text = "";
    private float baseline;
    private float gap = 0;

    public ScrollingTextView(Context context) {
        super(context);
        init(context, null);
    }

    public ScrollingTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public ScrollingTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(Context context, AttributeSet attrs) {
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.ScrollingTextView);
            a.recycle();
        }
    }

    private void calculateMeasurement() {
        if (getText() == null) return;
        
        paint = getPaint();
        text = getText().toString();
        textWidth = paint.measureText(text);
        viewWidth = getWidth();
        gap = paint.measureText("    ");

        if (viewWidth > 0 && textWidth > viewWidth) {
            isScrolling = true;
            // 텍스트가 왼쪽(0)부터 시작해서 왼쪽으로 흐르도록 설정
            currentX = 0; 
            
            Paint.FontMetrics fontMetrics = paint.getFontMetrics();
            float distance = (fontMetrics.bottom - fontMetrics.top) / 2 - fontMetrics.bottom;
            baseline = getHeight() / 2f + distance;
            
            invalidate();
        } else {
            isScrolling = false;
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        calculateMeasurement();
    }

    @Override
    protected void onTextChanged(CharSequence text, int start, int lengthBefore, int lengthAfter) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter);
        calculateMeasurement();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!isScrolling) {
            super.onDraw(canvas);
            return;
        }

        // 스크롤 모드: 직접 그리기
        // Paint 속성을 현재 텍스트뷰 설정에 맞춤
        paint.setColor(getCurrentTextColor());
        paint.setTextAlign(Paint.Align.LEFT);

        canvas.drawText(text, currentX, baseline, paint);
        canvas.drawText(text, currentX + textWidth + gap, baseline, paint);

        currentX -= speed;

        // 텍스트가 완전히 왼쪽으로 사라지면 위치 재조정 (연속 스크롤)
        if (currentX < -(textWidth + gap)) {
            currentX += (textWidth + gap);
        }

        invalidate();
    }
    
    public void setSpeed(float speed) {
        this.speed = speed;
        if (isScrolling) invalidate();
    }
    
    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus) {
            calculateMeasurement();
        }
    }
}