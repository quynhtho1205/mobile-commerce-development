# Nguồn số ngày bảo quản

Số ngày này chỉ dùng để nhắc, không phải lời khẳng định món còn an toàn. Khi nguồn cho một khoảng, app lấy một số nằm trong khoảng đó. Hạn in trên bao bì luôn được ưu tiên. Dữ liệu nằm ở `app/src/main/assets/foods.json`, trường `source` ghi nguồn cho từng nơi cất.

## Nguồn

1. **FoodSafety.gov**, bảng [Cold Food Storage Chart](https://www.foodsafety.gov/food-safety-charts/cold-food-storage-charts): thịt, cá, tôm, xúc xích, trứng.
2. **Nebraska Lincoln**, trang [Food Storage](https://food.unl.edu/free-resource/food-storage/) của đại học Nebraska Lincoln: sữa, phần lớn rau củ, trái cây, đồ khô.
3. **Clemson**, trang [Food Storage: Refrigerator](https://hgic.clemson.edu/factsheet/food-storage-refrigerator/) của đại học Clemson: cà chua, ớt chuông, nấm trong ngăn mát.
4. **FoodKeeper** của USDA: đậu hũ, tỏi, gạo và vài số ngăn đông. Các số này đọc qua [một trang trích lại](https://bitflap.app/otto/tools/food-storage-times/), chưa đối chiếu với bản gốc của USDA, nên cần kiểm lại nếu dùng để trích dẫn.

Nguồn đều của Mỹ và viết cho nhóm thực phẩm chung. Thực phẩm và khí hậu ở Việt Nam có thể khác.

## Số nhóm tự ước chừng

Rau muống (ngăn mát); Cải ngọt (ngăn mát); Bí xanh (ngăn mát); Chuối (tủ khô); Kimchi (ngăn mát); Gạo (ngăn đông); Mì gói (ngăn mát, ngăn đông, tủ khô); Bún tươi (ngăn mát, tủ khô); Bánh phở (ngăn mát, tủ khô); Mì Ý (ngăn mát, ngăn đông, tủ khô); Yến mạch (ngăn mát, ngăn đông).

Các món này được ghi rõ là ước chừng ở màn hình chi tiết món trong app.

Gia vị đóng chai như nước mắm, mù tạt, tương cà và mứt chưa có trong danh mục, app tạm tính 60 ngày trong ngăn mát. Đây là số nhóm tự ước chừng. Các loại sốt khác vẫn tính 5 ngày.

## Bảng đầy đủ (số ngày)

Ô trống là app không có mốc riêng cho nơi cất đó.

| Món | Ngăn mát | Ngăn đông | Tủ khô |
|---|---|---|---|
| Thịt gà | 2 (FoodSafety.gov) | 270 (FoodSafety.gov) |  |
| Thịt heo | 4 (FoodSafety.gov) | 120 (FoodSafety.gov) |  |
| Thịt heo xay | 2 (FoodSafety.gov) | 90 (FoodSafety.gov) |  |
| Thịt bò | 4 (FoodSafety.gov) | 180 (FoodSafety.gov) |  |
| Cá hồi | 2 (FoodSafety.gov) | 60 (FoodSafety.gov) |  |
| Tôm | 3 (FoodSafety.gov) | 180 (FoodSafety.gov) |  |
| Xúc xích | 7 (FoodSafety.gov) | 30 (FoodSafety.gov) |  |
| Trứng | 28 (FoodSafety.gov) |  |  |
| Sữa tươi | 7 (Nebraska Lincoln) |  |  |
| Sữa chua | 10 (Nebraska Lincoln) | 30 (Nebraska Lincoln) |  |
| Phô mai | 21 (Nebraska Lincoln) |  |  |
| Rau muống | 4 (ước chừng) |  |  |
| Cải ngọt | 4 (ước chừng) |  |  |
| Xà lách | 5 (Nebraska Lincoln) |  |  |
| Bông cải xanh | 4 (Nebraska Lincoln) | 300 (Nebraska Lincoln) |  |
| Bắp cải | 10 (Nebraska Lincoln) | 300 (Nebraska Lincoln) |  |
| Cà rốt | 14 (Nebraska Lincoln) | 300 (Nebraska Lincoln) |  |
| Cà chua | 6 (Clemson) | 60 (Nebraska Lincoln) |  |
| Khoai tây | 7 (FoodKeeper) |  | 30 (Nebraska Lincoln) |
| Dưa leo | 5 (Nebraska Lincoln) |  |  |
| Bí xanh | 5 (ước chừng) |  |  |
| Nấm rơm | 4 (Clemson) | 300 (FoodKeeper) |  |
| Ớt chuông | 7 (Clemson) | 180 (FoodKeeper) |  |
| Hành tây | 60 (Nebraska Lincoln) | 300 (Nebraska Lincoln) | 30 (Nebraska Lincoln) |
| Tỏi | 10 (FoodKeeper) | 30 (FoodKeeper) | 30 (FoodKeeper) |
| Chuối | 3 (Nebraska Lincoln) | 60 (Nebraska Lincoln) | 4 (ước chừng) |
| Táo | 28 (Nebraska Lincoln) | 240 (Nebraska Lincoln) | 21 (Nebraska Lincoln) |
| Cam | 14 (Nebraska Lincoln) | 120 (Nebraska Lincoln) | 10 (Nebraska Lincoln) |
| Đậu hũ | 5 (FoodKeeper) | 150 (FoodKeeper) |  |
| Kimchi | 30 (ước chừng) |  |  |
| Gạo | 180 (FoodKeeper) | 365 (ước chừng) | 365 (FoodKeeper) |
| Mì gói | 150 (ước chừng) | 150 (ước chừng) | 150 (ước chừng) |
| Bún tươi | 2 (ước chừng) |  | 1 (ước chừng) |
| Yến mạch | 180 (ước chừng) | 180 (ước chừng) | 180 (Nebraska Lincoln) |
| Bánh mì | 7 (Nebraska Lincoln) | 90 (Nebraska Lincoln) | 3 (Nebraska Lincoln) |
| Bánh phở | 2 (ước chừng) |  | 1 (ước chừng) |
| Mì Ý | 365 (ước chừng) | 365 (ước chừng) | 365 (ước chừng) |
