package services;

import models.Product;
import models.Notebook;
import models.MobilePhone;
import models.Brand;

import java.util.ArrayList;
import java.util.List;

public class ProductService {
    private static List<MobilePhone> mobilePhones = new ArrayList<>();
    private static List<Notebook> notebooks = new ArrayList<>();

    // MobilePhone işlemleri
    public static void addMobilePhone(MobilePhone phone) {
        mobilePhones.add(phone);
    }

    public static boolean removeMobilePhoneById(int id) 
    {
        return mobilePhones.removeIf(phone -> phone.getId() == id);
    }

    public static void listMobilePhones()
    {
        System.out.println("Cep Telefonları Listesi");
        System.out.println("-------------------------------------------------------------------------------");
        System.out.printf("| %-3s | %-20s | %-10s | %-8s | %-10s | %-8s | %-12s | %-10s |%n", 
                          "ID", "Ürün Adı", "Fiyat", "Marka", "Hafıza", "Batarya", "Renk", "Stok");
        System.out.println("-------------------------------------------------------------------------------");
        for (MobilePhone phone : mobilePhones) 
        {
            System.out.printf("| %-3d | %-20s | %-10.2f | %-8s | %-10d | %-8.0f | %-12s | %-10d |%n",
                    phone.getId(),
                    phone.getName(),
                    phone.getUnitPrice(),
                    phone.getBrand().getName(),
                    phone.getMemory(),
                    phone.getBattery(),
                    phone.getColor(),
                    phone.getStock());
        }
        System.out.println("-------------------------------------------------------------------------------");
    }

    public static List<MobilePhone> filterMobilePhonesByBrand(String brandName) 
    {
        List<MobilePhone> filtered = new ArrayList<>();
        for (MobilePhone phone : mobilePhones) 
        {
            if (phone.getBrand().getName().equalsIgnoreCase(brandName)) 
            {
                filtered.add(phone);
            }
        }
        return filtered;
    }

    public static MobilePhone getMobilePhoneById(int id)
    {
        for (MobilePhone phone : mobilePhones) 
        {
            if (phone.getId() == id) 
            {
                return phone;
            }
        }
        return null;
    }

    public static List<MobilePhone> getMobilePhones() 
    {
        return mobilePhones;
    }

    // Notebook işlemleri
    public static void addNotebook(Notebook notebook)
    {
        notebooks.add(notebook);
    }

    public static boolean removeNotebookById(int id)
    {
        return notebooks.removeIf(notebook -> notebook.getId() == id);
    }

    public static void listNotebooks()
    {
        System.out.println("Notebook Listesi");
        System.out.println("-------------------------------------------------------------------------------");
        System.out.printf("| %-3s | %-20s | %-10s | %-8s | %-10s | %-8s | %-10s |%n", 
                          "ID", "Ürün Adı", "Fiyat", "Marka", "Depolama", "RAM", "Stok");
        System.out.println("-------------------------------------------------------------------------------");
        for (Notebook notebook : notebooks) 
        {
            System.out.printf("| %-3d | %-20s | %-10.2f | %-8s | %-10d | %-8d | %-10d |%n",
                    notebook.getId(),
                    notebook.getName(),
                    notebook.getUnitPrice(),
                    notebook.getBrand().getName(),
                    notebook.getStorage(),
                    notebook.getRam(),
                    notebook.getStock());
        }
        System.out.println("-------------------------------------------------------------------------------");
    }

    public static List<Notebook> filterNotebooksByBrand(String brandName)
    {
        List<Notebook> filtered = new ArrayList<>();
        for (Notebook notebook : notebooks) {
            if (notebook.getBrand().getName().equalsIgnoreCase(brandName)) 
            {
                filtered.add(notebook);
            }
        }
        return filtered;
    }

    public static Notebook getNotebookById(int id) 
    {
        for (Notebook notebook : notebooks) 
        {
            if (notebook.getId() == id) 
            {
                return notebook;
            }
        }
        return null;
    }

    public static List<Notebook> getNotebooks() 
    {
        return notebooks;
    }

    // Başlangıç verileri (Dummy Data)
    public static void initializeProducts() {
        // Notebook'lar
        notebooks.add(new Notebook(1, "HUAWEI Matebook 14", 7000, 0, 10,
            BrandService.getBrandByName("Huawei"), 512, 16, 14.0));
        notebooks.add(new Notebook(2, "Lenovo V14 IGL", 3699, 0, 15,
            BrandService.getBrandByName("Lenovo"), 1024, 8, 14.0));
        notebooks.add(new Notebook(3, "Asus VivoBook 15", 4199, 0, 8,
            BrandService.getBrandByName("Asus"), 256, 8, 15.6));
        notebooks.add(new Notebook(4, "HP 15-DW3017NT", 4999, 0, 12,
            BrandService.getBrandByName("HP"), 512, 8, 15.6));
        notebooks.add(new Notebook(5, "Apple MacBook Air M1", 14999, 0, 5,
            BrandService.getBrandByName("Apple"), 256, 8, 13.3));
        notebooks.add(new Notebook(6, "Monster Abra A5", 8999, 0, 7,
            BrandService.getBrandByName("Monster"), 512, 16, 15.6));
        
        // Cep Telefonları
        mobilePhones.add(new MobilePhone(1, "Samsung Galaxy A51", 3199, 0, 20,
            BrandService.getBrandByName("Samsung"), 128, 6.5, 4000, 4, "Siyah", 48));
        mobilePhones.add(new MobilePhone(2, "iPhone 11 64 GB", 7379, 0, 15,
            BrandService.getBrandByName("Apple"), 64, 6.1, 3110, 4, "Mavi", 12));
        mobilePhones.add(new MobilePhone(3, "Redmi Note 10 Pro", 4012, 0, 25,
            BrandService.getBrandByName("Xiaomi"), 128, 6.67, 5020, 6, "Beyaz", 108));
        mobilePhones.add(new MobilePhone(4, "Huawei P40 Lite", 4399, 0, 10,
            BrandService.getBrandByName("Huawei"), 128, 6.4, 4200, 6, "Yeşil", 48));
        mobilePhones.add(new MobilePhone(5, "Samsung Galaxy S21", 9999, 0, 8,
            BrandService.getBrandByName("Samsung"), 256, 6.2, 4000, 8, "Gri", 64));
    }

    // Genel listeleme
    public static void listAllProducts()
    {
        System.out.println("\n========== TÜM ÜRÜNLER ==========\n");
        listMobilePhones();
        System.out.println();
        listNotebooks();
    }
}
