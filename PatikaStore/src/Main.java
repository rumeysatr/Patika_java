import services.BrandService;
import services.ProductService;

import java.util.Scanner;

public class Main {
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        // Markaları ve ürünleri başlat
        BrandService.initializeBrands();
        ProductService.initializeProducts();

        // Ana menü döngüsü
        while (true) {
            displayMainMenu();
            int choice = getIntInput();

            switch (choice) {
                case 1:
                    ProductService.listNotebooks();
                    break;
                case 2:
                    ProductService.listMobilePhones();
                    break;
                case 3:
                    BrandService.printBrands();
                    break;
                case 4:
                    ProductService.listAllProducts();
                    break;
                case 0:
                    System.out.println("Çıkış yapılıyor... İyi günler!");
                    scanner.close();
                    return;
                default:
                    System.out.println("Geçersiz seçim! Tekrar deneyin.");
            }
        }
    }

    private static void displayMainMenu() {
        System.out.println("\n=====================================");
        System.out.println("       PATİKA STORE YÖNETİMİ        ");
        System.out.println("=====================================");
        System.out.println("1 - Notebook Listele");
        System.out.println("2 - Cep Telefonu Listele");
        System.out.println("3 - Marka Listele");
        System.out.println("4 - Tüm Ürünleri Listele");
        System.out.println("0 - Çıkış");
        System.out.print("Seçiminiz: ");
    }

    private static int getIntInput() {
        try {
            return Integer.parseInt(scanner.nextLine());
        } catch (NumberFormatException e) {
            System.out.println("Geçersiz giriş!");
            return -1;
        }
    }
}
