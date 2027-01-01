-- =====================================================================
-- Flyway migration V14 — Curated 30-product air purifier catalog
-- Deactivates legacy mixed/demo items (preserving order history FKs)
-- and seeds 14 air purifiers, 13 matching genuine filters, and 3 sensors
-- with verified studio images (R2: products/curated/*.jpg), structured
-- specs and advisory notes (no embedded prices so chat output guard
-- never trips on echoed amounts).
-- =====================================================================

UPDATE shopflow.products
SET active = FALSE, updated_at = CURRENT_TIMESTAMP
WHERE active = TRUE;

INSERT INTO shopflow.products (name, description, price, active, category, low_stock_threshold, image_key)
SELECT
    curated.name,
    curated.description,
    curated.price,
    TRUE,
    curated.category,
    curated.low_stock_threshold,
    curated.image_key
FROM (
    VALUES
        -- ==================== 14 MÁY LỌC KHÔNG KHÍ ====================
        (
            'Máy lọc không khí Levoit Core Mini',
            'Thông số: CADR 78 m³/h; diện tích hãng công bố 8–17 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 6–12 m²; độ ồn 25–44 dB; công suất 7W (điện 100–240V qua adapter); nặng 1 kg (164 x 164 x 264 mm); bảo hành 24 tháng. Hệ lọc 3 lớp: màng thô, True HEPA lọc 99.97% bụi 0.3 µm, than hoạt tính tích hợp; có khay nhỏ tinh dầu; dùng lõi thay thế Core Mini-RF (thay sau 4–6 tháng). Tính năng: nút chạm trực tiếp, không có cảm biến PM2.5, không có chế độ Auto hay App. Phù hợp nhất: bàn làm việc, đầu giường, phòng ngủ hoặc phòng trọ siêu nhỏ dưới 12–15 m² cần cực gọn và siêu tiết kiệm điện. Lý do nên mua: gọn nhẹ chỉ 1 kg, chạy êm ở mức ngủ 25 dB, tiêu thụ tối đa chỉ 7W và có khay tinh dầu thư giãn. Điểm cần cân nhắc: CADR 78 m³/h yếu nên không dùng cho phòng trên 17 m², thiếu cảm biến tự động và App, lõi lọc nhỏ cần thay sớm hơn. So sánh nhanh: rẻ và gọn nhất shop cho góc làm việc hoặc phòng dưới 12–15 m²; nếu phòng 15–25 m² nên lên Xiaomi 4 Compact hoặc Levoit Core 300.',
            1490000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-lev-mini.jpg'
        ),
        (
            'Máy lọc không khí Xiaomi Smart Air Purifier 4 Compact',
            'Thông số: Model AC-M18-SC; CADR 230 m³/h; diện tích hãng công bố 16–27 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 14–20 m²; độ ồn ngủ dưới 20 dB đến tối đa 60 dB; công suất 27W (100–240V); nặng 2.2 kg (220 x 220 x 355 mm); bảo hành 12 tháng. Hệ lọc 3 lớp hiệu suất cao Xiaomi (99.97% bụi 0.3 µm) và than hoạt tính mức cơ bản; dùng lõi thay thế BHR5861GL / AC-M18-SC (chu kỳ 6–12 tháng, có chip RFID). Tính năng: cảm biến hạt bụi mịn, đèn báo 4 màu, chế độ Auto, điều khiển qua App Xiaomi Home, Google Assistant và Alexa. Phù hợp nhất: phòng ngủ nhỏ 15–22 m² đặt bàn hoặc sàn, người thích hẹn giờ và bật tắt từ xa qua điện thoại, người nhạy tiếng ồn ban đêm. Lý do nên mua: chế độ ngủ rất êm dưới 20 dB, gọn nhẹ 2.2 kg, có đủ Auto và App trong phân khúc phổ thông, lõi lọc thay thế kinh tế và dễ mua. Điểm cần cân nhắc: không có màn hình hiện số PM2.5 trên thân máy (chỉ có đèn màu, xem số trên App), lớp than hoạt tính ít chỉ khử mùi nhẹ, mức quạt tối đa khá ồn 60 dB. So sánh nhanh: CADR gần gấp 3 lần Levoit Core Mini và có thêm Auto lẫn App; so với Sharp FP-J30E-A thì lọc khỏe hơn (230 so với 180 m³/h) và có App nhưng không có ion diệt khuẩn.',
            1890000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-xia-4compact.jpg'
        ),
        (
            'Máy lọc không khí Sharp FP-J30E-A',
            'Thông số: CADR 180 m³/h; diện tích hãng công bố theo chuẩn JEMA tối đa 23 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 10–18 m²; độ ồn 23–44 dB; công suất 13–50W (220–240V); nặng 4.0 kg (431 x 211 x 411 mm); bảo hành 12 tháng. Hệ lọc 2 lớp: màng thô và màng HEPA (99.97% bụi 0.3 µm), không có màng than hoạt tính riêng; dùng màng HEPA thay thế FZ-F30HFE (tuổi thọ hãng công bố tới 2 năm). Tính năng: công nghệ Plasmacluster Ion mật độ 7000 ion/cm³, chế độ lọc nhanh Haze, nút bấm cơ trực tiếp, không có cảm biến PM2.5 hay App. Phù hợp nhất: phòng ngủ nhỏ dưới 20 m², người lớn tuổi thích bấm nút đơn giản không cần điện thoại, người chuộng thương hiệu Nhật bền bỉ. Lý do nên mua: vận hành bền bỉ, ngay cả ở tốc độ cao nhất độ ồn cũng chỉ 44 dB (ngủ 23 dB), có Plasmacluster Ion hỗ trợ giảm ẩm mốc, chi phí màng HEPA tính theo năm rất thấp. Điểm cần cân nhắc: không có màng than hoạt tính nên khử mùi nấu nướng và khói thuốc yếu, không có chế độ Auto hay App, công suất điện mức tối đa 50W cao hơn Xiaomi 4 Compact trong khi lưu lượng gió thấp hơn. So sánh nhanh: chọn thay Xiaomi 4 Compact nếu không cần App, muốn mức gió tối đa êm hơn (44 so với 60 dB) và thích Plasmacluster Ion.',
            2090000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-sha-j30e.jpg'
        ),
        (
            'Máy lọc không khí Levoit Core 300',
            'Thông số: CADR 240 m³/h; diện tích hãng công bố 20–40 m² (mức 2 ACH); diện tích lọc sâu thực tế chuẩn AHAM (4.8 ACH, trần 2.8m) 15–22 m²; độ ồn 24–50 dB; công suất 15–45W (220–240V); nặng 3.4 kg (220 x 220 x 360 mm); bảo hành 24 tháng. Hệ lọc 3 lớp trụ tròn 360 độ: màng thô, True HEPA H13 (99.97% bụi 0.3 µm) và than hoạt tính dạng hạt; dùng lõi thay thế Core 300-RF (chu kỳ 6–8 tháng, có thể nâng cấp lõi chuyên thú cưng hoặc khử độc tố). Tính năng: chế độ ngủ QuietKEAP 24 dB, tắt hoàn toàn đèn bảng điều khiển, hẹn giờ cơ; không có cảm biến bụi PM2.5, không có Auto hay App. Phù hợp nhất: phòng ngủ 15–25 m² ưu tiên tuyệt đối sự yên tĩnh và tối hoàn toàn ban đêm, thích thiết kế trụ tròn gọn đẹp và lõi lọc chuẩn H13. Lý do nên mua: rất êm ở chế độ ngủ (24 dB) và tắt hẳn đèn không gây chói mắt, chuẩn True HEPA H13 kèm than hoạt tính khử mùi tốt hơn mặt bằng tầm giá phổ thông, bảo hành 24 tháng. Điểm cần cân nhắc: không có cảm biến bụi, không có Auto và không kết nối App; không đủ khỏe cho phòng rộng 30–40 m² nếu cần lọc bụi mịn nhanh; lõi thay thế cần đổi sau 6–8 tháng. So sánh nhanh: cùng phân khúc phổ thông với Xiaomi 4 Lite nhưng Core 300 gọn và êm hơn cho phòng ngủ 15–22 m², còn Xiaomi 4 Lite lọc mạnh hơn 50% (360 so với 240 m³/h), có màn số PM2.5 và App cho phòng 25–38 m².',
            2390000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-lev-c300.jpg'
        ),
        (
            'Máy lọc không khí Xiaomi Smart Air Purifier 4 Lite',
            'Thông số: Model AC-M17-SC; CADR 360 m³/h; diện tích hãng công bố 25–43 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 22–30 m²; độ ồn 33.4–61 dB; công suất 4–33W (100–240V); nặng 4.8 kg (240 x 240 x 533.5 mm); bảo hành 12 tháng. Hệ lọc 3 lớp hiệu suất cao Xiaomi (99.97% bụi 0.3 µm) và than hoạt tính dạng hạt mức vừa; dùng lõi thay thế BHR5272GL / AC-M17-SC (chu kỳ 6–12 tháng, có chip RFID). Tính năng: cảm biến bụi mịn laser, màn hình LED hiển thị trực tiếp PM2.5, nhiệt độ và độ ẩm, chế độ Auto, App Xiaomi Home, Google Assistant và Alexa. Phù hợp nhất: phòng ngủ lớn hoặc phòng khách chung cư 25–38 m² cần hiệu suất lọc bụi mịn cao nhất trong tầm phổ thông, muốn xem số PM2.5 trực tiếp và điều khiển qua điện thoại. Lý do nên mua: tỷ lệ lưu lượng gió CADR 360 m³/h trên chi phí rất cao, có đủ màn hình LED PM2.5 + nhiệt ẩm + Auto + App, tiết kiệm điện (tối đa 33W) và lõi lọc BHR5272GL kinh tế, dễ tìm. Điểm cần cân nhắc: độ ồn chế độ ngủ 33.4 dB kém êm hơn nhóm Daikin (19 dB) hay Levoit (24 dB); không có ion âm và không tháo được lưới trên để lau cánh quạt như bản Xiaomi 4; khử mùi ở mức vừa. So sánh nhanh: lựa chọn cân bằng hiệu năng và chi phí nhất cho phòng 25–35 m²; muốn thêm ion âm, màn OLED và vệ sinh quạt dễ hơn thì lên Xiaomi 4.',
            2590000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-xia-4lite.jpg'
        ),
        (
            'Máy lọc không khí Xiaomi Smart Air Purifier 4',
            'Thông số: Model AC-M16-SC; CADR 400 m³/h; diện tích hãng công bố 28–48 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 25–35 m²; độ ồn 32.1–64 dB; công suất 4–30W (100–240V); nặng 5.6 kg (250 x 250 x 555 mm); bảo hành 12 tháng. Hệ lọc 3 lớp hiệu suất cao Xiaomi (99.97% bụi 0.3 µm) và than hoạt tính dạng hạt mật độ cao hơn bản Lite; dùng lõi thay thế M16R-FLP-GL / BHR5120GL (chu kỳ 6–12 tháng, có chip RFID). Tính năng: màn hình OLED cảm ứng hiển thị PM2.5/nhiệt độ/độ ẩm, cảm biến laser, chế độ Auto, tạo ion âm (bật/tắt độc lập được trên App), lưới thoát gió trên tháo rời vệ sinh cánh quạt dễ dàng, App Xiaomi Home. Phù hợp nhất: phòng ngủ master hoặc phòng khách chung cư 28–45 m² muốn bản hoàn thiện cao cấp hơn 4 Lite. Lý do nên mua: CADR khỏe 400 m³/h nhưng điện năng tối đa chỉ 30W, có màn hình OLED cảm ứng sắc nét, có ion âm bật tắt tùy chọn và tháo lưới trên vệ sinh cánh quạt cực tiện. Điểm cần cân nhắc: độ ồn chế độ ngủ 32.1 dB và tối đa 64 dB vẫn cao hơn Levoit Core 400S hay Daikin; lõi lọc M16R-FLP-GL dùng riêng, không lắp lẫn với 4 Lite hay 4 Pro. So sánh nhanh: nâng cấp xứng đáng từ 4 Lite về lưu lượng gió, màn OLED, ion âm và khả năng vệ sinh; nếu phòng trên 40 m² và cần gió mạnh nhất thì lên Xiaomi 4 Pro hoặc Levoit Core 400S.',
            3490000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-xia-4.jpg'
        ),
        (
            'Máy lọc không khí Levoit Core 400S',
            'Thông số: CADR 433 m³/h; diện tích hãng công bố 37–83 m² (chuẩn AHAM 4.8 ACH 37 m²); diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 32–45 m²; độ ồn 24–52 dB; công suất 10–38W (220–240V); nặng 5.0 kg (274 x 274 x 520 mm); bảo hành 24 tháng. Hệ lọc 3 lớp trụ tròn 360 độ: màng thô, True HEPA H13 (99.97% bụi 0.3 µm) và than hoạt tính dạng hạt ARC Formula khử mùi tốt; dùng lõi thay thế Core 400S-RF (chu kỳ 6–12 tháng). Tính năng: cảm biến laser PM2.5, màn hình hiện số PM2.5 và vòng đèn AQI, tắt hẳn đèn khi ngủ, chế độ Auto, kết nối App VeSync, Google Assistant và Alexa, không tạo ion. Phù hợp nhất: phòng ngủ master rộng hoặc phòng khách 32–50 m² vừa cần lọc khỏe vừa cần chạy êm ban đêm, nhà có thú cưng hoặc mùi nấu ăn nhẹ, người không muốn dùng công nghệ ion. Lý do nên mua: cân bằng xuất sắc giữa CADR mạnh 433 m³/h và độ ồn thấp 24–52 dB (êm hơn hẳn Xiaomi 4 Pro ở mọi mức gió), thiết kế trụ tròn gọn 5 kg, màng H13 + than hạt ARC khử mùi tốt, bảo hành 24 tháng. Điểm cần cân nhắc: chi phí lõi lọc thay thế Core 400S-RF cao hơn dòng Xiaomi, sức gió tối đa thấp hơn Xiaomi 4 Pro một chút (433 so với 500 m³/h). So sánh nhanh: cùng phân khúc với Xiaomi 4 Pro — chọn Levoit Core 400S nếu ưu tiên độ êm (24–52 dB so với 33.7–65 dB) và thiết kế gọn cho phòng ngủ lớn; chọn Xiaomi 4 Pro nếu cần sức gió lớn nhất cho phòng khách 45–60 m².',
            4690000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-lev-c400s.jpg'
        ),
        (
            'Máy lọc không khí Xiaomi Smart Air Purifier 4 Pro',
            'Thông số: Model AC-M15-SC; CADR 500 m³/h; diện tích hãng công bố 35–60 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 35–48 m²; độ ồn 33.7–65 dB; công suất 5–50W (100–240V); nặng 6.8 kg (275 x 275 x 680 mm); bảo hành 12 tháng. Hệ lọc 3 lớp hiệu suất cao Xiaomi diện tích lớn (99.97% bụi 0.3 µm) kèm lượng than hoạt tính dạng hạt lớn nhất dòng Xiaomi 4; dùng lõi thay thế BHR5061GL / AC-M15-SC (chu kỳ 6–12 tháng, có chip RFID). Tính năng: cảm biến kép PM2.5 và PM10, màn hình OLED hiển thị PM2.5/nhiệt độ/độ ẩm, chế độ Auto, ion âm (bật/tắt được), lưới trên tháo vệ sinh cánh quạt, App Xiaomi Home. Phù hợp nhất: phòng khách rộng, căn hộ mở 40–60 m² hoặc nhà gần mặt đường lớn nhiều bụi mịn lẫn bụi thô cần kéo tụt chỉ số PM2.5 nhanh nhất. Lý do nên mua: CADR 500 m³/h mạnh nhất danh mục, có cảm biến kép PM2.5 và PM10, lượng than hoạt tính dày giúp khử mùi tốt hơn bản thường và lõi lọc thay thế kinh tế hơn các máy cùng công suất lớn. Điểm cần cân nhắc: thân máy cao 68 cm và nặng 6.8 kg hơi cồng kềnh với phòng ngủ nhỏ; độ ồn mức ngủ 33.7 dB và mức tối đa 65 dB ồn hơn Levoit Core 400S hay LG 360 Hit. So sánh nhanh: dẫn đầu về sức gió cho phòng khách 40–60 m²; nếu đặt phòng ngủ rộng hoặc cần độ êm cao hơn thì cân nhắc Levoit Core 400S hoặc LG PuriCare 360 Hit.',
            4790000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-xia-4pro.jpg'
        ),
        (
            'Máy lọc không khí LG PuriCare 360 Hit AS60GHWG0',
            'Thông số: CADR 468 m³/h; diện tích hãng công bố tối đa 60 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 35–48 m²; độ ồn 25–53 dB; công suất 8–41W động cơ Inverter (220–240V); nặng 6.75 kg (315 x 315 x 511 mm); bảo hành 12 tháng. Hệ lọc trụ tròn 360 độ 3 lớp: màng thô, màng HEPA H13 lọc bụi siêu mịn tới PM0.01 và màng than hoạt tính khử mùi khí độc; dùng bộ lọc 360 V-Filter ADQ75153455 (chu kỳ 12 tháng). Tính năng: cảm biến bụi siêu mịn PM1.0 và cảm biến khí gas, chế độ Auto, Ionizer diệt khuẩn, điều khiển App LG ThinQ. Phù hợp nhất: phòng khách 35–55 m² cần máy thương hiệu lớn thiết kế trụ tròn 360 độ sang trọng, cảm biến nhạy bụi siêu mịn PM1.0 và chạy êm hơn Xiaomi 4 Pro. Lý do nên mua: kết hợp lực lọc rất mạnh (CADR 468 m³/h) với động cơ Inverter êm ái (25–53 dB) và tiết kiệm điện (41W), có thêm cảm biến PM1.0 lẫn khí gas và hệ sinh thái LG ThinQ. Điểm cần cân nhắc: thân trụ đường kính 31.5 cm hơi bè ngang, chi phí máy và bộ lọc thay thế ADQ75153455 cao hơn Xiaomi 4 Pro. So sánh nhanh: đắt hơn Xiaomi 4 Pro một bậc nhưng chạy êm hơn rõ rệt (25–53 dB so với 33.7–65 dB), thêm cảm biến PM1.0 và khí gas; rất cân bằng cho phòng khách 35–55 m².',
            5290000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-lg-360hit.jpg'
        ),
        (
            'Máy lọc không khí Coway AP-1009CH',
            'Thông số: CADR khoảng 258 m³/h (4.3 m³/phút); diện tích hãng công bố dưới 33 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 18–25 m²; độ ồn 22–49 dB; công suất 5–38W (220–240V); nặng 5.9 kg (353 x 209 x 655 mm); xuất xứ Hàn Quốc; bảo hành 12 tháng. Hệ lọc 3 lớp tách rời: màng thô rửa nước, màng trung gian khử mùi kháng khuẩn A3 độc quyền Coway và màng HEPA; dùng bộ màng thay thế HEPA + A3 cho AP-1009CH (chu kỳ khoảng 12 tháng). Tính năng: cảm biến bụi với đèn LED đổi màu trực quan, chế độ Auto, nút bấm cơ bền bỉ, không có App và không tạo ion. Phù hợp nhất: phòng ngủ hoặc phòng làm việc 20–30 m² ưu tiên độ bền cơ học nhiều năm, chạy êm 22 dB và khử mùi ẩm mốc/thức ăn tốt nhờ màng A3. Lý do nên mua: độ hoàn thiện và độ bền nổi tiếng của Coway Hàn Quốc, vận hành êm (22–49 dB), 3 màng lọc tách rời giúp bảo trì linh hoạt và khử mùi kháng khuẩn hiệu quả. Điểm cần cân nhắc: CADR 258 m³/h thấp hơn nhiều so với LG 360 Hit hay Winix Zero S trong cùng phân khúc, không có Wi-Fi/App hay màn hình số PM2.5, kiểu dáng hộp đứng cổ điển. So sánh nhanh: hợp phòng dưới 30 m² cần bền bỉ, êm và đơn giản không App; nếu phòng 35–50 m² cần lọc khỏe thì chọn Winix Zero S, LG 360 Hit hoặc Daikin MC55UVM6.',
            5690000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-cow-1009ch.jpg'
        ),
        (
            'Máy lọc không khí Winix Zero S (AZSU330-HWE)',
            'Thông số: Model AZSU330-HWE; CADR khoảng 390 m³/h; diện tích hãng công bố tại Việt Nam 30–45 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 28–40 m²; độ ồn 27–51 dB; công suất 3–34W (220–240V); nặng 7.0 kg (380 x 208 x 600 mm); thương hiệu Hàn Quốc; bảo hành 24 tháng. Hệ lọc 4 cấp: màng thô lưới mịn rửa được, màng than hoạt tính dạng hạt dày AOC Carbon Pellet, màng True HEPA H13 (99.97% bụi 0.3 µm) và công nghệ PlasmaWave (bật/tắt độc lập được); dùng bộ lọc Winix Filter H mã 116130 (chu kỳ 12 tháng). Tính năng: cảm biến chất lượng không khí với đèn 3 màu, chế độ Auto, cảm biến ánh sáng tự giảm đèn và chuyển chế độ ngủ khi phòng tối, không có App. Phù hợp nhất: nhà nuôi chó mèo, nhà hay nấu ăn hoặc có mùi khói thuốc cần khử mùi mạnh trong phòng 30–45 m², người bị dị ứng bụi/phấn hoa. Lý do nên mua: màng than hoạt tính dạng hạt AOC dày khử mùi vượt trội so với màng phủ mỏng, lọc khỏe 390 m³/h nhưng tốn điện rất ít (tối đa 34W) và tối đa chỉ 51 dB, có cảm biến ánh sáng tự ngủ và bảo hành 24 tháng. Điểm cần cân nhắc: không có Wi-Fi/App và không hiện chỉ số PM2.5 dạng số; bộ màng thay thế chính hãng Filter H (116130) có chi phí cao hơn mặt bằng chung. So sánh nhanh: nổi bật nhất tầm trung cao về khử mùi và lọc lông thú cưng; nếu cần App chọn LG 360 Hit, nếu muốn siêu êm 19 dB và ít phải thay màng chọn Daikin MC55UVM6.',
            5790000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-win-zeros.jpg'
        ),
        (
            'Máy lọc không khí Daikin MC55UVM6',
            'Thông số: CADR 330 m³/h (5.5 m³/phút); diện tích hãng công bố dưới 41 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 24–35 m²; độ ồn 19–53 dB (chế độ yên lặng chỉ 19 dB); công suất 8–37W (220–240V); nặng 6.8 kg (270 x 270 x 500 mm); bảo hành 12 tháng. Hệ lọc 3 cấp: màng thô, phin lọc tĩnh điện TAFU-HEPA (99.97% bụi 0.3 µm, mã thay KAFP080B4E, tuổi thọ hãng công bố tới 10 năm và thực tế môi trường bụi Việt Nam dùng bền 3–5 năm trở lên) và màng khử mùi được công nghệ Streamer hỗ trợ tái sinh. Tính năng: bảo vệ kép Streamer + Ion Plasma mật độ 25000 ion/cm³, hút gió 3 hướng thiết kế tháp gọn, 3 cảm biến (bụi thường, PM2.5, mùi), chế độ Auto, đi kèm điều khiển từ xa (remote), không có App và không tạo ẩm. Phù hợp nhất: phòng ngủ 25–38 m² cần siêu êm cho trẻ nhỏ hoặc người khó ngủ, người ngại thay lõi lọc hàng năm muốn tổng chi phí nuôi máy 3–5 năm thấp nhất. Lý do nên mua: chế độ ngủ siêu êm 19 dB ngang tiếng lá rơi, phin tĩnh điện TAFU-HEPA lâu nghẹt giúp tiết kiệm chi phí thay màng dài hạn, công nghệ Streamer + Ion Plasma phân hủy vi khuẩn và mùi hiệu quả. Điểm cần cân nhắc: không có Wi-Fi/App và không hiện số PM2.5 (báo bằng đèn 3 mức), lưu lượng gió 330 m³/h nhỏ hơn LG 360 Hit hay Xiaomi 4 Pro nếu dùng cho phòng khách trên 45 m². So sánh nhanh: đầu tư một lần dùng nhàn nhiều năm; nếu phòng bật điều hòa hay bị khô mũi/khô da thì cân nhắc bản Daikin MCK55TVM6 có thêm tạo ẩm.',
            6190000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-dai-mc55.jpg'
        ),
        (
            'Máy lọc không khí và tạo ẩm Sharp KC-G50EV-W',
            'Thông số: CADR 306 m³/h; diện tích lọc khí hãng công bố 38 m² (diện tích lọc sâu thực tế 22–32 m², diện tích tạo ẩm tối ưu dưới 28 m²); độ ồn 19–52 dB; công suất J-Tech Inverter siêu tiết kiệm 6.5–33W (220–240V); nặng 9.2 kg (345 x 262 x 631 mm); bảo hành 12 tháng. Hệ lọc 4 cấp: màng thô, màng HEPA tuổi thọ cao (mã thay FZ-D40HFE, hãng công bố tới 10 năm và thực tế Việt Nam dùng bền 3–5 năm), màng khử mùi kép và màng tạo ẩm bay hơi tự nhiên không phun sương (bình nước 2.5L, tối đa 450 ml/h). Tính năng: Plasmacluster Ion 7000 ion/cm³, hệ thống 7 cảm biến thông minh (PM2.5, bụi, mùi, nhiệt độ, độ ẩm, ánh sáng, chuyển động), chế độ Auto, không có App. Phù hợp nhất: phòng ngủ dùng điều hòa thường xuyên (15–28 m²) hay bị khô họng khô da, gia đình có trẻ nhỏ, người muốn máy 2-trong-1 siêu êm 19 dB và cực tiết kiệm điện. Lý do nên mua: tạo ẩm bay hơi tự nhiên an toàn cho đồ điện tử (không đọng sương), 7 cảm biến tự vận hành thông minh, J-Tech Inverter chỉ 6.5–33W và màng HEPA bền nhiều năm. Điểm cần cân nhắc: máy nặng 9.2 kg, không có App, cần châm nước sạch và vệ sinh khay ẩm định kỳ 1–2 tuần/lần nếu bật tạo ẩm; không cần thiết nếu phòng vốn ẩm nồm. So sánh nhanh: kinh tế hơn và tiết kiệm điện hơn Daikin MCK55TVM6 (tối đa 33W so với 58W) và nhiều cảm biến hơn, nhưng lưu lượng gió (306 so với 330 m³/h) và tốc độ tạo ẩm (450 so với 500 ml/h) thấp hơn Daikin MCK55TVM6 một chút.',
            6590000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-sha-kcg50.jpg'
        ),
        (
            'Máy lọc không khí và tạo ẩm Daikin MCK55TVM6',
            'Thông số: CADR 330 m³/h (5.5 m³/phút); diện tích lọc khí hãng công bố dưới 41 m² (lọc sâu thực tế 24–35 m², tạo ẩm tối ưu 18–32 m²); độ ồn lọc khí 19–53 dB (tạo ẩm 25–53 dB); công suất 7–58W (220–240V); nặng 9.5 kg (270 x 270 x 718 mm); bảo hành 12 tháng. Hệ lọc 4 cấp: màng thô, phin tĩnh điện TAFU-HEPA (mã thay KAFP080B4E, hãng công bố tới 10 năm và thực tế Việt Nam dùng 3–5 năm trở lên), màng khử mùi tái sinh bằng Streamer và bộ tạo ẩm bay hơi công suất mạnh 500 ml/h (bình nước 2.7L). Tính năng: công nghệ kép Streamer + Ion Plasma 25000 ion/cm³ (đặc biệt Streamer khử khuẩn trực tiếp phin tạo ẩm và nước trong khay), 3 cảm biến (bụi, PM2.5, mùi), cảm biến độ ẩm, remote điều khiển từ xa, không có App. Phù hợp nhất: phòng ngủ master hoặc phòng có trẻ nhỏ chạy điều hòa nhiều / mùa hanh khô cần bù ẩm mạnh và sạch khuẩn, muốn vận hành êm 19 dB và ít tốn tiền thay màng lọc. Lý do nên mua: tạo ẩm khỏe 500 ml/h có Streamer diệt khuẩn trực tiếp phin ẩm giúp giảm hẳn mùi hôi khay nước, siêu êm 19 dB, phin TAFU-HEPA bền nhiều năm và chân đế tháp gọn 27 x 27 cm. Điểm cần cân nhắc: giá cao nhất danh mục, thân máy cao 71.8 cm và nặng 9.5 kg, không có App và vẫn cần vệ sinh khay nước định kỳ. So sánh nhanh: nếu không cần tạo ẩm hãy chọn Daikin MC55UVM6 gọn nhẹ và kinh tế hơn; so với Sharp KC-G50EV-W thì Daikin MCK55TVM6 lọc khỏe hơn (330 so với 306 m³/h), tạo ẩm nhanh hơn (500 so với 450 ml/h) và có Streamer khử khuẩn phin ẩm.',
            7490000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-dai-mck55.jpg'
        ),

        -- ==================== 13 MÀNG LỌC THAY THẾ CHÍNH HÃNG ====================
        (
            'Màng lọc thay thế chính hãng Levoit Core Mini-RF',
            'Mã lõi: Core Mini-RF. Tương thích chính xác với: Máy lọc không khí Levoit Core Mini. Cấu tạo 3 lớp nguyên khối: màng lọc thô, True HEPA lọc 99.97% bụi 0.3 µm và lớp than hoạt tính khử mùi. Chu kỳ thay khuyến nghị: 4–6 tháng tùy mức bụi. Lưu ý: tháo túi nilon bảo vệ trước khi lắp, không rửa bằng nước, không lắp vừa cho Levoit Core 300 hay Core 400S.',
            450000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-lev-mini.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Xiaomi 4 Compact (BHR5861GL / AC-M18-SC)',
            'Mã lõi: BHR5861GL (model AC-M18-SC). Tương thích chính xác với: Máy lọc không khí Xiaomi Smart Air Purifier 4 Compact (AC-M18-SC). Cấu tạo 3 lớp: màng thô, màng lọc hiệu suất cao Xiaomi (99.97% bụi 0.3 µm) và lớp than hoạt tính; tích hợp chip RFID tự nhận diện tuổi thọ trên App Xiaomi Home. Chu kỳ thay khuyến nghị: 6–12 tháng. Lưu ý: không dùng chung cho Xiaomi 4 Lite, Xiaomi 4 hay Xiaomi 4 Pro; không rửa nước.',
            520000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-xia-4compact.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Xiaomi 4 Lite (BHR5272GL / AC-M17-SC)',
            'Mã lõi: BHR5272GL (model AC-M17-SC). Tương thích chính xác với: Máy lọc không khí Xiaomi Smart Air Purifier 4 Lite (AC-M17-SC). Cấu tạo 3 lớp: màng thô, màng lọc hiệu suất cao Xiaomi (99.97% bụi 0.3 µm) và than hoạt tính dạng hạt; tích hợp chip RFID nhận diện chính hãng trên App Xiaomi Home. Chu kỳ thay khuyến nghị: 6–12 tháng. Lưu ý: kích thước riêng cho bản 4 Lite, không lắp vừa bản 4 Compact, bản 4 tiêu chuẩn hay 4 Pro.',
            650000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-xia-4lite.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Xiaomi 4 (M16R-FLP-GL / BHR5120GL)',
            'Mã lõi: M16R-FLP-GL (SKU BHR5120GL). Tương thích chính xác với: Máy lọc không khí Xiaomi Smart Air Purifier 4 bản tiêu chuẩn (AC-M16-SC). Cấu tạo 3 lớp gồm màng thô, màng lọc hiệu suất cao Xiaomi (99.97% bụi 0.3 µm) và than hoạt tính dạng hạt mật độ cao; có chip RFID đồng bộ App Xiaomi Home. Chu kỳ thay khuyến nghị: 6–12 tháng. Lưu ý: không lắp lẫn với bản 4 Lite hay 4 Pro.',
            750000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-xia-4.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Xiaomi 4 Pro (BHR5061GL / AC-M15-SC)',
            'Mã lõi: BHR5061GL (model AC-M15-SC). Tương thích chính xác với: Máy lọc không khí Xiaomi Smart Air Purifier 4 Pro (AC-M15-SC). Lõi kích thước lớn nhất dòng Xiaomi 4 với diện tích giấy lọc rộng đáp ứng CADR 500 m³/h và lượng hạt than hoạt tính nhiều giúp khử mùi tốt; tích hợp chip RFID chính hãng. Chu kỳ thay khuyến nghị: 6–12 tháng. Lưu ý: chỉ dùng cho Xiaomi 4 Pro, không dùng chung với 4 Lite hay 4.',
            950000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-xia-4pro.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Levoit Core 300-RF (HEPA H13)',
            'Mã lõi: Core 300-RF. Tương thích chính xác với: Levoit Core 300 và Levoit Core 300S. Cấu tạo trụ 360 độ 3 lớp gồm màng thô, True HEPA H13 (lọc 99.97% bụi 0.3 µm) và lớp than hoạt tính dạng hạt khử mùi. Chu kỳ thay khuyến nghị: 6–8 tháng. Lưu ý: tháo túi bảo vệ trước khi lắp, không rửa nước, không lắp vừa cho Core Mini hay Core 400S.',
            750000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-lev-c300.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Levoit Core 400S-RF (HEPA H13)',
            'Mã lõi: Core 400S-RF. Tương thích chính xác với: Máy lọc không khí Levoit Core 400S. Cấu tạo trụ tròn 360 độ cỡ lớn gồm màng thô, True HEPA H13 (99.97% bụi 0.3 µm) và than hoạt tính dạng hạt công thức ARC Formula khử mùi nấu ăn, khói và thú cưng tốt. Chu kỳ thay khuyến nghị: 6–12 tháng. Lưu ý: chỉ dùng cho Levoit Core 400S, không rửa nước.',
            1150000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-lev-c400s.jpg'
        ),
        (
            'Màng lọc HEPA chính hãng Sharp FZ-F30HFE',
            'Mã màng: FZ-F30HFE. Tương thích chính xác với: Sharp FP-J30E-A, FP-J30E-B, FP-F30E-C, FP-JM30V-B và KC-F30EV-W. Loại màng: màng lọc bụi mịn HEPA chuẩn lọc 99.97% hạt 0.3 µm (không tích hợp lớp than hoạt tính). Tuổi thọ hãng công bố tới 2 năm tùy môi trường bụi nên chi phí thay theo năm rất thấp. Lưu ý: không rửa nước, chỉ hút bụi nhẹ mặt ngoài; không lắp vừa các dòng Sharp đầu 40/50 như KC-G50EV-W.',
            690000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-sha-f30.jpg'
        ),
        (
            'Màng lọc HEPA chính hãng Sharp FZ-D40HFE',
            'Mã màng: FZ-D40HFE. Tương thích chính xác với: Sharp KC-G50EV-W, KC-G40EV-W, KI-N40V-W và KI-N50V-W. Loại màng: màng lọc bụi mịn HEPA tuổi thọ cao lọc 99.97% hạt 0.3 µm (màng khử mùi tách riêng trên thân máy). Tuổi thọ danh định hãng công bố tới 10 năm theo chuẩn phòng thí nghiệm (thực tế đô thị Việt Nam thường dùng bền 3–5 năm). Lưu ý: không rửa bằng nước, không lắp vừa Sharp FP-J30E-A.',
            1190000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-sha-d40.jpg'
        ),
        (
            'Phin lọc tĩnh điện HEPA chính hãng Daikin KAFP080B4E',
            'Mã phin: KAFP080B4E. Tương thích chính xác với: Daikin MC55UVM6, Daikin MCK55TVM6 và Daikin MC40UVM6. Loại màng: phin lọc tĩnh điện TAFU-HEPA hút giữ 99.97% bụi mịn 0.3 µm và lâu nghẹt gió hơn màng HEPA thường. Tuổi thọ danh định hãng công bố tới 10 năm (thực tế môi trường bụi Việt Nam dùng tốt 3–5 năm trở lên). Lưu ý quan trọng: tuyệt đối không rửa bằng nước vì sẽ làm mất điện tích của phin lọc.',
            1350000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-dai-kafp080.jpg'
        ),
        (
            'Bộ màng lọc 360 V-Filter chính hãng LG ADQ75153455',
            'Mã bộ lọc: ADQ75153455 (360 V-Filter). Tương thích chính xác với: Máy lọc không khí LG PuriCare 360 Hit AS60GHWG0. Cấu tạo trụ tròn 360 độ nguyên khối gồm màng thô, màng HEPA H13 lọc bụi siêu mịn tới PM0.01 và lớp than hoạt tính khử mùi khí độc. Chu kỳ thay khuyến nghị: khoảng 12 tháng. Lưu ý: đối chiếu đúng mã AS60GHWG0 trên tem máy trước khi đặt, không rửa nước.',
            1350000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-lg-360hit.jpg'
        ),
        (
            'Bộ màng lọc chính hãng Winix Filter H (116130) cho Zero S và 5500-2',
            'Mã bộ lọc: Winix Filter H (SKU 116130). Tương thích chính xác với: Winix Zero S (AZSU330-HWE), Winix 5500-2 và Winix AM80. Bộ sản phẩm gồm 1 màng True HEPA H13 (lọc 99.97% bụi 0.3 µm) và 1 màng than hoạt tính dạng hạt AOC Carbon Pellet dày chuyên khử mùi thú cưng, khói thuốc và mùi thức ăn. Chu kỳ thay khuyến nghị: 12 tháng. Lưu ý quan trọng: không nhầm với Winix Filter A (115115) của dòng 5300-2 hay Winix Zero bản cũ.',
            1750000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-win-h.jpg'
        ),
        (
            'Bộ màng lọc chính hãng Coway (HEPA và Khử mùi A3) cho AP-1009CH',
            'Mã bộ lọc: Bộ màng HEPA + Khử mùi trung gian A3 cho Coway AP-1009CH. Tương thích chính xác với: Máy lọc không khí Coway AP-1009CH. Gồm 1 màng trung gian A3 khử mùi kháng khuẩn độc quyền Coway và 1 màng HEPA lọc bụi mịn. Chu kỳ thay khuyến nghị: khoảng 12 tháng (riêng màng thô của máy chỉ cần rửa nước, không phải thay). Lưu ý: đối chiếu đúng model AP-1009CH trên tem máy.',
            890000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-cow-1009ch.jpg'
        ),

        -- ==================== 3 CẢM BIẾN KHÔNG KHÍ & ĐỘ ẨM ====================
        (
            'Cảm biến nhiệt độ và độ ẩm Xiaomi Mi Temperature and Humidity Monitor 2',
            'Thông số: Model LYWSD03MMC; đo nhiệt độ 0–60°C (độ phân giải 0.1°C) và độ ẩm 0–99% RH (độ phân giải 1%); màn hình LCD 1.5 inch kèm biểu tượng cảm xúc độ ẩm dễ chịu; kết nối Bluetooth 4.2 BLE với App Xiaomi Home; dùng 1 pin cúc áo CR2032 bền khoảng 1 năm; kích thước siêu nhỏ 43 x 43 x 12.5 mm; bảo hành 6 tháng. Phù hợp nhất: theo dõi độ ẩm phòng ngủ và phòng điều hòa để biết lúc nào phòng quá khô cần bật tạo ẩm hoặc quá ẩm nồm; dễ mua nhiều chiếc đặt từng phòng. Lý do nên mua: siêu gọn nhẹ, đo chính xác, pin bền gần 1 năm và chi phí thấp nhất danh mục. Điểm cần cân nhắc: không đo được bụi mịn PM2.5 hay CO2, màn hình nhỏ không có đèn nền ban đêm, muốn xem từ xa qua mạng cần thêm Bluetooth Gateway. So sánh nhanh: gọn và kinh tế nhất để xem độ ẩm; muốn màn lớn kèm đồng hồ để bàn chọn Xiaomi Monitor 3; muốn đo PM2.5 và CO2 chọn Qingping Air Monitor Lite.',
            65000,
            'Cảm biến không khí và độ ẩm',
            10,
            'products/curated/sns-xia-th2.jpg'
        ),
        (
            'Cảm biến nhiệt độ và độ ẩm Xiaomi Smart Temperature and Humidity Monitor 3',
            'Thông số: Model MJWSD05MMC; đo nhiệt độ 0–60°C (0.1°C), độ ẩm 0–99% RH (1%) và hiển thị ngày giờ; cảm biến độ chính xác cao cập nhật mỗi 6 giây; màn hình LCD lớn tùy biến bố cục qua App; kết nối Bluetooth 5.0 BLE với Xiaomi Home (tự động hóa qua Bluetooth Mesh Gateway); dùng 1 pin CR2450 bền khoảng 1.5 năm; kích thước 79.6 x 70.2 x 14.5 mm (nặng 72g); bảo hành 12 tháng. Phù hợp nhất: đặt táp đầu giường hoặc bàn làm việc cho gia đình và người lớn tuổi cần số to dễ nhìn, kiêm đồng hồ để bàn và theo dõi độ ẩm phòng điều hòa. Lý do nên mua: màn hình lớn hiển thị rõ cùng lúc nhiệt độ, độ ẩm và giờ giấc, tốc độ cập nhật nhanh 6 giây/lần, pin dùng tới 1.5 năm. Điểm cần cân nhắc: không có đèn nền ban đêm, không đo được bụi mịn PM2.5 hay khí CO2, xem từ xa cần Bluetooth Mesh Gateway. So sánh nhanh: nâng cấp rõ rệt so với Monitor 2 về kích thước màn hình, độ nhạy và tuổi thọ pin.',
            220000,
            'Cảm biến không khí và độ ẩm',
            8,
            'products/curated/sns-xia-th3.jpg'
        ),
        (
            'Máy đo chất lượng không khí 5-trong-1 Qingping Air Monitor Lite',
            'Thông số: Model CGDN1; đo 5 chỉ số gồm bụi mịn PM2.5, bụi PM10, nồng độ khí CO2, nhiệt độ (-10 đến 50°C) và độ ẩm (0–100% RH); màn hình OLED 3 inch sắc nét kèm thanh chạm cảm ứng trên đỉnh; kết nối Wi-Fi 2.4 GHz hỗ trợ trực tiếp Apple HomeKit, Xiaomi Home và Qingping+ (không cần Gateway); pin sạc 2000 mAh trụ khoảng 7 giờ (khuyến nghị cắm dây USB-C cố định); kích thước 85 x 68.4 x 86.3 mm; bảo hành 12 tháng. Phù hợp nhất: kiểm chứng hiệu quả lọc bụi mịn PM2.5 thực tế ngay tại giường ngủ hoặc bàn làm việc (đặc biệt khi dùng các máy lọc không có màn hình số như Sharp, Daikin, Coway, Winix, Levoit Core 300) và cảnh báo phòng ngủ đóng kín bị tăng CO2 gây bí mệt (vì máy lọc không khí không lọc được CO2). Lý do nên mua: thiết bị duy nhất trong shop đo đồng thời PM2.5, PM10 và CO2 chính xác, màn OLED đẹp dễ đọc cả ban đêm, kết nối Wi-Fi trực tiếp vào Apple HomeKit và Xiaomi Home. Điểm cần cân nhắc: pin tích hợp chỉ dùng được khoảng 7 giờ nên thực tế cần cắm nguồn USB-C thường xuyên; chi phí cao hơn nhiều so với nhiệt ẩm kế thông thường. So sánh nhanh: nên chọn nếu cần đo bụi mịn và CO2 thật sự, còn nếu chỉ cần theo dõi độ ẩm cơ bản thì Xiaomi Monitor 2 hoặc 3 đã đủ dùng.',
            1350000,
            'Cảm biến không khí và độ ẩm',
            5,
            'products/curated/sns-qin-airlite.jpg'
        )
) AS curated(name, description, price, category, low_stock_threshold, image_key)
WHERE NOT EXISTS (
    SELECT 1 FROM shopflow.products existing WHERE existing.name = curated.name AND existing.active = TRUE
);

INSERT INTO shopflow.inventory_items (product_id, on_hand_stock, reserved_stock)
SELECT p.id, stock.on_hand_stock, 0
FROM shopflow.products p
JOIN (
    VALUES
        ('Máy lọc không khí Levoit Core Mini', 20),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Compact', 24),
        ('Máy lọc không khí Sharp FP-J30E-A', 18),
        ('Máy lọc không khí Levoit Core 300', 22),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Lite', 28),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4', 20),
        ('Máy lọc không khí Levoit Core 400S', 16),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Pro', 18),
        ('Máy lọc không khí LG PuriCare 360 Hit AS60GHWG0', 14),
        ('Máy lọc không khí Coway AP-1009CH', 12),
        ('Máy lọc không khí Winix Zero S (AZSU330-HWE)', 15),
        ('Máy lọc không khí Daikin MC55UVM6', 14),
        ('Máy lọc không khí và tạo ẩm Sharp KC-G50EV-W', 12),
        ('Máy lọc không khí và tạo ẩm Daikin MCK55TVM6', 10),
        ('Màng lọc thay thế chính hãng Levoit Core Mini-RF', 30),
        ('Màng lọc thay thế chính hãng Xiaomi 4 Compact (BHR5861GL / AC-M18-SC)', 35),
        ('Màng lọc thay thế chính hãng Xiaomi 4 Lite (BHR5272GL / AC-M17-SC)', 40),
        ('Màng lọc thay thế chính hãng Xiaomi 4 (M16R-FLP-GL / BHR5120GL)', 32),
        ('Màng lọc thay thế chính hãng Xiaomi 4 Pro (BHR5061GL / AC-M15-SC)', 28),
        ('Màng lọc thay thế chính hãng Levoit Core 300-RF (HEPA H13)', 30),
        ('Màng lọc thay thế chính hãng Levoit Core 400S-RF (HEPA H13)', 22),
        ('Màng lọc HEPA chính hãng Sharp FZ-F30HFE', 25),
        ('Màng lọc HEPA chính hãng Sharp FZ-D40HFE', 20),
        ('Phin lọc tĩnh điện HEPA chính hãng Daikin KAFP080B4E', 18),
        ('Bộ màng lọc 360 V-Filter chính hãng LG ADQ75153455', 20),
        ('Bộ màng lọc chính hãng Winix Filter H (116130) cho Zero S và 5500-2', 18),
        ('Bộ màng lọc chính hãng Coway (HEPA và Khử mùi A3) cho AP-1009CH', 20),
        ('Cảm biến nhiệt độ và độ ẩm Xiaomi Mi Temperature and Humidity Monitor 2', 50),
        ('Cảm biến nhiệt độ và độ ẩm Xiaomi Smart Temperature and Humidity Monitor 3', 35),
        ('Máy đo chất lượng không khí 5-trong-1 Qingping Air Monitor Lite', 16)
) AS stock(name, on_hand_stock) ON stock.name = p.name
WHERE p.active = TRUE
  AND NOT EXISTS (
      SELECT 1 FROM shopflow.inventory_items i WHERE i.product_id = p.id
  );

-- =====================================================================
-- Multi-image product gallery table & curated gallery seed
-- =====================================================================

CREATE TABLE IF NOT EXISTS shopflow.product_images (
    id          BIGSERIAL    PRIMARY KEY,
    product_id  BIGINT       NOT NULL,
    image_key   VARCHAR(255) NOT NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_product_images_product
        FOREIGN KEY (product_id) REFERENCES shopflow.products(id) ON DELETE CASCADE,
    CONSTRAINT uq_product_images_product_key
        UNIQUE (product_id, image_key)
);

CREATE INDEX IF NOT EXISTS idx_product_images_product_id
    ON shopflow.product_images (product_id, sort_order, id);

INSERT INTO shopflow.product_images (product_id, image_key, sort_order)
SELECT p.id, gallery.image_key, gallery.sort_order
FROM shopflow.products p
JOIN (
    VALUES
        -- 14 Máy lọc không khí (nhiều góc chụp + ảnh lõi lọc tương thích đi kèm)
        ('Máy lọc không khí Levoit Core Mini', 'products/curated/ap-lev-mini.jpg', 1),
        ('Máy lọc không khí Levoit Core Mini', 'products/curated/ap-lev-mini-2.jpg', 2),
        ('Máy lọc không khí Levoit Core Mini', 'products/curated/flt-lev-mini.jpg', 3),

        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Compact', 'products/curated/ap-xia-4compact.jpg', 1),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Compact', 'products/curated/ap-xia-4compact-2.jpg', 2),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Compact', 'products/curated/flt-xia-4compact.jpg', 3),

        ('Máy lọc không khí Sharp FP-J30E-A', 'products/curated/ap-sha-j30e.jpg', 1),
        ('Máy lọc không khí Sharp FP-J30E-A', 'products/curated/ap-sha-j30e-2.jpg', 2),
        ('Máy lọc không khí Sharp FP-J30E-A', 'products/curated/ap-sha-j30e-3.jpg', 3),
        ('Máy lọc không khí Sharp FP-J30E-A', 'products/curated/flt-sha-f30.jpg', 4),

        ('Máy lọc không khí Levoit Core 300', 'products/curated/ap-lev-c300.jpg', 1),
        ('Máy lọc không khí Levoit Core 300', 'products/curated/ap-lev-c300-2.jpg', 2),
        ('Máy lọc không khí Levoit Core 300', 'products/curated/flt-lev-c300.jpg', 3),

        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Lite', 'products/curated/ap-xia-4lite.jpg', 1),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Lite', 'products/curated/ap-xia-4lite-2.jpg', 2),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Lite', 'products/curated/flt-xia-4lite.jpg', 3),

        ('Máy lọc không khí Xiaomi Smart Air Purifier 4', 'products/curated/ap-xia-4.jpg', 1),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4', 'products/curated/ap-xia-4-2.jpg', 2),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4', 'products/curated/flt-xia-4.jpg', 3),

        ('Máy lọc không khí Levoit Core 400S', 'products/curated/ap-lev-c400s.jpg', 1),
        ('Máy lọc không khí Levoit Core 400S', 'products/curated/ap-lev-c400s-2.jpg', 2),
        ('Máy lọc không khí Levoit Core 400S', 'products/curated/flt-lev-c400s.jpg', 3),

        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Pro', 'products/curated/ap-xia-4pro.jpg', 1),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Pro', 'products/curated/ap-xia-4pro-2.jpg', 2),
        ('Máy lọc không khí Xiaomi Smart Air Purifier 4 Pro', 'products/curated/flt-xia-4pro.jpg', 3),

        ('Máy lọc không khí LG PuriCare 360 Hit AS60GHWG0', 'products/curated/ap-lg-360hit.jpg', 1),
        ('Máy lọc không khí LG PuriCare 360 Hit AS60GHWG0', 'products/curated/ap-lg-360hit-2.jpg', 2),
        ('Máy lọc không khí LG PuriCare 360 Hit AS60GHWG0', 'products/curated/ap-lg-360hit-3.jpg', 3),
        ('Máy lọc không khí LG PuriCare 360 Hit AS60GHWG0', 'products/curated/flt-lg-360hit.jpg', 4),

        ('Máy lọc không khí Coway AP-1009CH', 'products/curated/ap-cow-1009ch.jpg', 1),
        ('Máy lọc không khí Coway AP-1009CH', 'products/curated/flt-cow-1009ch.jpg', 2),

        ('Máy lọc không khí Winix Zero S (AZSU330-HWE)', 'products/curated/ap-win-zeros.jpg', 1),
        ('Máy lọc không khí Winix Zero S (AZSU330-HWE)', 'products/curated/ap-win-zeros-2.jpg', 2),
        ('Máy lọc không khí Winix Zero S (AZSU330-HWE)', 'products/curated/ap-win-zeros-3.jpg', 3),
        ('Máy lọc không khí Winix Zero S (AZSU330-HWE)', 'products/curated/flt-win-h.jpg', 4),

        ('Máy lọc không khí Daikin MC55UVM6', 'products/curated/ap-dai-mc55.jpg', 1),
        ('Máy lọc không khí Daikin MC55UVM6', 'products/curated/ap-dai-mc55-2.jpg', 2),
        ('Máy lọc không khí Daikin MC55UVM6', 'products/curated/flt-dai-kafp080.jpg', 3),

        ('Máy lọc không khí và tạo ẩm Sharp KC-G50EV-W', 'products/curated/ap-sha-kcg50.jpg', 1),
        ('Máy lọc không khí và tạo ẩm Sharp KC-G50EV-W', 'products/curated/ap-sha-kcg50-2.jpg', 2),
        ('Máy lọc không khí và tạo ẩm Sharp KC-G50EV-W', 'products/curated/ap-sha-kcg50-3.jpg', 3),
        ('Máy lọc không khí và tạo ẩm Sharp KC-G50EV-W', 'products/curated/flt-sha-d40.jpg', 4),

        ('Máy lọc không khí và tạo ẩm Daikin MCK55TVM6', 'products/curated/ap-dai-mck55.jpg', 1),
        ('Máy lọc không khí và tạo ẩm Daikin MCK55TVM6', 'products/curated/ap-dai-mck55-2.jpg', 2),
        ('Máy lọc không khí và tạo ẩm Daikin MCK55TVM6', 'products/curated/flt-dai-kafp080.jpg', 3),

        -- 13 Màng lọc thay thế (ảnh màng lọc + ảnh máy tương thích để dễ đối chiếu)
        ('Màng lọc thay thế chính hãng Levoit Core Mini-RF', 'products/curated/flt-lev-mini.jpg', 1),
        ('Màng lọc thay thế chính hãng Levoit Core Mini-RF', 'products/curated/ap-lev-mini.jpg', 2),

        ('Màng lọc thay thế chính hãng Xiaomi 4 Compact (BHR5861GL / AC-M18-SC)', 'products/curated/flt-xia-4compact.jpg', 1),
        ('Màng lọc thay thế chính hãng Xiaomi 4 Compact (BHR5861GL / AC-M18-SC)', 'products/curated/ap-xia-4compact.jpg', 2),

        ('Màng lọc thay thế chính hãng Xiaomi 4 Lite (BHR5272GL / AC-M17-SC)', 'products/curated/flt-xia-4lite.jpg', 1),
        ('Màng lọc thay thế chính hãng Xiaomi 4 Lite (BHR5272GL / AC-M17-SC)', 'products/curated/ap-xia-4lite.jpg', 2),

        ('Màng lọc thay thế chính hãng Xiaomi 4 (M16R-FLP-GL / BHR5120GL)', 'products/curated/flt-xia-4.jpg', 1),
        ('Màng lọc thay thế chính hãng Xiaomi 4 (M16R-FLP-GL / BHR5120GL)', 'products/curated/flt-xia-4-2.jpg', 2),
        ('Màng lọc thay thế chính hãng Xiaomi 4 (M16R-FLP-GL / BHR5120GL)', 'products/curated/ap-xia-4.jpg', 3),

        ('Màng lọc thay thế chính hãng Xiaomi 4 Pro (BHR5061GL / AC-M15-SC)', 'products/curated/flt-xia-4pro.jpg', 1),
        ('Màng lọc thay thế chính hãng Xiaomi 4 Pro (BHR5061GL / AC-M15-SC)', 'products/curated/flt-xia-4pro-2.jpg', 2),
        ('Màng lọc thay thế chính hãng Xiaomi 4 Pro (BHR5061GL / AC-M15-SC)', 'products/curated/ap-xia-4pro.jpg', 3),

        ('Màng lọc thay thế chính hãng Levoit Core 300-RF (HEPA H13)', 'products/curated/flt-lev-c300.jpg', 1),
        ('Màng lọc thay thế chính hãng Levoit Core 300-RF (HEPA H13)', 'products/curated/ap-lev-c300.jpg', 2),

        ('Màng lọc thay thế chính hãng Levoit Core 400S-RF (HEPA H13)', 'products/curated/flt-lev-c400s.jpg', 1),
        ('Màng lọc thay thế chính hãng Levoit Core 400S-RF (HEPA H13)', 'products/curated/ap-lev-c400s.jpg', 2),

        ('Màng lọc HEPA chính hãng Sharp FZ-F30HFE', 'products/curated/flt-sha-f30.jpg', 1),
        ('Màng lọc HEPA chính hãng Sharp FZ-F30HFE', 'products/curated/ap-sha-j30e.jpg', 2),

        ('Màng lọc HEPA chính hãng Sharp FZ-D40HFE', 'products/curated/flt-sha-d40.jpg', 1),
        ('Màng lọc HEPA chính hãng Sharp FZ-D40HFE', 'products/curated/ap-sha-kcg50.jpg', 2),

        ('Phin lọc tĩnh điện HEPA chính hãng Daikin KAFP080B4E', 'products/curated/flt-dai-kafp080.jpg', 1),
        ('Phin lọc tĩnh điện HEPA chính hãng Daikin KAFP080B4E', 'products/curated/ap-dai-mc55.jpg', 2),
        ('Phin lọc tĩnh điện HEPA chính hãng Daikin KAFP080B4E', 'products/curated/ap-dai-mck55.jpg', 3),

        ('Bộ màng lọc 360 V-Filter chính hãng LG ADQ75153455', 'products/curated/flt-lg-360hit.jpg', 1),
        ('Bộ màng lọc 360 V-Filter chính hãng LG ADQ75153455', 'products/curated/ap-lg-360hit.jpg', 2),

        ('Bộ màng lọc chính hãng Winix Filter H (116130) cho Zero S và 5500-2', 'products/curated/flt-win-h.jpg', 1),
        ('Bộ màng lọc chính hãng Winix Filter H (116130) cho Zero S và 5500-2', 'products/curated/ap-win-zeros.jpg', 2),

        ('Bộ màng lọc chính hãng Coway (HEPA và Khử mùi A3) cho AP-1009CH', 'products/curated/flt-cow-1009ch.jpg', 1),
        ('Bộ màng lọc chính hãng Coway (HEPA và Khử mùi A3) cho AP-1009CH', 'products/curated/ap-cow-1009ch.jpg', 2),

        -- 3 Cảm biến không khí & độ ẩm (studio + đặt trong phòng thực tế)
        ('Cảm biến nhiệt độ và độ ẩm Xiaomi Mi Temperature and Humidity Monitor 2', 'products/curated/sns-xia-th2.jpg', 1),
        ('Cảm biến nhiệt độ và độ ẩm Xiaomi Mi Temperature and Humidity Monitor 2', 'products/curated/sns-xia-th2-2.jpg', 2),

        ('Cảm biến nhiệt độ và độ ẩm Xiaomi Smart Temperature and Humidity Monitor 3', 'products/curated/sns-xia-th3.jpg', 1),
        ('Cảm biến nhiệt độ và độ ẩm Xiaomi Smart Temperature and Humidity Monitor 3', 'products/curated/sns-xia-th3-2.jpg', 2),

        ('Máy đo chất lượng không khí 5-trong-1 Qingping Air Monitor Lite', 'products/curated/sns-qin-airlite.jpg', 1),
        ('Máy đo chất lượng không khí 5-trong-1 Qingping Air Monitor Lite', 'products/curated/sns-qin-airlite-2.jpg', 2)
) AS gallery(name, image_key, sort_order) ON gallery.name = p.name
WHERE p.active = TRUE
  AND NOT EXISTS (
      SELECT 1 FROM shopflow.product_images pi
      WHERE pi.product_id = p.id AND pi.image_key = gallery.image_key
  );
