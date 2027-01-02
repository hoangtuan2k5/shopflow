-- =====================================================================
-- Flyway migration V16 — Expand curated catalog from 30 to 94 products
-- Keeps all 30 existing V14 curated products and adds 64 mainstream
-- Vietnam-distributed models verified on reputable retailers/official
-- brand stores (Dien may XANH, CellphoneS, FPT Shop, META.vn, Mi Viet
-- Nam, Levoit VN, Sharp VN, Daikin VN, Samsung VN, LG VN, Philips VN,
-- Electrolux VN, TP-Link VN, Aqara VN). Total active catalog:
-- 40 air purifiers + 42 replacement filters + 12 sensors = 94.
-- All 64 new entries carry verified R2 studio images
-- (products/curated/*.jpg, mirrored in frontend/public/demo-images)
-- and product_images gallery rows. Descriptions carry structured
-- specs, pros/cons, and quick comparisons without embedded prices
-- so the chat output guard never trips.
-- =====================================================================

INSERT INTO shopflow.products (name, description, price, active, category, low_stock_threshold, image_key)
SELECT
    extra.name,
    extra.description,
    extra.price,
    TRUE,
    extra.category,
    extra.low_stock_threshold,
    extra.image_key
FROM (
    VALUES
        -- ==================== +26 MÁY LỌC KHÔNG KHÍ (tổng 40) ====================
        (
            'Máy lọc không khí Philips AC0650/10',
            'Thông số: CADR 170 m³/h; diện tích hãng công bố tối đa 44 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 11–14 m²; độ ồn ngủ tối thiểu 19 dB; công suất 12W (220–240V); bảo hành 24 tháng. Hệ lọc 2 lớp: màng thô và màng NanoProtect HEPA (VitaShield, lọc 99.99% hạt siêu nhỏ); dùng lõi thay thế FY0611/30 (chu kỳ khoảng 12 tháng). Tính năng: kết nối App Philips Air+ điều khiển qua điện thoại, chế độ ngủ siêu êm. Phù hợp nhất: phòng ngủ nhỏ 10–15 m², bàn làm việc cần máy nhỏ gọn thương hiệu Hà Lan cực tiết kiệm điện. Lý do nên mua: công suất chỉ 12W, độ ồn ngủ 19 dB, có sẵn App Air+ trong tầm phổ thông và bảo hành 24 tháng. Điểm cần cân nhắc: không có màng than hoạt tính riêng để khử mùi nấu ăn nặng; diện tích hãng công bố 44 m² chỉ là mức lý thuyết, lọc sâu thực tế khoảng 11–14 m². So sánh nhanh: gọn và tiết kiệm điện hơn Levoit Core 300S, cạnh tranh trực tiếp Xiaomi 4 Compact — chọn AC0650/10 nếu ưu tiên độ bền thương hiệu Philips và bảo hành 24 tháng.',
            1790000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-phi-ac0650.jpg'
        ),
        (
            'Máy lọc không khí Sharp FP-J30E-B',
            'Thông số: CADR 180 m³/h; diện tích hãng công bố dưới 23 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 10–16 m²; độ ồn 23–44 dB; công suất 50W (220–240V); màu đen; bảo hành 12 tháng. Hệ lọc 2 lớp: màng thô và màng HEPA (99.97% bụi 0.3 µm), không có màng than hoạt tính riêng; dùng lõi thay thế chính hãng Sharp FZ-F30HFE (tuổi thọ hãng công bố tới 2 năm). Tính năng: công nghệ Plasmacluster Ion mật độ 7000 ion/cm³, chế độ lọc nhanh Haze, hẹn giờ tắt. Phù hợp nhất: phòng ngủ nhỏ 12–18 m² thích tông màu đen dễ phối nội thất, cần công nghệ ion diệt khuẩn. Lý do nên mua: thương hiệu Nhật phổ biến tại FPT Shop và Điện máy XANH, dùng chung màng FZ-F30HFE rất dễ mua chính hãng, có Plasmacluster Ion. Điểm cần cân nhắc: không có cảm biến bụi mịn tự động, không có App và thiếu màng than hoạt tính riêng. So sánh nhanh: giống thông số Sharp FP-J30E-A nhưng vỏ màu đen; nếu cần cảm biến tự động và App cùng tầm nên xem Xiaomi 4 Compact hoặc Philips AC0650/10.',
            2290000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-sha-j30eb.jpg'
        ),
        (
            'Máy lọc không khí Philips AC0950/10',
            'Thông số: CADR 250 m³/h; diện tích hãng công bố tối đa 65 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 16–21 m²; độ ồn 20.5–49.5 dB; công suất tối đa 23W (220–240V); bảo hành 24 tháng. Hệ lọc NanoProtect HEPA kết hợp than hoạt tính (lọc 99.97% hạt 0.003 µm). Tính năng: cảm biến thông minh AeraSense theo dõi chất lượng không khí theo thời gian thực, kết nối điều khiển từ xa qua App Philips Air+. Phù hợp nhất: phòng ngủ vừa 16–24 m² cần cả cảm biến AeraSense nhạy, màng than hoạt tính khử mùi và App ổn định. Lý do nên mua: nâng cấp rõ rệt so với AC0650/10 về CADR (250 so với 170 m³/h), bổ sung than hoạt tính và cảm biến tự động, vẫn rất tiết kiệm điện 23W và ngủ êm 20.5 dB. Điểm cần cân nhắc: diện tích hãng ghi 65 m² cao hơn nhiều mức lọc sâu thực tế 16–21 m², chi phí lõi lọc chính hãng cao hơn dòng Xiaomi phổ thông. So sánh nhanh: lọc khỏe và đầy đủ hơn AC0650/10; so với Xiaomi 4 Lite thì CADR thấp hơn (250 so với 360 m³/h) nhưng bảo hành dài 24 tháng.',
            2890000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-phi-ac0950.jpg'
        ),
        (
            'Máy lọc không khí Levoit Vital 100S',
            'Thông số: CADR 243 m³/h (143 CFM); diện tích hãng công bố tối đa 50–52 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 15–20 m²; độ ồn ngủ 23 dB; công suất 15W (220–240V); bảo hành 24 tháng. Hệ lọc 3 lớp dáng chữ U: màng thô giặt được bắt lông thú, True HEPA H13 và than hoạt tính khử mùi; dùng lõi thay thế Vital 100S-RF (chu kỳ 6–12 tháng). Tính năng: cảm biến bụi, chế độ Auto, Pet Mode hút lông thú cưng, cảm biến ánh sáng tự tắt đèn, kết nối App VeSync, Google Assistant và Alexa. Phù hợp nhất: phòng ngủ 15–22 m² có nuôi chó mèo, thích máy dẹt áp sát tường tiết kiệm diện tích. Lý do nên mua: màng thô giặt được giảm nhanh lông thú bám vào lõi chính, tiết kiệm điện 15W, có sẵn App VeSync và bảo hành 24 tháng. Điểm cần cân nhắc: không có màn hình số PM2.5 trực tiếp trên thân máy, CADR phù hợp phòng nhỏ và vừa chứ không đủ tải phòng khách rộng. So sánh nhanh: chuyên trị thú cưng hơn Levoit Core 300S và Xiaomi 4 Lite; nếu phòng 28–38 m² nên lên Levoit Vital 200S.',
            3390000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-lev-v100s.jpg'
        ),
        (
            'Máy lọc không khí Daikin MC30YVM7',
            'Thông số: CADR 180 m³/h; diện tích hãng công bố dưới 23 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 10–15 m²; độ ồn 19–44 dB; công suất tối đa 25W (220–240V); nặng 4.8 kg (270 x 270 x 450 mm); bảo hành 12 tháng. Hệ lọc 3 lớp hút gió 3 hướng: màng thô, phin lọc tĩnh điện HEPA bền lâu dài và phin khử mùi kết hợp công nghệ Streamer độc quyền Daikin. Tính năng: cảm biến bụi PM2.5, chế độ Auto và Econ, vận hành siêu êm 19 dB ban đêm; không có Wi-Fi/App. Phù hợp nhất: phòng ngủ nhỏ 12–18 m² cần máy Nhật chính hãng bền bỉ, ngủ êm và ít tốn tiền thay màng hàng năm. Lý do nên mua: công nghệ Streamer phân hủy chất độc hại bám trên màng, độ ồn ngủ 19 dB, phin HEPA tuổi thọ cao, thân hình tháp gọn. Điểm cần cân nhắc: lưu lượng gió 180 m³/h chỉ hợp phòng nhỏ, không có kết nối điện thoại và không hiển thị số PM2.5. So sánh nhanh: ngang tầm Sharp FP-J30E-B về diện tích nhưng bền bỉ và tối ưu chi phí thay màng dài hạn hơn nhờ Streamer; nếu cần phòng 20–30 m² thì lên Daikin MC40UVM6-7.',
            3390000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-dai-mc30y.jpg'
        ),
        (
            'Máy lọc không khí Sharp FP-J40E-W',
            'Thông số: CADR 240 m³/h (mức thấp/vừa/cao); diện tích hãng công bố dưới 30 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 15–20 m²; độ ồn 15–45 dB; công suất 23W (220–240V); bảo hành 12 tháng. Hệ lọc 3 lớp: màng thô, màng khử mùi chính hãng FZ-F50DFE và màng HEPA chính hãng FZ-F50HFE (tuổi thọ hãng công bố tới 2 năm). Tính năng: Inverter tiết kiệm điện, Plasmacluster Ion mật độ 7000 ion/cm³, cảm biến bụi, mùi và ánh sáng, chế độ Auto và Haze; không có Wi-Fi/App. Phù hợp nhất: phòng ngủ 15–24 m² cần máy Nhật chạy siêu êm 15 dB và có đủ cảm biến bụi lẫn mùi. Lý do nên mua: độ ồn cực thấp chỉ 15 dB ban đêm, Inverter tiết kiệm điện 23W, linh kiện chính hãng Sharp VN phân phối rộng. Điểm cần cân nhắc: không có màn hình số PM2.5 và thiếu App điều khiển từ xa. So sánh nhanh: nâng cấp rõ so với Sharp FP-J30E-A/B nhờ thêm Inverter, cảm biến bụi/mùi và màng khử mùi riêng; cùng tầm phòng nhưng ít thông minh hơn Levoit Core 300S.',
            3490000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-sha-j40ew.jpg'
        ),
        (
            'Máy lọc không khí Electrolux EP32-25UGA',
            'Thông số: CADR 230 m³/h (chuẩn JEM); diện tích hãng công bố dưới 40 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 15–19 m²; độ ồn 19–49 dB; công suất 25W (220–240V); nặng 3.4 kg (234 x 234 x 403 mm); bảo hành 24 tháng. Hệ lọc 3 lớp trụ tròn 360 độ: màng thô, màng HEPA lọc bụi mịn PM0.3 và than hoạt tính khử mùi. Tính năng: đèn báo chất lượng không khí trực quan, điều khiển cảm ứng, chế độ ngủ siêu êm 19 dB; thiết kế tối giản sang trọng. Phù hợp nhất: phòng ngủ 15–24 m² yêu thích thiết kế tinh tế Bắc Âu của Electrolux, cần gọn nhẹ và êm ban đêm. Lý do nên mua: độ ồn ngủ 19 dB rất êm, nhẹ 3.4 kg dễ bê giữa các phòng, công suất 25W tiết kiệm điện và bảo hành 24 tháng. Điểm cần cân nhắc: công suất lọc vừa phải không hợp phòng khách rộng 40–50 m², chi phí màng lọc thay thế cao hơn Xiaomi phổ thông. So sánh nhanh: thiết kế gọn nhẹ hơn Samsung AX32BG3100GBSV và êm hơn khi ngủ; nếu cần phòng rộng tới 50 m² nên lên Electrolux EP53-46UGA.',
            3590000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-ele-ep32.jpg'
        ),
        (
            'Máy lọc không khí Levoit Core 300S',
            'Thông số: CADR 240–258 m³/h; diện tích hãng công bố 20–41 m² (tối ưu phòng khoảng 20 m²); diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 15–19 m²; độ ồn 24–56 dB; công suất 26W (220–240V); bảo hành 24 tháng. Hệ lọc 3 lớp trụ tròn 360 độ (VortexAir): màng thô, True HEPA H13 (99.97% bụi 0.3 µm) và than hoạt tính; dùng chung hệ lõi Core 300-RF (tiêu chuẩn, Pet Allergy, Toxin Absorber). Tính năng: cảm biến bụi tự động, vòng đèn AQI, công nghệ giảm ồn QuietKEAP, chế độ Auto, kết nối App VeSync và điều khiển giọng nói. Phù hợp nhất: phòng ngủ 15–22 m² muốn bản thông minh có Auto, App và tùy chọn nhiều loại lõi lọc chuyên biệt. Lý do nên mua: độ êm tốt nhờ QuietKEAP, hệ sinh thái lõi Core 300-RF dễ tùy biến theo mùi/thú cưng, App VeSync mượt và bảo hành 24 tháng. Điểm cần cân nhắc: chỉ có vòng màu AQI mà không hiện số PM2.5 trực tiếp trên thân máy, mức gió max 56 dB khá rõ. So sánh nhanh: nâng cấp thông minh so với Core 300 thường nhờ cảm biến bụi, Auto và App; nếu nhà nuôi thú cưng nhiều lông hãy cân nhắc Vital 100S.',
            3690000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-lev-c300s.jpg'
        ),
        (
            'Máy lọc không khí LG PuriCare Aero Hit AS35GGW10',
            'Thông số: CADR 250 m³/h (4.17 m³/phút); diện tích hãng công bố 32–34 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 16–21 m²; độ ồn 25–53 dB; công suất 35W (220–240V); thiết kế trụ tròn 360 độ; bảo hành 12 tháng. Hệ lọc 360 Safe Plus gồm màng thô, HEPA H13 (lọc 99.99% bụi siêu mịn tới PM0.01/PM1.0) và than hoạt tính kèm công nghệ Ionizer; dùng bộ lọc thay thế chính hãng LG PFSAZC01.ASTD (chu kỳ khoảng 12 tháng). Tính năng: cảm biến bụi mịn PM1.0 và khí gas, màn hình LED, đèn báo chất lượng không khí 4 màu, kết nối Wi-Fi qua App LG ThinQ. Phù hợp nhất: phòng ngủ lớn hoặc phòng làm việc 18–26 m² muốn công nghệ cảm biến PM1.0 và Ionizer của LG ở mức đầu tư dễ tiếp cận. Lý do nên mua: thương hiệu LG chính hãng có mặt rộng tại Điện máy XANH, CellphoneS, FPT Shop; có cảm biến PM1.0/gas và App ThinQ chỉ ở tầm trung. Điểm cần cân nhắc: chi phí bộ lọc chính hãng LG cao hơn Xiaomi/Levoit; nếu phòng khách rộng 40–50 m² nên lên LG PuriCare 360 Hit AS60GHWG0. So sánh nhanh: nhỏ gọn và tiết kiệm hơn PuriCare 360 Hit nhưng vẫn giữ cảm biến PM1.0, HEPA H13 và App LG ThinQ.',
            3690000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-lg-aerohit.jpg'
        ),
        (
            'Máy lọc không khí Hafele CF-8116 (537.82.710)',
            'Thông số: CADR 200 m³/h; diện tích hãng công bố 20–25 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 13–17 m²; độ ồn tối đa 60 dB; công suất 30W (220–240V); kích thước 215 x 231 x 375 mm; bảo hành 12 tháng. Hệ lọc 3 lớp (màng thô, HEPA và than hoạt tính) kết hợp đèn UV diệt khuẩn. Tính năng: cảm biến bụi mịn PM2.5, đèn LED báo chất lượng không khí, hẹn giờ linh hoạt; không có App/Wi-Fi. Phù hợp nhất: phòng ngủ hoặc phòng làm việc nhỏ 14–20 m² muốn máy thương hiệu Đức có thêm đèn UV diệt khuẩn. Lý do nên mua: bổ sung đèn UV hỗ trợ khử khuẩn không khí, thiết kế gọn gàng hiện đại, dễ mua tại Điện máy XANH. Điểm cần cân nhắc: độ ồn tối đa 60 dB khá rõ khi bật mức cao, thiếu kết nối điện thoại. So sánh nhanh: gọn hơn Hafele CF-8126s nhưng thiếu kết nối App và gió yếu hơn (200 so với 229 m³/h).',
            3800000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-haf-8116.jpg'
        ),
        (
            'Máy lọc không khí Samsung AX32BG3100GBSV',
            'Thông số: CADR 320 m³/h; diện tích hãng công bố 41 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 21–26 m²; độ ồn tối đa 51 dB; công suất 41W (220–240V); nặng 6.9 kg (349 x 236 x 499 mm); bảo hành 12 tháng. Hệ lọc 3 lớp: màng thô, than hoạt tính khử mùi và màng HEPA lọc bụi mịn PM0.3. Tính năng: đèn báo chất lượng không khí 4 màu, chế độ Auto/Sleep, kết nối Wi-Fi và điều khiển qua App Samsung SmartThings. Phù hợp nhất: phòng ngủ rộng hoặc phòng khách nhỏ 22–32 m² thích hệ sinh thái Samsung SmartThings, dáng máy vuông gọn kê sát tường. Lý do nên mua: CADR khá tốt 320 m³/h, kết nối mượt với SmartThings, độ ồn max dễ chịu 51 dB, dễ mua tại Điện máy XANH và FPT Shop. Điểm cần cân nhắc: thân máy 6.9 kg nặng hơn dòng trụ tròn cùng tầm, không hiển thị số PM2.5 trên thân máy. So sánh nhanh: ngang CADR với Samsung AX40R3030WM nhưng gọn hơn (6.9 so với 9.2 kg) và tích hợp SmartThings tiện hơn.',
            4190000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-sam-ax32.jpg'
        ),
        (
            'Máy lọc không khí Hafele CF-8126s (537.82.720)',
            'Thông số: CADR 229 m³/h; diện tích hãng công bố 30–35 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 15–19 m²; độ ồn 30–62 dB (yếu 30 dB, turbo 62 dB); công suất 38W (220–240V); kích thước 227 x 215 x 500 mm; bảo hành 12 tháng. Hệ lọc 3 lớp (màng thô, HEPA, than hoạt tính) kèm đèn UV diệt khuẩn. Tính năng: cảm biến bụi mịn PM2.5, đèn LED báo chất lượng không khí, hẹn giờ và kết nối Wi-Fi điều khiển qua App. Phù hợp nhất: phòng ngủ 16–24 m² cần đèn UV diệt khuẩn kèm điều khiển App từ xa. Lý do nên mua: nâng cấp so với CF-8116 nhờ bổ sung App Wi-Fi và lưu lượng gió lớn hơn, thiết kế mỏng gọn dễ đặt sát tường. Điểm cần cân nhắc: mức gió yếu vẫn 30 dB (ồn hơn nhóm 15–20 dB của Sharp/Daikin/Philips) và Turbo lên tới 62 dB; cần kiểm tra tồn kho linh kiện vì một số chi nhánh đã bán hết lô mới. So sánh nhanh: cùng tầm nhưng lưu lượng gió thấp hơn Samsung AX32BG3100GBSV (229 so với 320 m³/h); chọn CF-8126s nếu ưu tiên đèn UV.',
            4190000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-haf-8126s.jpg'
        ),
        (
            'Máy lọc không khí Sharp FP-J50V-H',
            'Thông số: CADR 240–306 m³/h; diện tích hãng công bố dưới 40 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 18–24 m²; độ ồn ngủ 15 dB đến tối đa 51 dB; công suất tối đa 39W (220–240V); bảo hành 12 tháng. Hệ lọc 3 lớp: màng thô, màng khử mùi than hoạt tính và màng HEPA chính hãng Sharp (tuổi thọ công bố tới 2 năm). Tính năng: Inverter, Plasmacluster Ion mật độ 7000 ion/cm³, cảm biến bụi/mùi/ánh sáng, kết nối Wi-Fi Sharp Air App (AIoT), chế độ Auto và Haze. Phù hợp nhất: phòng ngủ lớn hoặc phòng làm việc 20–28 m² muốn độ êm đặc trưng của Sharp kèm điều khiển từ xa qua App. Lý do nên mua: độ ồn ngủ siêu êm 15 dB, có AIoT điều khiển qua điện thoại, cảm biến ánh sáng thông minh và tiết kiệm điện Inverter. Điểm cần cân nhắc: giao diện App Sharp chưa mượt bằng Xiaomi Home hay VeSync, không hiện số PM2.5 trực tiếp trên thân máy. So sánh nhanh: hơn FP-J40E-W nhờ thêm kết nối Wi-Fi AIoT; nếu phòng nhỏ hơn không cần App thì FP-J40E-W kinh tế hơn.',
            4290000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-sha-j50vh.jpg'
        ),
        (
            'Máy lọc không khí Sharp Purefit Mini FP-S40V-W',
            'Thông số: CADR / lưu lượng gió tối đa 240 m³/h; diện tích hãng công bố dưới 30 m² (chuẩn JEMA); diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 15–20 m²; độ ồn 24–46 dB; công suất 23W (220–240V); thiết kế dòng Purefit Mini hút gió 2 bên gọn gàng; bảo hành 12 tháng. Hệ lọc 3 lớp: màng thô, màng lọc 2 trong 1 HEPA và khử mùi chính hãng Sharp FZ-S40S2E (Micro HEPA Plus). Tính năng: công nghệ Plasmacluster Ion mật độ 7000 ion/cm³, Inverter tiết kiệm điện, cảm biến chất lượng không khí. Phù hợp nhất: phòng ngủ 15–24 m² yêu thích kiểu dáng tối giản bo cong đời mới của Sharp, dễ đặt sát tường hoặc trong góc nhỏ. Lý do nên mua: ngoại hình hiện đại gọn hơn hẳn dòng FP-J truyền thống, độ ồn tối đa chỉ 46 dB, tiết kiệm điện 23W, dùng màng 2 trong 1 FZ-S40S2E dễ thay thế cùng lúc. Điểm cần cân nhắc: chi phí màng 2 trong 1 FZ-S40S2E cao hơn mua lẻ một tấm HEPA đời cũ. So sánh nhanh: đời mới đẹp hơn FP-J40E-W với cùng lưu lượng 240 m³/h, công suất 23W và diện tích dưới 30 m².',
            4390000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-sha-s40vw.jpg'
        ),
        (
            'Máy lọc không khí Levoit Vital 200S',
            'Thông số: CADR 416 m³/h (245 CFM); diện tích hãng công bố tối đa 88–95 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 28–35 m²; độ ồn 24–54 dB; công suất 30W (220–240V); nặng 5.9 kg; bảo hành 24 tháng. Hệ lọc 3 lớp chữ U: màng thô giặt được bắt lông thú, True HEPA H13 và than hoạt tính dạng hạt ARC Formula khử mùi nặng; dùng lõi thay thế Vital 200S-RF (LRF-V201-WASR, chu kỳ 6–12 tháng). Tính năng: cảm biến bụi laser nhạy, Pet Mode, Auto Mode, cảm biến ánh sáng tự tắt đèn, kết nối App VeSync, Google Assistant và Alexa. Phù hợp nhất: phòng ngủ master hoặc phòng khách 26–38 m² có nuôi chó mèo cần lọc sạch lông, mùi hôi và chạy êm ban đêm. Lý do nên mua: CADR mạnh 416 m³/h nhưng ngủ chỉ 24 dB, than hạt ARC khử mùi tốt, màng thô giặt rửa được, phân phối chính hãng rộng tại CellphoneS và META.vn, bảo hành 24 tháng. Điểm cần cân nhắc: dáng hộp ngang chiếm chiều rộng hơn dáng trụ tròn Core 400S; không hiện số PM2.5 trực tiếp trên thân máy. So sánh nhanh: chuyên trị thú cưng tốt hơn Core 400S và Xiaomi 4 Pro; nâng cấp rõ so với Vital 100S về sức gió và cảm biến laser.',
            4590000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-lev-v200s.jpg'
        ),
        (
            'Máy lọc không khí Samsung AX40R3030WM/SV',
            'Thông số: CADR 311 m³/h; diện tích hãng công bố 40 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 21–26 m²; độ ồn tối đa 48 dB; công suất 40W (220–240V); nặng 9.2 kg (350 x 350 x 640 mm); bảo hành 12 tháng. Hệ lọc 3 lớp: màng thô, than hoạt tính và HEPA lọc bụi mịn PM0.3/PM2.5; dùng bộ lọc Samsung CFX-G100/GB. Tính năng: cảm biến bụi và mùi, đèn báo AQI 4 màu, chế độ Auto/Sleep, khóa trẻ em; thiết kế khối đứng hiện đại có khe gió rộng. Phù hợp nhất: phòng ngủ lớn hoặc phòng khách nhỏ 22–32 m² thích máy Samsung chạy ổn định, độ ồn tối đa thấp 48 dB. Lý do nên mua: độ ồn max chỉ 48 dB (êm hơn AX32BG3100GBSV), hoàn thiện chắc chắn, bộ lọc thay thế chính hãng CFX-G100/GB dễ tìm. Điểm cần cân nhắc: thân máy nặng 9.2 kg, không có bánh xe, không có Wi-Fi SmartThings như AX32/AX60. So sánh nhanh: êm hơn AX32BG3100GBSV (48 so với 51 dB) nhưng nặng hơn và thiếu SmartThings; nếu cần phòng rộng tới 60 m² nên lên Samsung AX60R5080WD/SV.',
            4690000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-sam-ax40.jpg'
        ),
        (
            'Máy lọc không khí Sharp FP-J60E-W',
            'Thông số: CADR 396 m³/h; diện tích hãng công bố dưới 48 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 26–32 m²; độ ồn 15–43 dB; công suất 38W (220–240V); nặng 10.6 kg; bảo hành 12 tháng. Hệ lọc 3 lớp: màng thô, màng khử mùi chính hãng Sharp FZ-J80DFE và màng HEPA chính hãng Sharp FZ-J80HFE (tuổi thọ công bố tới 2 năm). Tính năng: Plasmacluster Ion mật độ cao 25000 ion/cm³, Inverter tiết kiệm điện, cảm biến bụi mịn PM2.5/mùi/ánh sáng; không có Wi-Fi/App. Phù hợp nhất: phòng khách hoặc phòng ngủ master 28–38 m² cần ion mật độ cao và máy chạy cực êm ngay cả ở mức gió mạnh. Lý do nên mua: độ ồn mức cao nhất chỉ 43 dB (êm nhất phân khúc gần 400 m³/h), Plasmacluster 25000 ion/cm³, tiêu thụ điện thấp 38W. Điểm cần cân nhắc: nặng 10.6 kg không có bánh xe, không có App điều khiển từ xa. So sánh nhanh: dùng chung cặp màng FZ-J80HFE và FZ-J80DFE với FP-J80EV-H; tiết kiệm hơn J80EV nếu không cần Wi-Fi AIoT.',
            4890000,
            'Máy lọc không khí',
            2,
            'products/curated/ap-sha-j60ew.jpg'
        ),
        (
            'Máy lọc không khí Electrolux EP53-46UGA',
            'Thông số: CADR 409 m³/h; diện tích hãng công bố 52 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 28–34 m²; độ ồn 20–53 dB; công suất 40W (220–240V); nặng 5.8 kg (282 x 282 x 558 mm); bảo hành 24 tháng. Hệ lọc đa lớp trụ tròn 360 độ kết hợp đèn UV diệt khuẩn (theo cấu hình dòng UltimateHome 500 tại Điện máy XANH). Tính năng: cảm biến chất lượng không khí, điều khiển cảm ứng và App điện thoại, chế độ ngủ êm 20 dB. Phù hợp nhất: phòng khách hoặc phòng ngủ rộng 30–42 m² thích kiểu dáng Bắc Âu sang trọng và cần thêm UV diệt khuẩn. Lý do nên mua: CADR khỏe 409 m³/h, ngủ rất êm 20 dB, gọn 5.8 kg, có sẵn đèn UV và bảo hành 24 tháng. Điểm cần cân nhắc: chi phí đầu tư và linh kiện cao hơn dòng Xiaomi 4 Pro; độ ồn max 53 dB hơi rõ khi bật turbo. So sánh nhanh: mạnh hơn hẳn Electrolux EP32-25UGA (409 m³/h); cạnh tranh trực tiếp LG PuriCare 360 Hit AS60GHWG0 và Levoit Core 400S.',
            5390000,
            'Máy lọc không khí',
            2,
            'products/curated/ap-ele-ep53.jpg'
        ),
        (
            'Máy lọc không khí Daikin MC40UVM6-7',
            'Thông số: CADR 240 m³/h; diện tích hãng công bố 18–31 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 15–20 m²; độ ồn 19–49 dB; công suất 23W (220–240V); nặng 6.8 kg (270 x 270 x 500 mm); bảo hành 12 tháng. Hệ lọc 3 lớp hút 3 hướng: màng thô, phin lọc tĩnh điện HEPA bền lâu dài và phin khử mùi kết hợp công nghệ Streamer. Tính năng: cảm biến bụi PM2.5, bụi thô và cảm biến mùi độ nhạy cao, chế độ Auto và Econ; không có App/Wi-Fi. Phù hợp nhất: phòng ngủ vừa 16–25 m² ưu tiên máy Nhật siêu bền, có cả cảm biến mùi và ít tốn tiền thay màng. Lý do nên mua: thêm cảm biến mùi nhạy hơn Daikin MC30YVM7, ngủ êm 19 dB, công suất 23W cực tiết kiệm điện. Điểm cần cân nhắc: không có màn hình số PM2.5, không có App, khối lượng 6.8 kg khá đầm tay. So sánh nhanh: nằm giữa Daikin MC30YVM7 và MC55UVM6 — đáng chọn hơn MC30 nếu phòng từ 18–25 m² hoặc cần cảm biến mùi.',
            5390000,
            'Máy lọc không khí',
            3,
            'products/curated/ap-dai-mc40.jpg'
        ),
        (
            'Máy lọc không khí Sharp FP-J80EV-H',
            'Thông số: CADR 480 m³/h (mức thấp 60, vừa 288, cao 480 m³/h); diện tích hãng công bố dưới 62 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 33–39 m²; độ ồn 15–47 dB; công suất 48W (220–240V); nặng 10.6 kg; bảo hành 12 tháng. Hệ lọc 3 lớp: màng thô, màng khử mùi chính hãng Sharp FZ-J80DFE và màng HEPA chính hãng Sharp FZ-J80HFE (tuổi thọ công bố tới 2 năm). Tính năng: Plasmacluster Ion mật độ cao 25000 ion/cm³, Inverter, kết nối Wi-Fi Sharp Air App (AIoT), cảm biến PM2.5/mùi/nhiệt ẩm/ánh sáng. Phù hợp nhất: phòng khách lớn 35–48 m² muốn sức gió mạnh, ion mật độ cao và chạy cực êm. Lý do nên mua: CADR 480 m³/h nhưng ồn max chỉ 47 dB và mức ngủ 15 dB, đủ cảm biến nhiệt ẩm và AIoT, linh kiện chính hãng Sharp VN bán công khai. Điểm cần cân nhắc: rất nặng 10.6 kg không có bánh xe, App Sharp giao diện chưa mượt bằng VeSync/Xiaomi. So sánh nhanh: êm hơn hẳn Xiaomi 4 Pro (47 so với 65 dB) và Samsung AX60R5080WD/SV ở mức tối đa; là mẫu không tạo ẩm mạnh nhất của Sharp tại Việt Nam.',
            6490000,
            'Máy lọc không khí',
            2,
            'products/curated/ap-sha-j80evh.jpg'
        ),
        (
            'Máy lọc không khí Samsung AX60R5080WD/SV',
            'Thông số: CADR 467 m³/h; diện tích hãng công bố 60 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 32–38 m²; độ ồn tối đa 50 dB; công suất 60W (220–240V); nặng 11.2 kg (360 x 293 x 783 mm); bảo hành 12 tháng. Hệ lọc 3 lớp: màng thô, than hoạt tính khử mùi và HEPA lọc bụi siêu mịn PM0.3/PM1.0/PM2.5. Tính năng: cảm biến laser PM1.0, bánh xe di chuyển tiện lợi, khóa trẻ em, chế độ Auto/Sleep, kết nối Wi-Fi qua App SmartThings. Phù hợp nhất: phòng khách rộng hoặc căn hộ 35–48 m² cần đẩy gió mạnh 3 hướng, dễ lăn giữa phòng khách và phòng ăn. Lý do nên mua: có sẵn bánh xe hiếm thấy ở tầm này, cảm biến laser PM1.0, độ ồn tối đa dễ chịu 50 dB, tích hợp SmartThings mượt. Điểm cần cân nhắc: kích thước khá cao 783 mm và nặng 11.2 kg, công suất 60W nhỉnh hơn Electrolux EP53. So sánh nhanh: mạnh hơn Samsung AX40R3030WM rất nhiều và có bánh xe lẫn Wi-Fi; đối thủ trực tiếp của Sharp FP-J80EV-H và Levoit Core 600S.',
            6690000,
            'Máy lọc không khí',
            2,
            'products/curated/ap-sam-ax60.jpg'
        ),
        (
            'Máy lọc không khí Levoit Core 600S',
            'Thông số: CADR 697 m³/h (410 CFM); diện tích hãng công bố tối đa 147 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 48–56 m²; độ ồn 26–55 dB; công suất 49W (220–240V); nặng 6.2 kg (313 x 313 x 600 mm); bảo hành 24 tháng. Hệ lọc 3 lớp trụ tròn 360 độ: màng thô, True HEPA H13 và than hoạt tính dạng hạt ARC Formula; dùng lõi thay thế Core 600S-RF (chu kỳ 6–12 tháng). Tính năng: cảm biến laser AirSight Plus, màn hình số PM2.5 + vòng màu AQI, cảm biến ánh sáng tự tắt đèn, App VeSync và điều khiển giọng nói. Phù hợp nhất: phòng khách lớn, căn hộ studio mở hoặc văn phòng 45–60 m² cần lưu lượng cực mạnh mà thân vẫn gọn nhẹ. Lý do nên mua: CADR 697 m³/h vượt trội trong tầm tiền, nặng chỉ 6.2 kg, công suất 49W tiết kiệm điện, bảo hành 24 tháng. Điểm cần cân nhắc: không có bánh xe, chi phí lõi lọc Core 600S-RF cao hơn dòng Core 400S. So sánh nhanh: mạnh hơn Samsung AX60R5080WD/SV và Sharp FP-J80EV-H; nếu muốn rộng hơn nữa tới 100 m² nên xem Xiaomi Air Purifier Max.',
            6990000,
            'Máy lọc không khí',
            2,
            'products/curated/ap-lev-c600s.jpg'
        ),
        (
            'Máy lọc không khí Xiaomi Smart Air Purifier Max',
            'Thông số: CADR lên tới 1006.5 m³/h; diện tích hãng công bố 63–120 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 68–80 m²; độ ồn ngủ 19.1 dB đến tối đa 68 dB; công suất 86W (220–240V); bảo hành 12 tháng. Hệ lọc nhiều lớp công suất lớn kèm module chuyên dụng. Tính năng: hệ thống 6 cảm biến thông minh, màn hình hiển thị trực quan, kết nối Wi-Fi qua App Mi Home và điều khiển giọng nói. Phù hợp nhất: phòng khách thông tầng, biệt thự, văn phòng làm việc hoặc phòng học 60–90 m². Lý do nên mua: CADR khủng nhất shop (trên 1000 m³/h) ở mức đầu tư rất cạnh tranh tại CellphoneS, ngủ rất êm 19.1 dB, tích hợp trọn hệ sinh thái Mi Home. Điểm cần cân nhắc: công suất điện 86W và mức ồn tối đa 68 dB khá cao khi chạy max, thân máy lớn cần đặt ở góc thoáng rộng. So sánh nhanh: vượt trội Levoit Core 600S và EverestAir về lưu lượng gió thuần; lưu ý khác với bản Mijia Smart Air Purifier Max EU (70W) đang bán tại Điện máy XANH.',
            7490000,
            'Máy lọc không khí',
            2,
            'products/curated/ap-xia-max.jpg'
        ),
        (
            'Máy lọc không khí Levoit EverestAir',
            'Thông số: CADR 605–612 m³/h (360 CFM); diện tích hãng công bố phòng khách rất lớn; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 42–48 m²; độ ồn 24–56 dB; công suất tiết kiệm điện dòng cao cấp (220–240V); bảo hành 24 tháng. Hệ lọc cao cấp 3 lớp kèm cảm biến bụi laser; dùng bộ lọc thay thế chính hãng Levoit EverestAir (LRF-E551-WEUR). Tính năng: cửa gió điều hướng góc thông minh, màn hình số PM2.5, chế độ Auto/Sleep, kết nối App VeSync. Phù hợp nhất: phòng khách rộng 40–55 m² thích thiết kế dáng mỏng hiện đại cao cấp của Levoit thay vì dáng trụ tròn. Lý do nên mua: hoàn thiện cao cấp hàng đầu nhà Levoit, CADR 605 m³/h khỏe nhưng ngủ chỉ 24 dB, cửa gió chỉnh góc linh hoạt, dễ mua lõi lọc LRF-E551-WEUR tại META.vn, bảo hành 24 tháng. Điểm cần cân nhắc: mức đầu tư cao hơn Core 600S trong khi CADR thấp hơn một chút (605 so với 697 m³/h). So sánh nhanh: thiên về thiết kế mỏng sang và điều hướng gió so với Core 600S; nếu cần bù ẩm cùng tầm hãy xem Daikin MCK70ZVM7.',
            9250000,
            'Máy lọc không khí',
            2,
            'products/curated/ap-lev-everest.jpg'
        ),
        (
            'Máy lọc không khí và tạo ẩm Daikin MCK70ZVM7',
            'Thông số: CADR 420 m³/h; diện tích hãng công bố 48 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 29–34 m²; độ ồn ngủ 18 dB đến tối đa 54 dB; công suất 82W (220–240V); bảo hành 12 tháng. Hệ lọc cao cấp gồm màng thô, phin lọc tĩnh điện TAFU-HEPA bền lâu dài, phin khử mùi kết hợp Twin Streamer và tạo ẩm bay hơi khử khuẩn. Tính năng: màn hình Daikin EYE, kết nối Wi-Fi qua App D-Mobile, Pet Mode và chế độ bù ẩm thông minh. Phù hợp nhất: phòng ngủ master hoặc phòng khách 28–42 m² bật điều hòa thường xuyên hoặc mùa hanh khô miền Bắc cần vừa lọc mạnh vừa tạo ẩm sạch. Lý do nên mua: phân phối chính hãng tại Điện máy XANH, Twin Streamer khử khuẩn nước tạo ẩm, màng TAFU-HEPA bền nhiều năm, ngủ cực êm 18 dB và có Wi-Fi. Điểm cần cân nhắc: máy nặng và lớn, công suất điện 82W cao, cần vệ sinh khay nước định kỳ hàng tuần. So sánh nhanh: bản cao cấp vượt trội Daikin MCK55TVM6 về diện tích, bù ẩm, Twin Streamer và Wi-Fi.',
            9804000,
            'Máy lọc không khí',
            2,
            'products/curated/ap-dai-mck70z.jpg'
        ),
        (
            'Máy lọc không khí LG PuriCare 360 Alpha Double AS10GDBY0',
            'Thông số: CADR 810 m³/h; diện tích hãng công bố lên tới 104 m²; diện tích lọc sâu thực tế (4.8 ACH, trần 2.8m) 56–65 m²; độ ồn 26–53 dB; công suất 72W (220–240V); thiết kế 2 tầng lọc 360 độ cao cấp; bảo hành 12 tháng. Hệ lọc 360 độ 2 tầng HEPA H13 lọc 99.99% bụi siêu mịn PM0.01 kết hợp công nghệ diệt khuẩn kép UVnano và Ion âm. Tính năng: bộ đẩy khí sạch Clean Booster xoay đẩy gió xa, chế độ thú cưng Pet Care, cảm biến bụi mịn và gas, kết nối App LG ThinQ. Phù hợp nhất: phòng khách căn hộ cao cấp, biệt thự hoặc sảnh văn phòng rộng 60–100 m² cần thiết kế 2 tầng đẳng cấp. Lý do nên mua: CADR 810 m³/h rất mạnh nhưng max chỉ 53 dB, diệt khuẩn kép UVnano + Ion, Pet Care chuyên biệt, hàng chính hãng bán rộng tại Điện máy XANH. Điểm cần cân nhắc: mức đầu tư cao nhất shop và cần thay đồng thời 2 bộ lọc 360 định kỳ. So sánh nhanh: gấp đôi công suất và diện tích so với bản Single AS65GDBY0; nếu cần tiết kiệm chi phí thuần cho phòng lớn thì Xiaomi Air Purifier Max rẻ hơn nhiều.',
            22490000,
            'Máy lọc không khí',
            1,
            'products/curated/ap-lg-as10g.jpg'
        ),
        -- ==================== +29 MÀNG LỌC KHÔNG KHÍ (tổng 42) ====================
        (
            'Lõi lọc không khí chính hãng Xiaomi Mi HEPA (SCG4021GL)',
            'Thông số: Mã SCG4021GL; lõi trụ tròn chính hãng Xiaomi có chip RFID nhận diện tuổi thọ; chu kỳ thay khuyến nghị 6–12 tháng. Cấu tạo 3 lớp: màng thô, màng lọc HEPA hiệu suất cao và than hoạt tính khử mùi cơ bản. Tương thích chính xác: dùng cho các dòng Xiaomi Mi Air Purifier thế hệ 2, 2S, 2H, 3, 3C, 3H và Pro (KHÔNG lắp vừa series 4 mới). Lý do nên mua: hàng chính hãng phân phối tại META.vn, giữ đúng lưu lượng gió thiết kế và báo tuổi thọ chính xác trên App Mi Home. Điểm cần cân nhắc: không dùng chung được với Xiaomi 4 Compact, 4 Lite, 4 hay 4 Pro. So sánh nhanh: lựa chọn tiêu chuẩn kinh tế hơn Formaldehyde S1 (SCG4026GL) cho các máy Xiaomi Gen 2/3.',
            520000,
            'Màng lọc không khí',
            5,
            'products/curated/flt-xia-scg4021.jpg'
        ),
        (
            'Lõi lọc không khí chính hãng Xiaomi Formaldehyde S1 (SCG4026GL)',
            'Thông số: Mã SCG4026GL (màu xanh lá chuyên khử formaldehyde); lõi trụ tròn chính hãng Xiaomi có chip RFID; chu kỳ thay khuyến nghị 6–12 tháng. Cấu tạo 3 lớp: màng thô, lớp lọc bụi mịn và tăng cường than hoạt tính hấp thụ formaldehyde/mùi sơn nội thất. Tương thích chính xác: dùng cho các dòng Xiaomi Mi Air Purifier Gen 2, 2S, 2H, 3, 3C, 3H và Pro (KHÔNG lắp vừa series 4). Lý do nên mua: tối ưu riêng cho nhà mới sửa, mùi nội thất gỗ công nghiệp và khói thuốc. Điểm cần cân nhắc: chi phí cao hơn bản xám tiêu chuẩn SCG4021GL và không lắp lẫn được cho series 4. So sánh nhanh: cùng khung với SCG4021GL — chọn S1 xanh lá nếu ưu tiên khử mùi formaldehyde/VOC.',
            690000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-xia-scg4026.jpg'
        ),
        (
            'Lõi lọc không khí chính hãng Xiaomi 4 Pro (BHR5062GL)',
            'Thông số: Mã BHR5062GL; lõi lọc trụ tròn chính hãng Xiaomi tích hợp chip RFID; chu kỳ thay khuyến nghị 6–12 tháng. Cấu tạo 3 lớp: màng thô, màng lọc hiệu suất cao (99.97% bụi 0.3 µm) và than hoạt tính khử mùi. Tương thích chính xác: dùng cho Xiaomi Smart Air Purifier 4 Pro (kiểm tra đúng tem máy và mã hộp vì dòng 4 Pro có cả mã phân phối BHR5061GL và BHR5062GL tùy lô thị trường). Lý do nên mua: niêm yết chính hãng tại META.vn, bảo đảm chuẩn khí động học và đồng bộ phần trăm lõi trên App Mi Home. Điểm cần cân nhắc: không lắp vừa Xiaomi 4 thường hay 4 Lite. So sánh nhanh: khác chiều cao với lõi 4 Lite (BHR5272GL) và lõi Elite (BHR6358GL).',
            990000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-xia-bhr5062.jpg'
        ),
        (
            'Lõi lọc không khí chính hãng Xiaomi Pro H (BHR4282GL)',
            'Thông số: Mã BHR4282GL; lõi lọc cỡ lớn chính hãng Xiaomi có chip RFID; chu kỳ thay khuyến nghị 10–14 tháng. Cấu tạo 3 lớp: màng thô, màng lọc hiệu suất cao và than hoạt tính dạng trụ lớn khử mùi. Tương thích chính xác: chỉ dùng cho Xiaomi Mi Air Purifier Pro H (KHÔNG lắp vừa bản Pro thường, Xiaomi 4 Pro hay Elite). Lý do nên mua: tiết diện lọc lớn dùng bền gần 1 năm hoặc hơn, nguồn hàng chính hãng tại META.vn. Điểm cần cân nhắc: thân lõi cao và nặng, chi phí cao hơn lõi 4 Pro; tuyệt đối không rửa nước. So sánh nhanh: chỉ dành riêng cho Pro H; kiểm tra đúng tên máy trên tem trước khi đặt.',
            1120000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-xia-proh.jpg'
        ),
        (
            'Lõi lọc không khí chính hãng Xiaomi Elite (BHR6358GL)',
            'Thông số: Mã BHR6358GL; lõi lọc cỡ lớn chính hãng Xiaomi tích hợp chip RFID; chu kỳ thay khuyến nghị 10–14 tháng. Cấu tạo 3 lớp: màng thô, màng lọc hiệu suất cao (99.98% bụi 0.3 µm) và than hoạt tính hàm lượng i-ốt cao khử mùi và VOC. Tương thích chính xác: chỉ dùng cho Xiaomi Smart Air Purifier Elite (KHÔNG lắp vừa 4 Pro hay Pro H). Lý do nên mua: bán chính hãng tại cả CellphoneS lẫn META.vn, độ bền dài và giữ đúng hiệu quả khử mùi của máy Elite. Điểm cần cân nhắc: chi phí cao nhất trong các lõi Xiaomi gia đình; không được giặt nước. So sánh nhanh: kích thước lớn hơn hẳn lõi 4 Pro và Pro H, luôn kiểm tra đúng model Elite trước khi mua.',
            1490000,
            'Màng lọc không khí',
            3,
            'products/curated/flt-xia-elite.jpg'
        ),
        (
            'Lõi lọc không khí chính hãng Levoit Core 200S-P-RF',
            'Thông số: Mã Core 200S-P-RF; lõi trụ tròn 3 lớp chính hãng Levoit; chu kỳ thay khuyến nghị 6–8 tháng. Cấu tạo 3 lớp: màng thô, True HEPA H13 (99.97% bụi 0.3 µm) và than hoạt tính khử mùi. Tương thích chính xác: chỉ dùng cho Levoit Core 200S (không lắp vừa Core Mini hay Core 300/300S). Lý do nên mua: đúng chuẩn kích thước và độ kín khít của hãng Levoit, bảo toàn hiệu quả lọc bụi mịn. Điểm cần cân nhắc: không rửa nước được, cần thay cả khối khi đến hạn. So sánh nhanh: đối chiếu đúng tem Core 200S trên đáy máy để tránh nhầm sang Core 300-RF.',
            650000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-lev-c200s.jpg'
        ),
        (
            'Lõi lọc chính hãng Levoit Core 300/300S (300-P-RF)',
            'Thông số: Mã 300-P-RF (bản tiêu chuẩn); lõi trụ tròn 3 lớp chính hãng Levoit; chu kỳ thay khuyến nghị 6–8 tháng. Cấu tạo 3 lớp: màng thô, True HEPA H13 (99.97% bụi 0.3 µm) và than hoạt tính. Tương thích chính xác: dùng chung cho Levoit Core 300 và Core 300S (không lắp vừa Core 200S hay Core 400S). Lý do nên mua: hàng chính hãng sẵn có trên META.vn và Levoit VN, tối ưu lưu lượng gió và độ êm QuietKEAP. Điểm cần cân nhắc: không rửa nước, chi phí cao hơn bản cũ không chính hãng. So sánh nhanh: lựa chọn cân bằng cho gia đình thông thường; nhà nuôi thú cưng hãy xem bản Pet Allergy (RF-PA).',
            900000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-lev-c300prf.jpg'
        ),
        (
            'Lõi lọc chính hãng Levoit Core 300/300S Pet Allergy (RF-PA)',
            'Thông số: Mã Core 300-RF-PA (bản chuyên thú cưng); lõi trụ tròn 3 lớp chính hãng Levoit; chu kỳ thay khuyến nghị 6–8 tháng. Cấu tạo: màng thô mịn chặn lông thú, True HEPA H13 và than hoạt tính tăng cường khử mùi khay cát và vật nuôi. Tương thích chính xác: dùng chung cho Levoit Core 300 và Core 300S. Lý do nên mua: chuyên biệt hơn bản tiêu chuẩn trắng khi nhà nuôi chó mèo cần giảm mùi và lông tơ. Điểm cần cân nhắc: cần hút bụi mặt ngoài hàng tuần nếu nhà nuôi nhiều thú cưng; không rửa bằng nước. So sánh nhanh: cùng khung với 300-P-RF và bản Toxin Absorber (RF-TX); chọn PA cho mùi thú cưng.',
            990000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-lev-c300pa.jpg'
        ),
        (
            'Lõi lọc chính hãng Levoit Core 300/300S Toxin Absorber (RF-TX)',
            'Thông số: Mã Core 300-RF-TX (bản hấp thụ độc tố và khói); lõi trụ tròn 3 lớp chính hãng Levoit; chu kỳ thay khuyến nghị 6–8 tháng. Cấu tạo: màng thô, True HEPA H13 và lớp than hoạt tính dày tăng cường hấp thụ khói thuốc, khói bếp và VOC. Tương thích chính xác: dùng chung cho Levoit Core 300 và Core 300S. Lý do nên mua: khử mùi hóa chất, sơn mới và khói thuốc vượt trội bản tiêu chuẩn trắng. Điểm cần cân nhắc: không rửa nước được, chi phí cao hơn bản thường. So sánh nhanh: chọn bản TX cho khói/sơn mới, chọn bản PA cho mùi thú cưng.',
            990000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-lev-c300tx.jpg'
        ),
        (
            'Lõi lọc chính hãng Levoit Vital 100S-RF',
            'Thông số: lõi lọc phẳng hình chữ nhật chính hãng Levoit; chu kỳ thay khuyến nghị 6–12 tháng. Cấu tạo: True HEPA H13 (99.97% bụi 0.3 µm) và than hoạt tính khử mùi (lắp sau màng thô giặt được của máy). Tương thích chính xác: chỉ dùng cho Levoit Vital 100S (không lắp vừa Vital 200S hay dòng Core). Lý do nên mua: giữ nguyên hiệu suất Pet Mode và độ êm 23 dB của máy Vital 100S. Điểm cần cân nhắc: tuyệt đối không giặt lõi HEPA/than hoạt tính này bằng nước. So sánh nhanh: nhỏ hơn Vital 200S-RF, cần xem đúng model trên tem máy trước khi đặt.',
            1090000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-lev-v100s.jpg'
        ),
        (
            'Lõi lọc chính hãng Levoit Vital 200S-RF (LRF-V201-WASR)',
            'Thông số: Mã LRF-V201-WASR; lõi lọc chữ nhật cỡ lớn chính hãng Levoit; chu kỳ thay khuyến nghị 6–12 tháng. Cấu tạo: True HEPA H13 (99.97% bụi 0.3 µm) và than hoạt tính dạng hạt ARC Formula mật độ cao chuyên mùi thú cưng và mùi nấu ăn (dùng sau màng thô giặt được của máy). Tương thích chính xác: chỉ dùng cho Levoit Vital 200S (không lắp vừa Vital 100S). Lý do nên mua: bán chính hãng tại CellphoneS và META.vn, dung lượng than lớn khử mùi bền bỉ. Điểm cần cân nhắc: không giặt nước, cần kiểm tra đúng mã Vital 200S. So sánh nhanh: lớn và dày hơn hẳn Vital 100S-RF, đáp ứng lưu lượng 416 m³/h của Vital 200S.',
            1350000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-lev-v200s.jpg'
        ),
        (
            'Lõi lọc chính hãng Levoit Core 600S-RF',
            'Thông số: lõi lọc trụ tròn cỡ lớn chính hãng Levoit; chu kỳ thay khuyến nghị 6–12 tháng. Cấu tạo 3 lớp: màng thô, True HEPA H13 và than hoạt tính dạng hạt ARC Formula khử mùi phòng khách lớn. Tương thích chính xác: chỉ dùng cho Levoit Core 600S (không lắp vừa Core 400S hay EverestAir). Lý do nên mua: đúng lưu lượng lớn 697 m³/h, giảm tụt áp và tránh ồn quạt ở mức cao. Điểm cần cân nhắc: chi phí cao và kích thước lớn. So sánh nhanh: lớn hơn Core 400S-RF cả đường kính lẫn chiều cao.',
            1390000,
            'Màng lọc không khí',
            3,
            'products/curated/flt-lev-c600s.jpg'
        ),
        (
            'Bộ lọc chính hãng Levoit EverestAir (LRF-E551-WEUR)',
            'Thông số: Mã LRF-E551-WEUR; bộ lọc phẳng cao cấp chính hãng Levoit; chu kỳ thay khuyến nghị khoảng 12 tháng. Cấu tạo: True HEPA H13 lọc bụi siêu mịn kết hợp than hoạt tính khử mùi và VOC công suất lớn. Tương thích chính xác: chỉ dùng cho Levoit EverestAir (không lắp vừa Core 600S hay Vital 200S). Lý do nên mua: niêm yết chính hãng trên META.vn, bảo đảm đúng lưu lượng gió 605 m³/h của EverestAir. Điểm cần cân nhắc: chi phí cao nhất trong các bộ lọc Levoit tại shop, không rửa nước được. So sánh nhanh: chỉ dành riêng cho thiết kế mỏng cao cấp EverestAir.',
            1450000,
            'Màng lọc không khí',
            3,
            'products/curated/flt-lev-everest.jpg'
        ),
        (
            'Màng lọc HEPA chính hãng Sharp FZ-F50HFE',
            'Thông số: Mã FZ-F50HFE; màng lọc bụi mịn HEPA chính hãng Sharp Việt Nam; tuổi thọ hãng công bố tới 2 năm. Tương thích chính xác: theo bảng phụ kiện chính hãng Sharp VN dành cho máy lọc không khí Sharp FP-J40E-W (không nhầm với FZ-F30HFE của FP-J30E hay FZ-J80HFE của FP-J60E/J80EV). Lý do nên mua: chuẩn kích thước và độ kín khung Sharp Việt Nam giúp máy giữ độ ồn ngủ 15 dB và hiệu suất lọc chuẩn. Điểm cần cân nhắc: chỉ gồm màng bụi HEPA (chưa gồm màng khử mùi FZ-F50DFE); không giặt nước. So sánh nhanh: ghép cặp cùng FZ-F50DFE khi bảo dưỡng toàn diện Sharp FP-J40E-W.',
            740000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sha-f50hfe.jpg'
        ),
        (
            'Màng lọc khử mùi chính hãng Sharp FZ-F50DFE',
            'Thông số: Mã FZ-F50DFE; màng than hoạt tính khử mùi chính hãng Sharp Việt Nam; tuổi thọ hãng công bố tới 2 năm. Tương thích chính xác: theo bảng phụ kiện chính hãng Sharp VN dành cho Sharp FP-J40E-W (lắp kèm màng HEPA FZ-F50HFE). Lý do nên mua: giảm rõ mùi nấu ăn, khói thuốc và mùi ẩm phòng kín, đúng chuẩn khay Sharp VN. Điểm cần cân nhắc: chỉ khử mùi chứ không lọc bụi mịn PM2.5, không rửa nước. So sánh nhanh: giá niêm yết chính hãng tương đương FZ-F50HFE; kiểm tra đồng thời cả hai màng khi thấy máy báo thay.',
            790000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sha-f50dfe.jpg'
        ),
        (
            'Màng lọc 2 trong 1 chính hãng Sharp FZ-S40S2E',
            'Thông số: Mã FZ-S40S2E; màng lọc tích hợp 2 trong 1 (HEPA và khử mùi) chính hãng Sharp Việt Nam; tuổi thọ hãng công bố tới 2 năm. Tương thích chính xác: theo bảng phụ kiện Sharp VN dành cho Sharp Purefit Mini FP-S40V-W, FP-S40V-T và FP-S42V-L. Lý do nên mua: tích hợp sẵn cả 2 chức năng lọc bụi mịn lẫn khử mùi trong một khung gọn, dễ thay thế một lần. Điểm cần cân nhắc: không lắp vừa các dòng FP-J cũ; không rửa bằng nước. So sánh nhanh: gọn hơn việc mua rời 2 tấm FZ-F50HFE + FZ-F50DFE của FP-J40E-W nhưng dùng riêng cho dòng Purefit FP-S.',
            1200000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sha-s40s2e.jpg'
        ),
        (
            'Màng lọc HEPA chính hãng Sharp FZ-J80HFE',
            'Thông số: Mã FZ-J80HFE; màng lọc bụi mịn HEPA cỡ lớn chính hãng Sharp Việt Nam; tuổi thọ hãng công bố tới 2 năm. Tương thích chính xác: dùng chung cho Sharp FP-J60E-W và FP-J80EV-H (KHÔNG lắp vừa FP-J30E hay FP-J40E). Lý do nên mua: đúng chuẩn lưu lượng lớn 396–480 m³/h, giữ máy chạy êm chỉ 43–47 dB ở mức cao nhất. Điểm cần cân nhắc: chỉ gồm màng bụi HEPA (chưa gồm màng khử mùi FZ-J80DFE); không giặt nước. So sánh nhanh: màng bụi HEPA lớn nhất dòng Sharp FP-J tại shop.',
            980000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sha-j80hfe.jpg'
        ),
        (
            'Màng lọc khử mùi chính hãng Sharp FZ-J80DFE',
            'Thông số: Mã FZ-J80DFE; màng than hoạt tính khử mùi cỡ lớn chính hãng Sharp Việt Nam; tuổi thọ hãng công bố tới 2 năm. Tương thích chính xác: dùng chung cho Sharp FP-J60E-W và FP-J80EV-H (lắp kèm màng HEPA FZ-J80HFE). Lý do nên mua: xử lý mùi phòng khách rộng hiệu quả, đúng kích thước khay chính hãng Sharp VN. Điểm cần cân nhắc: không thay thế được màng bụi HEPA FZ-J80HFE, không rửa bằng nước. So sánh nhanh: ghép bộ với FZ-J80HFE cho cả FP-J60E-W và FP-J80EV-H.',
            930000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sha-j80dfe.jpg'
        ),
        (
            'Màng lọc khử mùi chính hãng Sharp FZ-F30DFE',
            'Thông số: Mã FZ-F30DFE; màng than hoạt tính khử mùi chính hãng Sharp Việt Nam; tuổi thọ hãng công bố tới 2 năm. Tương thích chính xác: dùng cho Sharp KC-F30EV-W (lắp kèm màng HEPA FZ-F30HFE; không lắp cho máy FP-J30E vốn không có khay khử mùi riêng). Lý do nên mua: giảm mùi ẩm mốc, khói thuốc và mùi phòng kín cho dòng KC-F30. Điểm cần cân nhắc: không lọc bụi mịn PM2.5, không rửa nước. So sánh nhanh: kiểm tra kỹ tem máy là KC-F30EV-W trước khi đặt.',
            550000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sha-f30dfe.jpg'
        ),
        (
            'Màng lọc khử mùi chính hãng Sharp FZ-D40DFE',
            'Thông số: Mã FZ-D40DFE; màng than hoạt tính khử mùi chính hãng Sharp; tuổi thọ hãng công bố tới 2 năm. Tương thích chính xác: dùng cho Sharp KC-G40E-W/H và KC-G50EV-W (lắp cùng màng HEPA FZ-D40HFE). Lý do nên mua: đúng chuẩn khay dòng KC-G, giảm mùi thú cưng, khói và mùi ẩm rõ rệt. Điểm cần cân nhắc: không lọc bụi mịn và không rửa nước được. So sánh nhanh: ghép bộ với FZ-D40HFE và màng tạo ẩm FZ-D40MFE khi bảo dưỡng KC-G50EV-W.',
            950000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sha-d40dfe.jpg'
        ),
        (
            'Màng lọc tạo ẩm chính hãng Sharp FZ-D40MFE',
            'Thông số: Mã FZ-D40MFE; màng tạo ẩm bay hơi chính hãng Sharp kháng khuẩn hạn chế nấm mốc; chu kỳ thay khuyến nghị 1–2 năm tùy độ cứng nước. Tương thích chính xác: dùng cho máy lọc khí tạo ẩm Sharp KC-G40E và KC-G50EV-W. Lý do nên mua: phục hồi tốc độ bù ẩm sạch và hạn chế mùi hôi nước cũ khi bật tạo ẩm mùa hanh khô. Điểm cần cân nhắc: không phải màng lọc bụi HEPA, nên dùng nước sạch/RO để giảm cặn khoáng đóng cứng. So sánh nhanh: chỉ dành riêng cho tính năng bù ẩm của dòng KC-G40/KC-G50.',
            490000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sha-d40mfe.jpg'
        ),
        (
            'Màng lọc không khí chính hãng LG (PFSDNC01.ATT)',
            'Thông số: Mã PFSDNC01.ATT; bộ lọc chính hãng LG cấu tạo gồm màng thô, HEPA H13 và lớp khử mùi; chu kỳ thay khuyến nghị khoảng 12 tháng. Tương thích chính xác: đối chiếu chính xác mã linh kiện trên lõi cũ trong máy lọc không khí LG PuriCare trước khi đặt. Lý do nên mua: niêm yết chính hãng trên META.vn, giữ đúng chuẩn kín khít và lưu lượng gió hãng LG. Điểm cần cân nhắc: chi phí đầu tư cao hơn lõi phổ thông, không giặt rửa được bằng nước. So sánh nhanh: luôn kiểm tra đúng mã phụ tùng in trên khung lõi LG cũ (khác với PFSAZC01.ASTD của Aero Hit hay ADQ75153455 của 360 Hit).',
            1500000,
            'Màng lọc không khí',
            3,
            'products/curated/flt-lg-pfsdnc01.jpg'
        ),
        (
            'Bộ lọc thay thế chính hãng LG PuriCare Aero Hit (PFSAZC01.ASTD)',
            'Thông số: Mã PFSAZC01.ASTD; lõi lọc trụ tròn 360 Safe Plus chính hãng LG gồm màng thô, HEPA H13 và than hoạt tính khử mùi; chu kỳ thay khuyến nghị khoảng 12 tháng. Tương thích chính xác: thiết kế riêng cho LG PuriCare Aero Hit (AS35GGW10). Lý do nên mua: bán chính hãng tại META.vn, giữ đúng khả năng lọc bụi siêu mịn PM1.0/PM0.01 và độ êm nguyên bản. Điểm cần cân nhắc: không lắp lẫn sang PuriCare 360 Hit hay Aero Booster; không rửa bằng nước. So sánh nhanh: chỉ dùng riêng cho dòng Aero Hit nhỏ gọn AS35GGW10.',
            1650000,
            'Màng lọc không khí',
            3,
            'products/curated/flt-lg-aerohit.jpg'
        ),
        (
            'Bộ lọc thay thế chính hãng LG PuriCare Aero Booster Pet (PFSCQC01.AJP)',
            'Thông số: Mã PFSCQC01.AJP; bộ lọc thay thế chính hãng LG tối ưu lọc bụi siêu mịn và mùi thú cưng; chu kỳ thay khuyến nghị khoảng 12 tháng. Tương thích chính xác: dùng riêng cho dòng LG PuriCare Aero Booster / Pet tương thích mã PFSCQC01. Lý do nên mua: có mặt chính hãng tại CellphoneS và META.vn, giữ trọn hiệu suất khử mùi và lọc lông vật nuôi của LG. Điểm cần cân nhắc: giá thành cao hơn nhóm phổ thông, cần kiểm tra đúng model trên tem máy trước khi đặt. So sánh nhanh: khác khung với lõi Aero Hit (PFSAZC01.ASTD) và 360 Hit (ADQ75153455).',
            1590000,
            'Màng lọc không khí',
            3,
            'products/curated/flt-lg-aeroboost.jpg'
        ),
        (
            'Màng lọc HEPA chính hãng Philips FY0611/30 (Series 600)',
            'Thông số: Mã FY0611/30; lõi lọc trụ tròn NanoProtect HEPA 2 trong 1 chính hãng Philips; chu kỳ thay khuyến nghị khoảng 12 tháng. Tương thích chính xác: dùng riêng cho máy lọc không khí Philips Series 600 (AC0650/10). Lý do nên mua: khớp chuẩn gọn nhẹ của AC0650/10, duy trì hiệu suất lọc 99.99% hạt siêu nhỏ và mức ngủ êm 19 dB. Điểm cần cân nhắc: không có lớp than hoạt tính hạt dày chuyên khử mùi nấu ăn nặng; không rửa nước. So sánh nhanh: chỉ dùng cho Series 600, khác mã với FY0194/30 (Series 800) và FY1700/30 (Series 1000i).',
            490000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-phi-fy0611.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Philips FY0194/30 (Series 800)',
            'Thông số: Mã FY0194/30; lõi lọc NanoProtect HEPA chính hãng Philips; chu kỳ thay khuyến nghị khoảng 12 tháng. Tương thích chính xác: dùng cho Philips AC0819 và AC0820 (Series 800). Lý do nên mua: lắp khít chuẩn hãng, đảm bảo hiệu quả lọc hạt siêu mịn và lưu lượng gió ổn định. Điểm cần cân nhắc: không có than hạt dày khử mùi nặng; không giặt rửa nước. So sánh nhanh: dùng riêng cho Series 800, khác kích thước FY0611/30 (Series 600).',
            590000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-phi-fy0194.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Philips FY1700/30 (Series 1000i)',
            'Thông số: Mã FY1700/30; lõi lọc 3 lớp NanoProtect HEPA kết hợp than hoạt tính chính hãng Philips; chu kỳ thay khuyến nghị khoảng 12 tháng. Tương thích chính xác: dùng cho dòng Philips Series 1000i (như AC1715/20). Lý do nên mua: lọc cả bụi siêu mịn 0.003 µm lẫn mùi sinh hoạt, giữ nguyên độ ồn ngủ thấp của máy. Điểm cần cân nhắc: chi phí cao hơn lõi FY0611/30 của Series 600; không rửa bằng nước. So sánh nhanh: kiểm tra đúng tem máy Series 1000i trước khi đặt mua.',
            950000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-phi-fy1700.jpg'
        ),
        (
            'Bộ màng lọc chính hãng Samsung CFX-G100/GB',
            'Thông số: Mã CFX-G100/GB; bộ lọc thay thế chính hãng Samsung gồm màng lọc HEPA và lớp khử mùi than hoạt tính; chu kỳ thay khuyến nghị khoảng 12 tháng. Tương thích chính xác: dùng cho Samsung AX34R3020WW và AX40R3030WM/SV (đối chiếu đúng tem máy trước khi đặt). Lý do nên mua: giữ nguyên hiệu suất lọc bụi mịn PM0.3 và độ ồn tối đa 48 dB của dòng AX40. Điểm cần cân nhắc: không lắp vừa các dòng khác như AX60; không giặt nước. So sánh nhanh: bộ màng chuẩn của Samsung AX40R3030WM/SV tại Việt Nam.',
            750000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-sam-cfxg100.jpg'
        ),
        (
            'Màng lọc thay thế chính hãng Electrolux EFFCLN2 (Flow A3)',
            'Thông số: Mã EFFCLN2; lõi lọc trụ tròn 360 độ 3 lớp chính hãng Electrolux gồm màng thô, màng HEPA và than hoạt tính; chu kỳ thay khuyến nghị khoảng 12 tháng. Tương thích chính xác: dùng cho dòng Electrolux Flow A3 / UltimateHome 300 (FA31-202GY, FA31-200WT). Lý do nên mua: đúng chuẩn thiết kế Bắc Âu giúp máy duy trì độ ồn thấp và lưu lượng gió ổn định. Điểm cần cân nhắc: chi phí cao hơn dòng phổ thông, không giặt rửa bằng nước. So sánh nhanh: kiểm tra đúng model trên đáy máy Flow A3 trước khi đặt.',
            990000,
            'Màng lọc không khí',
            4,
            'products/curated/flt-ele-effcln2.jpg'
        ),
        -- ==================== +9 CẢM BIẾN KHÔNG KHÍ & ĐỘ ẨM (tổng 12) ====================
        (
            'Đồng hồ nhiệt độ và độ ẩm YouPin Duka Atuman TH1',
            'Thông số: Màn hình LCD lớn 2.8 inch hiển thị nhiệt độ (-9.9 đến 60°C), độ ẩm (10–99% RH) và biểu tượng mức thoải mái; dùng pin CR2032; hỗ trợ chân đế để bàn hoặc treo/dán tường; hoạt động độc lập (không có Wi-Fi/App). Phù hợp nhất: bàn học, phòng ngủ hoặc góc làm việc cần màn hình số to dễ đọc ở mức tiết kiệm nhất. Lý do nên mua: bán chính hãng tại hệ thống Mi Việt Nam, màn 2.8 inch rõ nét, lắp đặt linh hoạt. Điểm cần cân nhắc: không lưu lịch sử biểu đồ qua App, không đo bụi mịn PM2.5 hay khí CO2. So sánh nhanh: rẻ hơn Xiaomi Monitor 2/3 nhưng không có Bluetooth kết nối điện thoại.',
            220000,
            'Cảm biến không khí và độ ẩm',
            8,
            'products/curated/sns-duka-th1.jpg'
        ),
        (
            'Đồng hồ cảm biến nhiệt độ và độ ẩm Bluetooth Xiaomi (01ZM)',
            'Thông số: Mã 01ZM; đo nhiệt độ và độ ẩm phòng chính xác, hiển thị rõ trên màn hình LCD tròn nhỏ gọn; kết nối Bluetooth qua App Mi Home để theo dõi lịch sử; dùng pin rời tiết kiệm điện; bảo hành 12 tháng. Phù hợp nhất: phòng ngủ, phòng trẻ em đã dùng hệ sinh thái Mi Home muốn đồng bộ nhiệt ẩm kế đơn giản qua Bluetooth. Lý do nên mua: sản phẩm hệ sinh thái Xiaomi chính hãng tại Mi Việt Nam, thiết kế tối giản sang gọn, kết nối App tiện lợi. Điểm cần cân nhắc: xem từ xa ngoài tầm Bluetooth cần Gateway, không đo PM2.5 hay CO2. So sánh nhanh: tương tự Monitor 2 về tính năng Bluetooth cơ bản, nhưng kiểm tra tình trạng sẵn hàng vì hay hết theo đợt.',
            280000,
            'Cảm biến không khí và độ ẩm',
            6,
            'products/curated/sns-xia-01zm.jpg'
        ),
        (
            'Cảm biến nhiệt độ và độ ẩm thông minh TP-Link Tapo T310',
            'Thông số: Đo nhiệt độ (sai số ±0.3°C) và độ ẩm (±3% RH); thiết kế siêu nhỏ gọn không màn hình; lưu trữ và xuất dữ liệu đám mây miễn phí 2 năm; gửi cảnh báo tức thì qua App Tapo; tự động hóa bật/tắt ổ cắm/máy tạo ẩm Tapo (cần Tapo Hub); dùng pin lâu dài. Phù hợp nhất: giấu gọn trong tủ sách, phòng trẻ nhỏ, phòng chứa đồ hoặc nhà thông minh hệ TP-Link Tapo muốn theo dõi ngầm qua điện thoại. Lý do nên mua: bán chính hãng tại Điện máy XANH, độ chính xác tốt và xuất lịch sử 2 năm miễn phí. Điểm cần cân nhắc: không có màn hình xem trực tiếp, bắt buộc có Tapo Hub để kết nối App. So sánh nhanh: tiết kiệm hơn Tapo T315 nhờ bỏ màn hình E-Ink; nếu muốn nhìn số ngay trên bàn nên chọn Tapo T315.',
            290000,
            'Cảm biến không khí và độ ẩm',
            6,
            'products/curated/sns-tapo-t310.jpg'
        ),
        (
            'Nhiệt ẩm kế điện tử cơ bản Beurer HM16 (Đức)',
            'Thông số: Thương hiệu Beurer (Đức); dải đo nhiệt độ 0 đến 50°C (độ chia 0.1°C), độ ẩm 20–95% RH; lưu giá trị Max/Min; biểu tượng mặt cười/mếu đánh giá mức dễ chịu; kích thước 99 x 81 x 11 mm; chân đế để bàn và móc treo tường; hoạt động độc lập không cần App. Phù hợp nhất: gia đình, phòng em bé hoặc người lớn tuổi cần thiết bị đo của Đức siêu bền, nhìn phát hiểu ngay. Lý do nên mua: phân phối chính hãng rộng tại META.vn và hệ thống thiết bị y tế, có bộ nhớ Max/Min hữu ích, cực dễ dùng. Điểm cần cân nhắc: không có Bluetooth/Wi-Fi, không có đèn nền và không đo PM2.5 hay CO2. So sánh nhanh: uy tín thương hiệu y tế Đức hơn nhóm giá rẻ không tên tuổi; chọn Xiaomi Monitor 3 nếu cần đồng bộ App.',
            380000,
            'Cảm biến không khí và độ ẩm',
            6,
            'products/curated/sns-beu-hm16.jpg'
        ),
        (
            'Cảm biến nhiệt độ và độ ẩm Aqara (WSDCGQ11LM)',
            'Thông số: Mã WSDCGQ11LM; đo nhiệt độ, độ ẩm và áp suất khí quyển theo thời gian thực; kết nối Zigbee (cần Aqara Hub); dùng 1 pin CR2032 bền khoảng 2 năm; tương thích Apple HomeKit, Aqara Home và trợ lý ảo. Phù hợp nhất: nhà thông minh Apple HomeKit/Aqara muốn tự động bật máy lọc khí, điều hòa hoặc máy tạo ẩm theo ngưỡng nhiệt ẩm. Lý do nên mua: bán chính hãng tại CellphoneS, cảm biến nhỏ gọn dễ dán mọi nơi, tích hợp mượt HomeKit. Điểm cần cân nhắc: không có màn hình xem trực tiếp, bắt buộc phải có Aqara Hub trung tâm. So sánh nhanh: rẻ hơn Aqara W100 nhưng không có màn hình; cạnh tranh trực tiếp TP-Link Tapo T310 ở phân khúc khác hệ sinh thái.',
            390000,
            'Cảm biến không khí và độ ẩm',
            6,
            'products/curated/sns-aqa-wsdc.jpg'
        ),
        (
            'Cảm biến nhiệt độ và độ ẩm Aqara T1 (TH-S02D)',
            'Thông số: Mã TH-S02D; đo nhiệt độ (±0.3°C), độ ẩm (±3% RH) và áp suất khí quyển; kết nối Zigbee 3.0 ổn định hơn đời cũ (cần Aqara Hub); kích thước siêu gọn 36 x 36 x 9 mm; dùng 1 pin CR2032 thời lượng 1–2 năm; hỗ trợ Apple HomeKit, Google Assistant, Alexa và Matter (qua Hub tương thích). Phù hợp nhất: hệ thống smart home đời mới muốn chuẩn Zigbee 3.0 và Matter ổn định lâu dài. Lý do nên mua: nâng cấp kết nối Zigbee 3.0 và hỗ trợ Matter so với WSDCGQ11LM, dễ thiết lập tự động hóa. Điểm cần cân nhắc: không có màn hình hiển thị số trực tiếp, cần Aqara Hub trung tâm. So sánh nhanh: bản nâng cấp nhẹ của WSDCGQ11LM; nếu cần màn hình số gắn tường nên lên Aqara W100.',
            420000,
            'Cảm biến không khí và độ ẩm',
            6,
            'products/curated/sns-aqa-t1.jpg'
        ),
        (
            'Cảm biến nhiệt độ và độ ẩm màn hình E-Ink TP-Link Tapo T315',
            'Thông số: Màn hình E-Ink 2.7 inch sắc nét không chói; đo nhiệt độ (±0.3°C) và độ ẩm (±3% RH); lưu trữ và xuất dữ liệu đám mây miễn phí 2 năm; cảnh báo tức thì qua App Tapo; tự động hóa cùng hệ sinh thái Tapo (cần Tapo Hub); dùng 2 pin AAA bền khoảng 2 năm. Phù hợp nhất: phòng ngủ, phòng làm việc hoặc phòng em bé muốn màn hình mực điện tử dịu mắt nhìn đẹp cả ngày lẫn đêm kèm lịch sử 2 năm. Lý do nên mua: bán chính hãng tại Điện máy XANH, màn E-Ink cực dễ nhìn và tiết kiệm pin AAA 2 năm, xuất dữ liệu dài hạn miễn phí. Điểm cần cân nhắc: để xem từ xa qua internet và tự động hóa cần mua thêm Tapo Hub; không đo PM2.5 hay CO2. So sánh nhanh: hơn hẳn Tapo T310 nhờ màn E-Ink 2.7 inch; cùng tầm màn hình lớn cạnh tranh Xiaomi Monitor 3.',
            565000,
            'Cảm biến không khí và độ ẩm',
            5,
            'products/curated/sns-tapo-t315.jpg'
        ),
        (
            'Cảm biến nhiệt độ và độ ẩm có màn hình Aqara W100',
            'Thông số: Cảm biến nhiệt ẩm kèm màn hình LCD trực quan và nút bấm ngữ cảnh thông minh; hỗ trợ Thread/Zigbee và chuẩn nhà thông minh toàn cầu Matter (qua Hub tương thích); đồng bộ Apple HomeKit, Google Home, Alexa và Aqara Home. Phù hợp nhất: gia đình chơi hệ Apple HomeKit/Matter muốn một thiết bị gắn bàn vừa xem số trực tiếp đẹp mắt vừa bấm kịch bản điều hòa/máy lọc. Lý do nên mua: bán chính hãng tại hệ thống Aqara VN và CellphoneS, hỗ trợ chuẩn Matter tương lai, tích hợp nút bấm điều khiển nhanh. Điểm cần cân nhắc: chi phí cao hơn nhiều cảm biến không màn hình như WSDCGQ11LM hay Tapo T310, không đo PM2.5 hay CO2. So sánh nhanh: cao cấp nhất trong nhóm nhiệt ẩm kế của shop nhờ màn hình đẹp và chuẩn Matter.',
            890000,
            'Cảm biến không khí và độ ẩm',
            4,
            'products/curated/sns-aqa-w100.jpg'
        ),
        (
            'Máy quan trắc chất lượng không khí Xiaomi Mijia (KQJCY02QP)',
            'Thông số: Mã KQJCY02QP; thiết bị đo đa chỉ số chất lượng không khí trong nhà gồm bụi mịn PM2.5, nhiệt độ, độ ẩm và cảnh báo môi trường phòng; màn hình trực quan dễ đọc; kết nối thông minh qua App điện thoại để theo dõi và kích hoạt tự động hóa máy lọc không khí Xiaomi. Phù hợp nhất: người đang dùng máy lọc Xiaomi (như 4 Compact, 4 Lite hoặc 4) muốn một đồng hồ quan trắc đặt xa máy ở đầu giường để kiểm chứng độ sạch không khí thực tế. Lý do nên mua: phân phối chính hãng tại Mi Việt Nam, đồng bộ tốt với hệ sinh thái Xiaomi Home. Điểm cần cân nhắc: mức đầu tư cao hơn nhiệt ẩm kế thông thường, cần kiểm tra khả năng kết nối vùng server App khi ghép nối. So sánh nhanh: đo được bụi mịn PM2.5 trực tiếp thay vì chỉ nhiệt độ/độ ẩm như Monitor 2/3 hay Tapo T315; ngang tầm nhóm máy đo đặt bàn với Qingping Air Monitor Lite.',
            1690000,
            'Cảm biến không khí và độ ẩm',
            3,
            'products/curated/sns-xia-kqjcy.jpg'
        )
) AS extra(name, description, price, category, low_stock_threshold, image_key)
WHERE NOT EXISTS (
    SELECT 1 FROM shopflow.products existing WHERE existing.name = extra.name AND existing.active = TRUE
);

INSERT INTO shopflow.inventory_items (product_id, on_hand_stock, reserved_stock)
SELECT p.id, stock.on_hand_stock, 0
FROM shopflow.products p
JOIN (
    VALUES
        ('Máy lọc không khí Philips AC0650/10', 18),
        ('Máy lọc không khí Sharp FP-J30E-B', 16),
        ('Máy lọc không khí Philips AC0950/10', 14),
        ('Máy lọc không khí Levoit Vital 100S', 15),
        ('Máy lọc không khí Daikin MC30YVM7', 14),
        ('Máy lọc không khí Sharp FP-J40E-W', 14),
        ('Máy lọc không khí Electrolux EP32-25UGA', 14),
        ('Máy lọc không khí Levoit Core 300S', 16),
        ('Máy lọc không khí LG PuriCare Aero Hit AS35GGW10', 14),
        ('Máy lọc không khí Hafele CF-8116 (537.82.710)', 12),
        ('Máy lọc không khí Samsung AX32BG3100GBSV', 14),
        ('Máy lọc không khí Hafele CF-8126s (537.82.720)', 10),
        ('Máy lọc không khí Sharp FP-J50V-H', 12),
        ('Máy lọc không khí Sharp Purefit Mini FP-S40V-W', 12),
        ('Máy lọc không khí Levoit Vital 200S', 14),
        ('Máy lọc không khí Samsung AX40R3030WM/SV', 10),
        ('Máy lọc không khí Sharp FP-J60E-W', 10),
        ('Máy lọc không khí Electrolux EP53-46UGA', 10),
        ('Máy lọc không khí Daikin MC40UVM6-7', 12),
        ('Máy lọc không khí Sharp FP-J80EV-H', 10),
        ('Máy lọc không khí Samsung AX60R5080WD/SV', 10),
        ('Máy lọc không khí Levoit Core 600S', 10),
        ('Máy lọc không khí Xiaomi Smart Air Purifier Max', 8),
        ('Máy lọc không khí Levoit EverestAir', 6),
        ('Máy lọc không khí và tạo ẩm Daikin MCK70ZVM7', 8),
        ('Máy lọc không khí LG PuriCare 360 Alpha Double AS10GDBY0', 4),
        ('Lõi lọc không khí chính hãng Xiaomi Mi HEPA (SCG4021GL)', 24),
        ('Lõi lọc không khí chính hãng Xiaomi Formaldehyde S1 (SCG4026GL)', 18),
        ('Lõi lọc không khí chính hãng Xiaomi 4 Pro (BHR5062GL)', 20),
        ('Lõi lọc không khí chính hãng Xiaomi Pro H (BHR4282GL)', 14),
        ('Lõi lọc không khí chính hãng Xiaomi Elite (BHR6358GL)', 14),
        ('Lõi lọc không khí chính hãng Levoit Core 200S-P-RF', 20),
        ('Lõi lọc chính hãng Levoit Core 300/300S (300-P-RF)', 22),
        ('Lõi lọc chính hãng Levoit Core 300/300S Pet Allergy (RF-PA)', 18),
        ('Lõi lọc chính hãng Levoit Core 300/300S Toxin Absorber (RF-TX)', 16),
        ('Lõi lọc chính hãng Levoit Vital 100S-RF', 16),
        ('Lõi lọc chính hãng Levoit Vital 200S-RF (LRF-V201-WASR)', 16),
        ('Lõi lọc chính hãng Levoit Core 600S-RF', 12),
        ('Bộ lọc chính hãng Levoit EverestAir (LRF-E551-WEUR)', 10),
        ('Màng lọc HEPA chính hãng Sharp FZ-F50HFE', 20),
        ('Màng lọc khử mùi chính hãng Sharp FZ-F50DFE', 18),
        ('Màng lọc 2 trong 1 chính hãng Sharp FZ-S40S2E', 14),
        ('Màng lọc HEPA chính hãng Sharp FZ-J80HFE', 16),
        ('Màng lọc khử mùi chính hãng Sharp FZ-J80DFE', 16),
        ('Màng lọc khử mùi chính hãng Sharp FZ-F30DFE', 16),
        ('Màng lọc khử mùi chính hãng Sharp FZ-D40DFE', 12),
        ('Màng lọc tạo ẩm chính hãng Sharp FZ-D40MFE', 16),
        ('Màng lọc không khí chính hãng LG (PFSDNC01.ATT)', 10),
        ('Bộ lọc thay thế chính hãng LG PuriCare Aero Hit (PFSAZC01.ASTD)', 12),
        ('Bộ lọc thay thế chính hãng LG PuriCare Aero Booster Pet (PFSCQC01.AJP)', 10),
        ('Màng lọc HEPA chính hãng Philips FY0611/30 (Series 600)', 18),
        ('Màng lọc thay thế chính hãng Philips FY0194/30 (Series 800)', 16),
        ('Màng lọc thay thế chính hãng Philips FY1700/30 (Series 1000i)', 14),
        ('Bộ màng lọc chính hãng Samsung CFX-G100/GB', 16),
        ('Màng lọc thay thế chính hãng Electrolux EFFCLN2 (Flow A3)', 14),
        ('Đồng hồ nhiệt độ và độ ẩm YouPin Duka Atuman TH1', 30),
        ('Đồng hồ cảm biến nhiệt độ và độ ẩm Bluetooth Xiaomi (01ZM)', 20),
        ('Cảm biến nhiệt độ và độ ẩm thông minh TP-Link Tapo T310', 25),
        ('Nhiệt ẩm kế điện tử cơ bản Beurer HM16 (Đức)', 28),
        ('Cảm biến nhiệt độ và độ ẩm Aqara (WSDCGQ11LM)', 24),
        ('Cảm biến nhiệt độ và độ ẩm Aqara T1 (TH-S02D)', 20),
        ('Cảm biến nhiệt độ và độ ẩm màn hình E-Ink TP-Link Tapo T315', 22),
        ('Cảm biến nhiệt độ và độ ẩm có màn hình Aqara W100', 14),
        ('Máy quan trắc chất lượng không khí Xiaomi Mijia (KQJCY02QP)', 10)
) AS stock(name, on_hand_stock) ON stock.name = p.name
WHERE p.active = TRUE
  AND NOT EXISTS (
      SELECT 1 FROM shopflow.inventory_items i WHERE i.product_id = p.id
  );

INSERT INTO shopflow.product_images (product_id, image_key, sort_order)
SELECT p.id, gallery.image_key, gallery.sort_order
FROM shopflow.products p
JOIN (
    VALUES
        ('Máy lọc không khí Philips AC0650/10', 'products/curated/ap-phi-ac0650.jpg', 1),
        ('Máy lọc không khí Sharp FP-J30E-B', 'products/curated/ap-sha-j30eb.jpg', 1),
        ('Máy lọc không khí Philips AC0950/10', 'products/curated/ap-phi-ac0950.jpg', 1),
        ('Máy lọc không khí Levoit Vital 100S', 'products/curated/ap-lev-v100s.jpg', 1),
        ('Máy lọc không khí Daikin MC30YVM7', 'products/curated/ap-dai-mc30y.jpg', 1),
        ('Máy lọc không khí Sharp FP-J40E-W', 'products/curated/ap-sha-j40ew.jpg', 1),
        ('Máy lọc không khí Electrolux EP32-25UGA', 'products/curated/ap-ele-ep32.jpg', 1),
        ('Máy lọc không khí Levoit Core 300S', 'products/curated/ap-lev-c300s.jpg', 1),
        ('Máy lọc không khí LG PuriCare Aero Hit AS35GGW10', 'products/curated/ap-lg-aerohit.jpg', 1),
        ('Máy lọc không khí Hafele CF-8116 (537.82.710)', 'products/curated/ap-haf-8116.jpg', 1),
        ('Máy lọc không khí Samsung AX32BG3100GBSV', 'products/curated/ap-sam-ax32.jpg', 1),
        ('Máy lọc không khí Hafele CF-8126s (537.82.720)', 'products/curated/ap-haf-8126s.jpg', 1),
        ('Máy lọc không khí Sharp FP-J50V-H', 'products/curated/ap-sha-j50vh.jpg', 1),
        ('Máy lọc không khí Sharp Purefit Mini FP-S40V-W', 'products/curated/ap-sha-s40vw.jpg', 1),
        ('Máy lọc không khí Levoit Vital 200S', 'products/curated/ap-lev-v200s.jpg', 1),
        ('Máy lọc không khí Samsung AX40R3030WM/SV', 'products/curated/ap-sam-ax40.jpg', 1),
        ('Máy lọc không khí Sharp FP-J60E-W', 'products/curated/ap-sha-j60ew.jpg', 1),
        ('Máy lọc không khí Electrolux EP53-46UGA', 'products/curated/ap-ele-ep53.jpg', 1),
        ('Máy lọc không khí Daikin MC40UVM6-7', 'products/curated/ap-dai-mc40.jpg', 1),
        ('Máy lọc không khí Sharp FP-J80EV-H', 'products/curated/ap-sha-j80evh.jpg', 1),
        ('Máy lọc không khí Samsung AX60R5080WD/SV', 'products/curated/ap-sam-ax60.jpg', 1),
        ('Máy lọc không khí Levoit Core 600S', 'products/curated/ap-lev-c600s.jpg', 1),
        ('Máy lọc không khí Xiaomi Smart Air Purifier Max', 'products/curated/ap-xia-max.jpg', 1),
        ('Máy lọc không khí Levoit EverestAir', 'products/curated/ap-lev-everest.jpg', 1),
        ('Máy lọc không khí và tạo ẩm Daikin MCK70ZVM7', 'products/curated/ap-dai-mck70z.jpg', 1),
        ('Máy lọc không khí LG PuriCare 360 Alpha Double AS10GDBY0', 'products/curated/ap-lg-as10g.jpg', 1),
        ('Lõi lọc không khí chính hãng Xiaomi Mi HEPA (SCG4021GL)', 'products/curated/flt-xia-scg4021.jpg', 1),
        ('Lõi lọc không khí chính hãng Xiaomi Formaldehyde S1 (SCG4026GL)', 'products/curated/flt-xia-scg4026.jpg', 1),
        ('Lõi lọc không khí chính hãng Xiaomi 4 Pro (BHR5062GL)', 'products/curated/flt-xia-bhr5062.jpg', 1),
        ('Lõi lọc không khí chính hãng Xiaomi Pro H (BHR4282GL)', 'products/curated/flt-xia-proh.jpg', 1),
        ('Lõi lọc không khí chính hãng Xiaomi Elite (BHR6358GL)', 'products/curated/flt-xia-elite.jpg', 1),
        ('Lõi lọc không khí chính hãng Levoit Core 200S-P-RF', 'products/curated/flt-lev-c200s.jpg', 1),
        ('Lõi lọc chính hãng Levoit Core 300/300S (300-P-RF)', 'products/curated/flt-lev-c300prf.jpg', 1),
        ('Lõi lọc chính hãng Levoit Core 300/300S Pet Allergy (RF-PA)', 'products/curated/flt-lev-c300pa.jpg', 1),
        ('Lõi lọc chính hãng Levoit Core 300/300S Toxin Absorber (RF-TX)', 'products/curated/flt-lev-c300tx.jpg', 1),
        ('Lõi lọc chính hãng Levoit Vital 100S-RF', 'products/curated/flt-lev-v100s.jpg', 1),
        ('Lõi lọc chính hãng Levoit Vital 200S-RF (LRF-V201-WASR)', 'products/curated/flt-lev-v200s.jpg', 1),
        ('Lõi lọc chính hãng Levoit Core 600S-RF', 'products/curated/flt-lev-c600s.jpg', 1),
        ('Bộ lọc chính hãng Levoit EverestAir (LRF-E551-WEUR)', 'products/curated/flt-lev-everest.jpg', 1),
        ('Màng lọc HEPA chính hãng Sharp FZ-F50HFE', 'products/curated/flt-sha-f50hfe.jpg', 1),
        ('Màng lọc khử mùi chính hãng Sharp FZ-F50DFE', 'products/curated/flt-sha-f50dfe.jpg', 1),
        ('Màng lọc 2 trong 1 chính hãng Sharp FZ-S40S2E', 'products/curated/flt-sha-s40s2e.jpg', 1),
        ('Màng lọc HEPA chính hãng Sharp FZ-J80HFE', 'products/curated/flt-sha-j80hfe.jpg', 1),
        ('Màng lọc khử mùi chính hãng Sharp FZ-J80DFE', 'products/curated/flt-sha-j80dfe.jpg', 1),
        ('Màng lọc khử mùi chính hãng Sharp FZ-F30DFE', 'products/curated/flt-sha-f30dfe.jpg', 1),
        ('Màng lọc khử mùi chính hãng Sharp FZ-D40DFE', 'products/curated/flt-sha-d40dfe.jpg', 1),
        ('Màng lọc tạo ẩm chính hãng Sharp FZ-D40MFE', 'products/curated/flt-sha-d40mfe.jpg', 1),
        ('Màng lọc không khí chính hãng LG (PFSDNC01.ATT)', 'products/curated/flt-lg-pfsdnc01.jpg', 1),
        ('Bộ lọc thay thế chính hãng LG PuriCare Aero Hit (PFSAZC01.ASTD)', 'products/curated/flt-lg-aerohit.jpg', 1),
        ('Bộ lọc thay thế chính hãng LG PuriCare Aero Booster Pet (PFSCQC01.AJP)', 'products/curated/flt-lg-aeroboost.jpg', 1),
        ('Màng lọc HEPA chính hãng Philips FY0611/30 (Series 600)', 'products/curated/flt-phi-fy0611.jpg', 1),
        ('Màng lọc thay thế chính hãng Philips FY0194/30 (Series 800)', 'products/curated/flt-phi-fy0194.jpg', 1),
        ('Màng lọc thay thế chính hãng Philips FY1700/30 (Series 1000i)', 'products/curated/flt-phi-fy1700.jpg', 1),
        ('Bộ màng lọc chính hãng Samsung CFX-G100/GB', 'products/curated/flt-sam-cfxg100.jpg', 1),
        ('Màng lọc thay thế chính hãng Electrolux EFFCLN2 (Flow A3)', 'products/curated/flt-ele-effcln2.jpg', 1),
        ('Đồng hồ nhiệt độ và độ ẩm YouPin Duka Atuman TH1', 'products/curated/sns-duka-th1.jpg', 1),
        ('Đồng hồ cảm biến nhiệt độ và độ ẩm Bluetooth Xiaomi (01ZM)', 'products/curated/sns-xia-01zm.jpg', 1),
        ('Cảm biến nhiệt độ và độ ẩm thông minh TP-Link Tapo T310', 'products/curated/sns-tapo-t310.jpg', 1),
        ('Nhiệt ẩm kế điện tử cơ bản Beurer HM16 (Đức)', 'products/curated/sns-beu-hm16.jpg', 1),
        ('Cảm biến nhiệt độ và độ ẩm Aqara (WSDCGQ11LM)', 'products/curated/sns-aqa-wsdc.jpg', 1),
        ('Cảm biến nhiệt độ và độ ẩm Aqara T1 (TH-S02D)', 'products/curated/sns-aqa-t1.jpg', 1),
        ('Cảm biến nhiệt độ và độ ẩm màn hình E-Ink TP-Link Tapo T315', 'products/curated/sns-tapo-t315.jpg', 1),
        ('Cảm biến nhiệt độ và độ ẩm có màn hình Aqara W100', 'products/curated/sns-aqa-w100.jpg', 1),
        ('Máy quan trắc chất lượng không khí Xiaomi Mijia (KQJCY02QP)', 'products/curated/sns-xia-kqjcy.jpg', 1)
) AS gallery(name, image_key, sort_order) ON gallery.name = p.name
WHERE p.active = TRUE
  AND NOT EXISTS (
      SELECT 1 FROM shopflow.product_images pi
      WHERE pi.product_id = p.id AND pi.image_key = gallery.image_key
  );
