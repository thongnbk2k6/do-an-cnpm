# Danh s?ch ?nh s?n ph?m c?n t?i

T?i ?nh ??ng model v? l?u tr?c ti?p v?o th? m?c n?y v?i t?n file t??ng ?ng. C?c t?n d??i ??y kh?p v?i `image_url` trong `backend/db/init/006_seed.sql`.

File c?n l? ?nh WebP th?c s?. N?u t?i ?nh JPG ho?c PNG, h?y chuy?n ??nh d?ng sang WebP; kh?ng ch? ??i ?u?i file. N?n l?u l?i ???ng d?n ngu?n ?? ??i chi?u v? ki?m tra quy?n s? d?ng.

| STT | S?n ph?m | SKU | T?n file c?n l?u | Ngu?n ?nh |
| --- | --- | --- | --- | --- |
| 1 | Intel Core i5-14400F | `CPU-INT-14400F` | `cpu-int-14400f.webp` | |
| 2 | Intel Core i7-14700K | `CPU-INT-14700K` | `cpu-int-14700k.webp` | |
| 3 | AMD Ryzen 5 7600 | `CPU-AMD-7600` | `cpu-amd-7600.webp` | |
| 4 | AMD Ryzen 7 7800X3D | `CPU-AMD-7800X3D` | `cpu-amd-7800x3d.webp` | |
| 5 | ASUS PRIME B760M-A WIFI D5 | `MB-ASUS-B760M-D5` | `mb-asus-b760m-d5.webp` | |
| 6 | MSI MAG Z790 TOMAHAWK WIFI | `MB-MSI-Z790-D5` | `mb-msi-z790-d5.webp` | |
| 7 | Gigabyte B650M AORUS ELITE AX | `MB-GIGA-B650M` | `mb-giga-b650m.webp` | |
| 8 | ASUS PRIME H610M-E D4 | `MB-ASUS-H610M-D4` | `mb-asus-h610m-d4.webp` | |
| 9 | Kingston FURY Beast 32GB (2x16GB) DDR5 5600 | `RAM-KING-D5-16X2` | `ram-king-d5-16x2.webp` | |
| 10 | Corsair Vengeance RGB 64GB (2x32GB) DDR5 6000 | `RAM-CORS-D5-32X2` | `ram-cors-d5-32x2.webp` | |
| 11 | G.Skill Ripjaws V 16GB (2x8GB) DDR4 3200 | `RAM-GSK-D4-8X2` | `ram-gsk-d4-8x2.webp` | |
| 12 | ASUS Dual GeForce RTX 4060 8GB | `GPU-ASUS-4060` | `gpu-asus-4060.webp` | |
| 13 | MSI GeForce RTX 4070 SUPER 12GB VENTUS 2X | `GPU-MSI-4070S` | `gpu-msi-4070s.webp` | |
| 14 | Sapphire PULSE Radeon RX 7800 XT 16GB | `GPU-SAP-7800XT` | `gpu-sap-7800xt.webp` | |
| 15 | Gigabyte GeForce RTX 3060 12GB GAMING OC | `GPU-GIGA-3060` | `gpu-giga-3060.webp` | |
| 16 | Samsung 990 PRO 1TB NVMe PCIe 4.0 | `SSD-SAM-990-1T` | `ssd-sam-990-1t.webp` | |
| 17 | WD Blue SN580 500GB NVMe | `SSD-WD-SN580-500` | `ssd-wd-sn580-500.webp` | |
| 18 | Seagate BarraCuda 2TB 7200rpm | `HDD-SEA-2T` | `hdd-sea-2t.webp` | |
| 19 | Cooler Master MWE 650 Bronze V2 | `PSU-CM-650-BRZ` | `psu-cm-650-brz.webp` | |
| 20 | Corsair RM850e 850W 80 Plus Gold | `PSU-CORS-850-GLD` | `psu-cors-850-gld.webp` | |
| 21 | Deepcool PK500D 500W | `PSU-DC-500` | `psu-dc-500.webp` | |
| 22 | NZXT H5 Flow | `CASE-NZXT-H5` | `case-nzxt-h5.webp` | |
| 23 | Xigmatek Aero mATX | `CASE-XIG-AERO` | `case-xig-aero.webp` | |
| 24 | Deepcool AK400 | `COOL-DC-AK400` | `cool-dc-ak400.webp` | |
| 25 | NZXT Kraken 240 AIO | `COOL-NZXT-240` | `cool-nzxt-240.webp` | |

`GPU-GIGA-3060` ?ang c? tr?ng th?i ng?ng b?n trong seed; ?nh c?a s?n ph?m n?y kh?ng b?t bu?c ?? demo danh m?c kh?ch h?ng.

**L?u ?:** Danh s?ch n?y ch? l? t?n file d? ki?n; ch?a c? ?nh ???c t?i v?. Frontend ?ang d?ng mock catalog ri?ng, v? database ?? c? d? li?u kh?ng t? c?p nh?t l?i `image_url` khi ch?y seed do `ON CONFLICT DO NOTHING`.
