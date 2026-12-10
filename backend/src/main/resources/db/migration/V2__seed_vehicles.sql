INSERT INTO vehicles (id, plate_number, type, brand, model, year) VALUES
    (1,  'B 1001 ABC', 'CAR', 'Toyota',     'Avanza',   2022),
    (2,  'B 1002 ABC', 'CAR', 'Honda',      'Brio',     2023),
    (3,  'B 1003 ABC', 'CAR', 'Daihatsu',   'Sigra',    2021),
    (4,  'B 1004 ABC', 'CAR', 'Mitsubishi', 'Xpander',  2022),
    (5,  'B 1005 ABC', 'CAR', 'Suzuki',     'Ertiga',   2020),
    (6,  'B 1006 ABC', 'CAR', 'Toyota',     'Innova',   2023),
    (7,  'B 1007 ABC', 'CAR', 'Honda',      'HR-V',     2022),
    (8,  'B 1008 ABC', 'CAR', 'Hyundai',    'Stargazer',2023),
    (9,  'B 1009 ABC', 'CAR', 'Wuling',     'Confero',  2021),
    (10, 'B 1010 ABC', 'CAR', 'Toyota',     'Rush',     2022),
    (11, 'B 1011 ABC', 'CAR', 'Daihatsu',   'Terios',   2021),
    (12, 'B 1012 ABC', 'CAR', 'Honda',      'CR-V',     2023),
    (13, 'B 1013 ABC', 'CAR', 'Mitsubishi', 'Pajero',   2022),
    (14, 'B 1014 ABC', 'CAR', 'Toyota',     'Fortuner', 2023),
    (15, 'B 1015 ABC', 'CAR', 'Suzuki',     'XL7',      2022),
    (16, 'B 1016 ABC', 'CAR', 'Mazda',      'CX-5',     2021),
    (17, 'B 1017 ABC', 'CAR', 'Hyundai',    'Creta',    2023),
    (18, 'B 1018 ABC', 'CAR', 'Nissan',     'Livina',   2020),
    (19, 'B 1019 ABC', 'CAR', 'Toyota',     'Yaris',    2022),
    (20, 'B 1020 ABC', 'CAR', 'Honda',      'Civic',    2023);

SELECT setval(pg_get_serial_sequence('vehicles', 'id'), (SELECT MAX(id) FROM vehicles));
