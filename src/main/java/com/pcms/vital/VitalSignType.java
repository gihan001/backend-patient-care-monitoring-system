package com.pcms.vital;

public enum VitalSignType {
    HEART_RATE("bpm"),
    TEMPERATURE("°C"),
    BLOOD_PRESSURE("mmHg"),
    OXYGEN_SATURATION("%"),
    RESPIRATORY_RATE("breaths/min");

    private final String unit;

    VitalSignType(String unit) {
        this.unit = unit;
    }

    public String getUnit() {
        return unit;
    }
}
