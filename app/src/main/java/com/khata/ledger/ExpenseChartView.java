package com.khata.ledger;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ExpenseChartView extends View {

    public static class ChartItem {
        public String label;
        public double amount;
        public boolean isDebit;

        public ChartItem(String label, double amount, boolean isDebit) {
            this.label = label;
            this.amount = amount;
            this.isDebit = isDebit;
        }
    }

    private final List<ChartItem> items = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private int redColor;
    private int blueColor;
    private int textPrimaryColor;

    public ExpenseChartView(Context context) {
        super(context);
        init(context);
    }

    public ExpenseChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ExpenseChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        redColor = ContextCompat.getColor(context, R.color.debitRed);
        blueColor = ContextCompat.getColor(context, R.color.creditBlue);
        textPrimaryColor = ContextCompat.getColor(context, R.color.textPrimary);

        textPaint.setColor(textPrimaryColor);
        textPaint.setTextSize(32f);

        valuePaint.setColor(textPrimaryColor);
        valuePaint.setTextSize(30f);
        valuePaint.setFakeBoldText(true);
    }

    public void setData(Map<String, double[]> byCat, Map<String, String> catType, Context context) {
        items.clear();
        if (byCat != null) {
            for (Map.Entry<String, double[]> en : byCat.entrySet()) {
                String label = Util.catLabel(context, en.getKey());
                boolean isDebit = "debit".equals(catType.get(en.getKey()));
                items.add(new ChartItem(label, en.getValue()[0], isDebit));
            }
        }
        requestLayout();
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int itemHeight = 110;
        int height = Math.max(200, items.size() * itemHeight + 40);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (items.isEmpty()) return;

        double max = 0;
        for (ChartItem item : items) {
            max = Math.max(max, item.amount);
        }
        if (max <= 0) max = 1;

        int width = getWidth();
        float paddingLeft = 30f;
        float paddingRight = 30f;
        float availableWidth = width - paddingLeft - paddingRight;

        float y = 50f;
        float barHeight = 28f;

        for (ChartItem item : items) {
            barPaint.setColor(item.isDebit ? redColor : blueColor);

            // Draw label
            canvas.drawText(item.label, paddingLeft, y, textPaint);

            // Draw value
            String valStr = "৳ " + Util.fmt(item.amount);
            float valWidth = valuePaint.measureText(valStr);
            canvas.drawText(valStr, width - paddingRight - valWidth, y, valuePaint);

            y += 18f;

            // Draw progress bar
            float barWidth = (float) (availableWidth * (item.amount / max));
            barWidth = Math.max(20f, barWidth);
            rect.set(paddingLeft, y, paddingLeft + barWidth, y + barHeight);
            canvas.drawRoundRect(rect, 14f, 14f, barPaint);

            y += barHeight + 50f;
        }
    }
}
