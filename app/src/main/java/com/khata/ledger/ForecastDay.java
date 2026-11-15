package com.khata.ledger;

public class ForecastDay {
    private String date;
    private int code;
    private double min;
    private double max;
    private double rainChance;

    public ForecastDay(String date, int code, double min, double max, double rainChance) {
        this.date = date;
        this.code = code;
        this.min = min;
        this.max = max;
        this.rainChance = rainChance;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public double getMin() {
        return min;
    }

    public void setMin(double min) {
        this.min = min;
    }

    public double getMax() {
        return max;
    }

    public void setMax(double max) {
        this.max = max;
    }

    public double getRainChance() {
        return rainChance;
    }

    public void setRainChance(double rainChance) {
        this.rainChance = rainChance;
    }
}
