INSERT INTO categories (id, name) VALUES
    (10, 'Speakers'),
    (20, 'Lights');

INSERT INTO equipment (id, sku, category_id, name, daily_rate, currency, active) VALUES
    (103, 'LGT-001', 20, 'Stage Light', 25.00, 'EUR', TRUE),
    (102, 'SPK-002', 10, 'Inactive Speaker', 39.00, 'EUR', FALSE),
    (101, 'SPK-001', 10, 'Portable PA Speaker', 49.00, 'EUR', TRUE);
