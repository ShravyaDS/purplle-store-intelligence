package com.example.purplle.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

public class BoundingBox {
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double x;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double y;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double width;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double height;

    public Double getX() {
        return x;
    }

    public void setX(Double x) {
        this.x = x;
    }

    public Double getY() {
        return y;
    }

    public void setY(Double y) {
        this.y = y;
    }

    public Double getWidth() {
        return width;
    }

    public void setWidth(Double width) {
        this.width = width;
    }

    public Double getHeight() {
        return height;
    }

    public void setHeight(Double height) {
        this.height = height;
    }
}
