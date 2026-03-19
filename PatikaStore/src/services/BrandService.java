package services;

import models.Brand;
import java.util.TreeSet;
import java.util.Comparator;

public class BrandService {
    private static TreeSet<Brand> brands = new TreeSet<>(Comparator.comparing(Brand::getName));

    public static void initializeBrands() {
        brands.add(new Brand(1, "Samsung"));
        brands.add(new Brand(2, "Lenovo"));
        brands.add(new Brand(3, "Apple"));
        brands.add(new Brand(4, "Huawei"));
        brands.add(new Brand(5, "Casper"));
        brands.add(new Brand(6, "Asus"));
        brands.add(new Brand(7, "HP"));
        brands.add(new Brand(8, "Xiaomi"));
        brands.add(new Brand(9, "Monster"));
    }

    public static void printBrands() {
        System.out.println("Markalarımız");
        System.out.println("---------------");
        for (Brand brand : brands) {
            System.out.println("- " + brand.getName());
        }
    }

    public static TreeSet<Brand> getBrands() {
        return brands;
    }

    public static Brand getBrandById(int id) {
        for (Brand brand : brands) {
            if (brand.getId() == id) {
                return brand;
            }
        }
        return null;
    }

    public static Brand getBrandByName(String name) 
    {
        for (Brand brand : brands) {
            if (brand.getName().equalsIgnoreCase(name)) 
            {
                return brand;
            }
        }
        return null;
    }
}
