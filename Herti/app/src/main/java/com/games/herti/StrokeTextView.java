package com.games.herti;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.TextPaint;
import android.util.AttributeSet;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;

public class StrokeTextView extends androidx.appcompat.widget.AppCompatTextView {

    private int strokeColor = R.color.black;
    private float strokeWidth = 5f;

    public StrokeTextView(Context context) {
        super(context);
    }

    public StrokeTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public StrokeTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        TextPaint paint = getPaint();
        int originalColor = getCurrentTextColor();

        paint.setStyle(Paint.Style.STROKE);

        float fontSize = getTextSize();
        float strokeWidth = (fontSize * 5) / 100f;
        paint.setStrokeWidth(strokeWidth);

        int resolvedColor = ContextCompat.getColor(getContext(), strokeColor);
        setTextColor(resolvedColor);
        super.onDraw(canvas);

        // Desenha o texto preenchido
        paint.setStyle(Paint.Style.FILL);
        setTextColor(originalColor);
        super.onDraw(canvas);
    }

    public void setStrokeWidth(float width) {
        this.strokeWidth = width;
        invalidate();
    }
}
