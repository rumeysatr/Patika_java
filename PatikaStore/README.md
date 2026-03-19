# 🏪 Patika Store - Ürün Yönetim Sistemi

Patika Store, elektronik ürünleri yönetmek için geliştirilmiş konsol tabanlı bir Java uygulamasıdır. Bu proje, nesne yönelimli programlama prensiplerine uygun olarak tasarlanmış olup, notebook ve cep telefonu gibi ürünlerin listelenmesi ve markalarının yönetilmesi için kapsamlı bir sistem sunmaktadır.

## 📋 İçindekiler

- [Özellikler](#-özellikler)
- [Proje Yapısı](#-proje-yapısı)
- [Teknolojiler](#-teknolojiler)
- [Kurulum](#-kurulum)
- [Kullanım](#-kullanım)
- [Sınıf Yapısı](#-sınıf-yapısı)
- [Örnek Veriler](#-örnek-veriler)

## ✨ Özellikler

- **Notebook Listeleme**: Sistemde kayıtlı tüm notebookları detaylı bir şekilde görüntüleme
- **Cep Telefonu Listeleme**: Mevcut cep telefonlarını özelliklerini görüntüleme
- **Marka Yönetimi**: Alfabetik sıralı marka listesini görüntüleme
- **Tüm Ürünleri Listeleme**: Sistemdeki tüm ürünleri kategorilere göre görüntüleme
- **Kullanıcı Dostu Menü**: Kolay navigasyon için interaktif konsol menüsü
- **Detaylı Ürün Özellikleri**: Her ürün için kapsamlı özellik bilgileri

## 📁 Proje Yapısı

```
PatikaStore/
│
├── src/
│   ├── Main.java                      # Ana uygulama sınıfı ve menü sistemi
│   │
│   ├── models/                         # Model sınıfları
│   │   ├── Brand.java                  # Marka model sınıfı
│   │   ├── Product.java                # Soyut ürün sınıfı (temel sınıf)
│   │   ├── Notebook.java               # Notebook model sınıfı
│   │   └── MobilePhone.java            # Cep telefonu model sınıfı
│   │
│   └── services/                       # Servis katmanı
│       ├── BrandService.java           # Marka yönetim servisi
│       └── ProductService.java         # Ürün yönetim servisi
│
└── README.md
```

## 🛠 Teknolojiler

- **Java SE**: Proje Java programlama dili ile geliştirilmiştir
- **JDK 8+**: Java Development Kit 8 veya üzeri gereklidir
- **Java Collections Framework**: TreeSet ve ArrayList kullanılmıştır
- **OOP Prensipleri**: Kalıtım, soyutlama, kapsülleme

## 🚀 Kurulum

### Gereksinimler

- Java JDK 8 veya üzeri
- Komut satırı arayüzü (Terminal/CMD)

### Adımlar

1. Projeyi klonlayın:
```bash
git clone <repository-url>
cd PatikaStore
```

2. Projeyi derleyin:
```bash
javac src/Main.java src/models/*.java src/services/*.java
```

3. Uygulamayı çalıştırın:
```bash
java -cp src Main
```

## 💻 Kullanım

Uygulama çalıştırıldığında aşağıdaki ana menü görüntülenir:

```
=====================================
       PATİKA STORE YÖNETİMİ        
=====================================
1 - Notebook Listele
2 - Cep Telefonu Listele
3 - Marka Listele
4 - Tüm Ürünleri Listele
0 - Çıkış
Seçiminiz:
```

### Menü Seçenekleri

| Seçenek | Açıklama |
|---------|----------|
| **1** | Sistemdeki tüm notebookları ID, ürün adı, fiyat, marka, depolama, RAM ve stok bilgileriyle listeler |
| **2** | Sistemdeki tüm cep telefonlarını ID, ürün adı, fiyat, marka, hafıza, batarya, renk ve stok bilgileriyle listeler |
| **3** | Sistemde kayıtlı tüm markaları alfabetik sıralamayla listeler |
| **4** | Hem notebook hem de cep telefonu kategorilerindeki tüm ürünleri listeler |
| **0** | Uygulamadan çıkış yapar |

## 🏗 Sınıf Yapısı

### Model Sınıfları

#### [`Brand`](src/models/Brand.java)
Marka bilgilerini tutan model sınıfı.

**Özellikler:**
- `id` (int): Markanın benzersiz kimlik numarası
- `name` (String): Markanın adı

#### [`Product`](src/models/Product.java)
Tüm ürünler için temel soyut sınıf.

**Özellikler:**
- `id` (int): Ürünün benzersiz kimlik numarası
- `name` (String): Ürün adı
- `unitPrice` (double): Birim fiyat
- `discountRate` (double): İndirim oranı
- `stock` (int): Stok miktarı
- `brand` (Brand): Ürünün markası

#### [`Notebook`](src/models/Notebook.java)
Product sınıfından türetilmiş notebook özelliklerini içeren sınıf.

**Ek Özellikler:**
- `storage` (int): Depolama kapasitesi (GB)
- `ram` (int): RAM kapasitesi (GB)
- `screenSize` (double): Ekran boyutu (inç)

#### [`MobilePhone`](src/models/MobilePhone.java)
Product sınıfından türetilmiş cep telefonu özelliklerini içeren sınıf.

**Ek Özellikler:**
- `memory` (int): Dahili hafıza (GB)
- `screenSize` (double): Ekran boyutu (inç)
- `battery` (double): Batarya kapasitesi (mAh)
- `ram` (int): RAM kapasitesi (GB)
- `color` (String): Renk
- `camera` (int): Kamera çözünürlüğü (MP)

### Servis Sınıfları

#### [`BrandService`](src/services/BrandService.java)
Marka yönetimi için servis sınıfı.

**Özellikler:**
- TreeSet kullanarak markaları alfabetik sıralı tutar
- Marka ekleme, listeleme ve sorgulama işlemleri
- 9 adet önceden tanımlanmış marka (Samsung, Lenovo, Apple, Huawei, Casper, Asus, HP, Xiaomi, Monster)

**Önemli Metodlar:**
- `initializeBrands()`: Başlangıç markalarını yükler
- `printBrands()`: Markaları alfabetik sırayla listeler
- `getBrandById(int id)`: ID'ye göre marka bulur
- `getBrandByName(String name)`: İsme göre marka bulur

#### [`ProductService`](src/services/ProductService.java)
Ürün yönetimi için servis sınıfı.

**Özellikler:**
- Ayrı listeler ile notebook ve cep telefonu yönetimi
- Ürün ekleme, silme, listeleme ve filtreleme işlemleri
- Önceden tanımlanmış örnek ürünler

**Önemli Metodlar:**
- `initializeProducts()`: Başlangıç ürünlerini yükler
- `listNotebooks()`: Notebookları tablo formatında listeler
- `listMobilePhones()`: Cep telefonlarını tablo formatında listeler
- `listAllProducts()`: Tüm ürünleri kategorilerine göre listeler
- `filterNotebooksByBrand(String brandName)`: Markaya göre notebook filtreler
- `filterMobilePhonesByBrand(String brandName)`: Markaya göre cep telefonu filtreler

### Ana Sınıf

#### [`Main`](src/Main.java)
Uygulamanın giriş noktası ve kullanıcı arayüzü.

**Özellikler:**
- Döngü tabanlı menü sistemi
- Kullanıcı girdisi yönetimi
- Hata kontrolü ve validasyon
- Tüm servislerin koordinasyonu

## 📊 Örnek Veriler

### Markalar

Sistem başlangıçta aşağıdaki markaları içerir:
- Apple
- Asus
- Casper
- HP
- Huawei
- Lenovo
- Monster
- Samsung
- Xiaomi

### Notebook Ürünleri

| ID | Ürün Adı | Fiyat | Marka | Depolama | RAM | Ekran |
|----|----------|-------|-------|----------|-----|-------|
| 1 | HUAWEI Matebook 14 | 7000₺ | Huawei | 512GB | 16GB | 14.0" |
| 2 | Lenovo V14 IGL | 3699₺ | Lenovo | 1024GB | 8GB | 14.0" |
| 3 | Asus VivoBook 15 | 4199₺ | Asus | 256GB | 8GB | 15.6" |
| 4 | HP 15-DW3017NT | 4999₺ | HP | 512GB | 8GB | 15.6" |
| 5 | Apple MacBook Air M1 | 14999₺ | Apple | 256GB | 8GB | 13.3" |
| 6 | Monster Abra A5 | 8999₺ | Monster | 512GB | 16GB | 15.6" |

### Cep Telefonu Ürünleri

| ID | Ürün Adı | Fiyat | Marka | Hafıza | Batarya | RAM | Ekran | Kamera | Renk |
|----|----------|-------|-------|--------|---------|-----|-------|--------|------|
| 1 | Samsung Galaxy A51 | 3199₺ | Samsung | 128GB | 4000mAh | 4GB | 6.5" | 48MP | Siyah |
| 2 | iPhone 11 64 GB | 7379₺ | Apple | 64GB | 3110mAh | 4GB | 6.1" | 12MP | Mavi |
| 3 | Redmi Note 10 Pro | 4012₺ | Xiaomi | 128GB | 5020mAh | 6GB | 6.67" | 108MP | Beyaz |
| 4 | Huawei P40 Lite | 4399₺ | Huawei | 128GB | 4200mAh | 6GB | 6.4" | 48MP | Yeşil |
| 5 | Samsung Galaxy S21 | 9999₺ | Samsung | 256GB | 4000mAh | 8GB | 6.2" | 64MP | Gri |

## 🎯 Tasarım Prensipleri

- **Kalıtım (Inheritance)**: Product sınıfı temel sınıf olarak kullanılmış, Notebook ve MobilePhone sınıfları bu sınıftan türetilmiştir
- **Soyutlama (Abstraction)**: Product sınıfı abstract olarak tanımlanmıştır
- **Kapsülleme (Encapsulation)**: Tüm sınıflarda private değişkenler ve public getter/setter metodları kullanılmıştır
- **Ayrım (Separation of Concerns)**: Model, servis ve sunum katmanları birbirinden ayrılmıştır
- **Veri Yapıları**: TreeSet ile otomatik sıralama, ArrayList ile esnek liste yönetimi

## 📝 Notlar

- Uygulama konsolda çalışmaktadır
- Tüm veriler program belleğinde tutulmaktadır (kalıcı depolama bulunmamaktadır)
- Markalar TreeSet kullanılarak alfabetik sıralı olarak saklanmaktadır
- Ürünler ArrayList kullanılarak yönetilmektedir
- Fiyatlar Türk Lirası (₺) cinsindendir
