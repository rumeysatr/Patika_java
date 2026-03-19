package models;

    public class MobilePhone extends Product
    {
        private int memory;
        private double screenSize;
        private double battery;
        private int ram;
        private String color;
        private int camera;

        public MobilePhone(int id, String name, double unitPrice, double discountRate, int stock, Brand brand, 
                       int memory, double screenSize, double battery, int ram, String color, int camera) 
        {
            super(id, name, unitPrice, discountRate, stock, brand);
            this.memory = memory;
            this.screenSize = screenSize;
            this.battery = battery;
            this.ram = ram;
            this.color = color;
            this.camera = camera;
        }

    public int getMemory() 
    {
        return memory;
    }

    public void setMemory(int memory) 
    {
        this.memory = memory;
    }

    public double getBattery() 
    {
        return battery;
    }

    public void setBattery(double battery) 
    {
        this.battery = battery;
    }

    public String getColor() 
    {
        return color;
    }

    public void setColor(String color) 
    {
        this.color = color;
    }

    public double getScreenSize() 
    {
        return screenSize;
    }

    public void setScreenSize(double screenSize) 
    {
        this.screenSize = screenSize;
    }

    public int getRam() 
    {
        return ram;
    }

    public void setRam(int ram) 
    {
        this.ram = ram;
    }

    public int getCamera() 
    {
        return camera;
    }

    public void setCamera(int camera) 
    {
        this.camera = camera;
    }
}
