package com.example.soft;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;

public class ScannerOverlayView extends View {

    private Paint paint;
    private Rect framingRect;

    public ScannerOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        paint = new Paint();
        paint.setColor(Color.GREEN);
        paint.setStyle(Paint.Style.STROKE);
        // espessura do retângulo
        int strokeWidth = 6;
        paint.setStrokeWidth(strokeWidth);
        paint.setAntiAlias(true);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        int centerX = getWidth() / 2;
        int centerY = getHeight() / 2;

        // largura do retângulo
        int rectWidth = 500;
        int left = centerX - rectWidth / 2;
        // altura do retângulo
        int rectHeight = 100;
        int top = centerY - rectHeight / 2;
        int right = centerX + rectWidth / 2;
        int bottom = centerY + rectHeight / 2;

        canvas.drawRect(left, top, right, bottom, paint);
    }


    public Rect getFramingRect() {
       if (framingRect == null) {
           int centerX = getWidth() / 2;
           int centerY = getHeight() / 2;

           int rectWidth = (int) (getWidth() * 0.7);
           int rectHeight = (int) (getHeight() * 0.25);

           int left = centerX - rectWidth / 2;
           int top = centerY - rectHeight / 2;
           int right = centerX + rectWidth / 2;
           int bottom = centerY + rectHeight / 2;

           framingRect = new Rect(left, top, right, bottom);

       }
       return framingRect;
    }
}