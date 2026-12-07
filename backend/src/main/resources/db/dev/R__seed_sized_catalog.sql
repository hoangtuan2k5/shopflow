-- Dữ liệu thử nghiệm chỉ dành cho profile dev; số lượng không phải tồn kho thật.
INSERT INTO products (name, description, price, active, category)
SELECT seed.name, seed.description, seed.price, TRUE, seed.category
FROM (VALUES
    ('[DEV] Áo thun cơ bản', 'Áo thun cơ bản cho trang phục thường ngày.', 199000, 'áo'),
    ('[DEV] Áo polo cổ bẻ', 'Áo polo cổ bẻ cho trang phục thường ngày.', 299000, 'áo'),
    ('[DEV] Giày thể thao', 'Giày thể thao cho hoạt động thường ngày.', 599000, 'giày'),
    ('[DEV] Giày vải', 'Giày vải nhẹ cho trang phục thường ngày.', 399000, 'giày')
) AS seed(name, description, price, category)
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = seed.name);

INSERT INTO product_sizes (product_id, label, sort_order)
SELECT p.id, s.label, s.sort_order
FROM products p
JOIN (VALUES
    ('áo', 'S', 1), ('áo', 'M', 2), ('áo', 'L', 3),
    ('giày', '39', 1), ('giày', '40', 2), ('giày', '41', 3)
) AS s(category, label, sort_order) ON s.category = p.category
WHERE p.name IN ('[DEV] Áo thun cơ bản', '[DEV] Áo polo cổ bẻ',
                 '[DEV] Giày thể thao', '[DEV] Giày vải')
  AND NOT EXISTS (SELECT 1 FROM inventory_items i WHERE i.product_id = p.id)
  AND NOT EXISTS (
      SELECT 1 FROM product_sizes existing WHERE existing.product_id = p.id AND existing.label = s.label
  );

INSERT INTO size_inventory_items (size_id, on_hand_stock)
SELECT s.id, 10
FROM product_sizes s JOIN products p ON p.id = s.product_id
WHERE p.name IN ('[DEV] Áo thun cơ bản', '[DEV] Áo polo cổ bẻ',
                 '[DEV] Giày thể thao', '[DEV] Giày vải')
  AND NOT EXISTS (SELECT 1 FROM size_inventory_items i WHERE i.size_id = s.id);
