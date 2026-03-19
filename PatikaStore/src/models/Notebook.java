package models;

public class Notebook extends Product {
    private int storage;
    private int ram;
    private double screenSize;

    public Notebook(int id, String name, double unitPrice, double discountRate, int stock, Brand brand, 
                    int storage, int ram, double screenSize) {
        super(id, name, unitPrice, discountRate, stock, brand);
        this.storage = storage;
        this.ram = ram;
        this.screenSize = screenSize;
    }

    public int getStorage() {
        return storage;
    }

    public void setStorage(int storage) {
        this.storage = storage;
    }

    public int getRam() {
        return ram;
    }

    public void setRam(int ram) {
        this.ram = ram;
    }

    public double getScreenSize()
    {
        return screenSize;
    }

    public void setScreenSize(double screenSize)
    {
        this.screenSize = screenSize;
    }
}
