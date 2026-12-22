insert into enclosures (enclosure_id, renovated_at, state, updated_at) values
    ('ENC-1', null, 'OPEN', '2024-01-01 08:00:00'),
    ('ENC-2', null, 'OPEN', '2024-01-01 08:00:00'),
    ('ENC-3', '2024-01-02 08:00:00', 'CLOSED', '2024-01-02 08:00:00');

insert into animals (tag_id, state, updated_at) values
    ('TAG-1', 'HEALTHY', '2024-01-01 08:00:00'),
    (null, 'SICK', '2024-01-01 08:00:00');

insert into keepers (account_id, keeper_id) values
    (7, 'K-1'),
    (7, 'K-2');

insert into visits (enclosure_id, zoo_id, visit_id, ticket_id, visit_type, amount, created_at) values
    (1, 'Z-1', 'V-1', 'T-1', 'FEEDING', 100, '2024-01-10 10:00:00'),
    (2, 'Z-1', 'V-2', 'T-2', 'FEEDING', 200, '2024-01-11 10:00:00'),
    (1, 'Z-1', 'V-3', 'T-3', 'PERMIT', 300, '2024-01-12 10:00:00'),
    (3, 'Z-1', 'V-4', 'T-4', 'FEEDING', 400, '2024-01-13 10:00:00'),
    (1, 'Z-2', 'V-5', 'T-5', 'FEEDING', 500, '2024-01-14 10:00:00'),
    (2, 'Z-2', 'V-6', 'T-6', 'PERMIT', 600, '2024-01-15 10:00:00');

insert into feedings (
    visit_id, keeper_id, feeding_id, meal_type, source, source_id, state, requested_grams,
    served_grams, eaten_grams, enclosure_id, animal_id, served_at, created_at, updated_at
) values
    (1, 1, 'F-1', 'BREAKFAST', 'app', 'S-1', 'FINISHED', 500, 450, 400, 1, 1,
        '2024-01-10 10:05:00', '2024-01-10 10:00:00', '2024-01-10 10:30:00'),
    (2, 2, 'F-2', 'DINNER', 'app', 'S-2', 'SERVED', 700, null, null, 2, 2,
        null, '2024-01-11 10:00:00', '2024-01-11 10:00:00'),
    (4, 1, 'F-4', 'DINNER', 'app', 'S-4', 'SERVED', 900, 900, null, 3, 1,
        '2024-01-13 10:05:00', '2024-01-13 10:00:00', '2024-01-13 10:05:00'),
    (5, 1, 'F-5', 'BREAKFAST', 'app', 'S-5', 'SERVED', 300, 300, null, 1, 1,
        '2024-01-14 10:05:00', '2024-01-14 10:00:00', '2024-01-14 10:05:00');

insert into permits (
    permit_id, previous_id, version_type, permit_type, keeper_id, enclosure_id, visit_id, fee,
    expires_at, idempotency_key, created_at
) values
    ('P-0', null, 'ORIGINAL', 'CLEANING', 2, 1, null, 50, '2024-01-12 00:00:00', 'IK-0',
        '2024-01-05 10:00:00'),
    ('P-1', 1, 'RENEWAL', 'CLEANING', 2, 1, 3, 75, null, 'IK-1', '2024-01-12 10:00:00'),
    ('P-2', null, 'ORIGINAL', 'RENOVATION', 1, 2, 6, 90, '2024-02-01 00:00:00', 'IK-2',
        '2024-01-15 10:00:00');
