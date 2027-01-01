package com.patika.onlinecv.domain.enums;

/**
 * Cities supported by the demo CV database.
 */
public enum City {

    ISTANBUL("İstanbul"),
    ANKARA("Ankara"),
    IZMIR("İzmir"),
    BURSA("Bursa"),
    ANTALYA("Antalya"),
    KOCAELI("Kocaeli"),
    ADANA("Adana"),
    KONYA("Konya"),
    GAZIANTEP("Gaziantep"),
    TRABZON("Trabzon"),
    ESKISEHIR("Eskişehir"),
    MERSIN("Mersin");

    private final String label;

    City(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
