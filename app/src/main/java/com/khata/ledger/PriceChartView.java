package com.khata.ledger;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.CornerPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PriceChartView extends View {

    private final List<PricePoint> dataPoints = new ArrayList<>();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path chartPath = new Path();

    public PriceChartView(Context context) {
        super(context);
        init(context);
    }

    public PriceChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public PriceChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        int primaryColor = ContextCompat.getColor(context, R.color.brandBlue);
        int gridColor = ContextCompat.getColor(context, R.color.surfaceAlt);
        int textColor = ContextCompat.getColor(context, R.color.textSecondary);

        linePaint.setColor(primaryColor);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(6f);
        linePaint.setPathEffect(new CornerPathEffect(16f));

        pointPaint.setColor(primaryColor);
        pointPaint.setStyle(Paint.Style.FILL);

        gridPaint.setColor(gridColor);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(2f);

        textPaint.setColor(textColor);
        textPaint.setTextSize(26f);
    }

    public void setData(List<PricePoint> points) {
        dataPoints.clear();
        if (points != null) {
            dataPoints.addAll(points);
            Collections.sort(dataPoints, (a, b) -> a.getDate().compareTo(b.getDate()));
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = Math.max(350, MeasureSpec.getSize(heightMeasureSpec));
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (dataPoints.isEmpty()) return;

        int width = getWidth();
        int height = getHeight();

        float paddingLeft = 90f;
        float paddingRight = 40f;
        float paddingTop = 40f;
        float paddingBottom = 60f;

        float chartWidth = width - paddingLeft - paddingRight;
        float chartHeight = height - paddingTop - paddingBottom;

        double minPrice = Double.MAX_VALUE;
        double maxPrice = Double.MIN_VALUE;

        for (PricePoint pt : dataPoints) {
            if (pt.getPrice() < minPrice) minPrice = pt.getPrice();
            if (pt.getPrice() > maxPrice) maxPrice = pt.getPrice();
        }

        if (minPrice == maxPrice) {
            minPrice = maxPrice * 0.9;
            maxPrice = maxPrice * 1.1;
        }

        // Draw horizontal grid lines & Y labels
        int steps = 4;
        for (int i = 0; i <= steps; i++) {
            float y = paddingTop + chartHeight - (chartHeight * i / steps);
            canvas.drawLine(paddingLeft, y, width - paddingRight, y, gridPaint);

            double priceVal = minPrice + (maxPrice - minPrice) * i / steps;
            canvas.drawText(Util.fmt(priceVal), 10f, y + 8f, textPaint);
        }

        chartPath.reset();
        int count = dataPoints.size();
        float xStep = count > 1 ? chartWidth / (count - 1) : chartWidth;

        for (int i = 0; i < count; i++) {
            PricePoint pt = dataPoints.get(i);
            float x = paddingLeft + (i * xStep);
            float y = (float) (paddingTop + chartHeight - (chartHeight * (pt.getPrice() - minPrice) / (maxPrice - minPrice)));

            if (i == 0) {
                chartPath.moveTo(x, y);
            } else {
                chartPath.lineTo(x, y);
            }
            canvas.drawCircle(x, y, 8f, pointPaint);

            // Draw date label for first, middle, last
            if (count <= 5 || i == 0 || i == count - 1 || i == count / 2) {
                String dLabel = pt.getDate().length() >= 7 ? pt.getDate().substring(5) : pt.getDate();
                canvas.drawText(dLabel, x - 25f, height - 15f, textPaint);
            }
        }

        canvas.drawPath(chartPath, linePaint);
    }
}
